package dev.robin.privacify.data.apps

import java.io.File
import java.io.FileOutputStream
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
 * Entries are validated before writing: a member that would land outside
 * [targetDir], an archive claiming an absurd number of entries, and an archive
 * whose extracted size is implausible are all refused rather than trusted.
 */
class BundleExtractor(
	private val maxEntries: Int = 4096,
	private val maxTotalBytes: Long = 4L * 1024 * 1024 * 1024,
) {

	fun extract(archive: File, targetDir: File): ExtractedBundle {
		val canonicalTarget = targetDir.canonicalFile
		if (!canonicalTarget.exists() && !canonicalTarget.mkdirs()) {
			throw BundleExtractionException("Could not prepare the extraction folder")
		}

		val apkFiles = mutableListOf<File>()
		var ignoredObb = 0
		var ignoredOther = 0
		var totalBytes = 0L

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

			all.forEach { entry ->
				if (entry.isDirectory) return@forEach

				val name = entry.name
				if (!PackageFile.isApkMember(name)) {
					if (PackageFile.isObbMember(name)) ignoredObb++ else ignoredOther++
					return@forEach
				}

				totalBytes += entry.size.coerceAtLeast(0)
				if (entry.size < 0 || totalBytes > maxTotalBytes) {
					throw BundleExtractionException("This archive is too large to install")
				}

				val out = File(canonicalTarget, name.substringAfterLast('/'))
				// Zip slip: the member must land inside the target folder.
				if (!out.canonicalPath.startsWith(canonicalTarget.path + File.separator)) {
					throw BundleExtractionException("This archive contains an unsafe path")
				}

				entries.getInputStream(entry).use { input ->
					FileOutputStream(out).use { output -> input.copyTo(output) }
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
	}
}
