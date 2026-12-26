package dev.robin.privacify.data.apps

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipFile

data class ExtractedBundle(
	val apkFiles: List<File>,
	val ignoredObbCount: Int = 0,
	val ignoredOtherCount: Int = 0,
)

class BundleExtractionException(message: String) : Exception(message)

/**
 * Unpacks the APK members of an `.apks`/`.apkm`/`.xapk` archive.
 *
 * The bundle formats are zips holding `base.apk` plus per-ABI and per-density
 * splits, wrapped in metadata the platform does not care about (`toc.pb`,
 * `info.json`, `meta.sai`, icons, signatures). Only APK members are extracted;
 * OBB data is counted so the sheet can say it will not be installed.
 *
 * Entries are validated before writing: output names are sanitised basenames
 * so no archive member can choose a path outside [targetDir], an archive
 * claiming an absurd number of entries is refused, and the byte limit is
 * enforced on the bytes actually streamed rather than the size the zip header
 * claims. A failed extraction leaves no partial APK files behind.
 */
class BundleExtractor(
	private val maxEntries: Int = 4096,
	private val maxTotalBytes: Long = 4L * 1024 * 1024 * 1024,
) {

	fun extract(archive: File, targetDir: File): ExtractedBundle {
		val canonicalTarget = targetDir.canonicalFile
		val targetExisted = canonicalTarget.exists()
		if (!targetExisted && !canonicalTarget.mkdirs()) {
			throw BundleExtractionException("Could not prepare the extraction folder")
		}

		val apkFiles = mutableListOf<File>()
		val writtenFiles = mutableListOf<File>()
		var ignoredObb = 0
		var ignoredOther = 0
		var totalBytes = 0L

		try {
			val zip = try {
				ZipFile(archive)
			} catch (_: ZipException) {
				throw BundleExtractionException("This file is not a valid archive")
			} catch (_: Exception) {
				throw BundleExtractionException("This file is not a valid archive")
			}

			zip.use { entries ->
				val all = entries.entries().toList()
				if (all.size > maxEntries) {
					throw BundleExtractionException("This archive has too many files inside")
				}

				val usedNames = mutableSetOf<String>()

				all.forEach { entry ->
					if (entry.isDirectory) return@forEach

					val name = entry.name
					if (!PackageFile.isApkMember(name)) {
						if (PackageFile.isObbMember(name)) ignoredObb++ else ignoredOther++
						return@forEach
					}

					val declaredSize = entry.size
					if (declaredSize < 0 || declaredSize > maxTotalBytes) {
						throw BundleExtractionException("This archive is too large to install")
					}
					if (totalBytes + declaredSize > maxTotalBytes) {
						throw BundleExtractionException("This archive is too large to install")
					}

					val out = File(canonicalTarget, safeOutputName(name, usedNames))
					// Defence in depth: the generated basename must stay inside targetDir.
					if (!out.canonicalPath.startsWith(canonicalTarget.path + File.separator)) {
						throw BundleExtractionException("This archive contains an unsafe path")
					}

					writtenFiles += out
					entries.getInputStream(entry).use { input ->
						FileOutputStream(out).use { output ->
							val buffer = ByteArray(COPY_BUFFER)
							while (true) {
								val read = input.read(buffer)
								if (read < 0) break
								totalBytes += read
								if (totalBytes > maxTotalBytes) {
									throw BundleExtractionException("This archive is too large to install")
								}
								output.write(buffer, 0, read)
							}
						}
					}
					apkFiles += out
				}
			}

			if (apkFiles.isEmpty()) {
				throw BundleExtractionException("No APK found inside this archive")
			}

			return ExtractedBundle(
				apkFiles = apkFiles,
				ignoredObbCount = ignoredObb,
				ignoredOtherCount = ignoredOther,
			)
		} catch (error: Throwable) {
			writtenFiles.forEach { runCatching { it.delete() } }
			if (!targetExisted) runCatching { canonicalTarget.delete() }
			throw error
		}
	}

	/**
	 * Turns an archive member name into a safe file name inside the extraction
	 * folder. `base.apk` stays `base.apk` so package metadata detection keeps
	 * working; duplicates and unsafe characters are resolved instead of trusted.
	 */
	private fun safeOutputName(entryName: String, usedNames: MutableSet<String>): String {
		val rawBasename = entryName.substringAfterLast('/').substringAfterLast('\\')
		val cleaned = rawBasename.map { character ->
			when {
				character in 'a'..'z' || character in 'A'..'Z' || character in '0'..'9' -> character
				character == '.' || character == '_' || character == '-' -> character
				else -> '_'
			}
		}.joinToString("").trimStart('.')

		val base = if (cleaned.endsWith(".apk", ignoreCase = true) && cleaned.length > 4) {
			cleaned
		} else {
			"app.apk"
		}

		var candidate = base
		var suffix = 1
		while (candidate.lowercase() in usedNames) {
			val stem = base.substringBeforeLast('.')
			val extension = base.substringAfterLast('.')
			candidate = "${stem}_$suffix.$extension"
			suffix++
		}
		usedNames += candidate.lowercase()
		return candidate
	}

	private companion object {
		const val COPY_BUFFER = 64 * 1024
	}
}
