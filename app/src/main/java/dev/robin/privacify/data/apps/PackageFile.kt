package dev.robin.privacify.data.apps

import java.io.File

/**
 * What the incoming file is, as far as the installer needs to know.
 *
 * Only the parsing path depends on this: an archive is opened and its members
 * are installed, a single file is installed as-is.
 */
enum class PackageFileKind { APK, ARCHIVE }

/**
 * Classifies a file handed over by another app.
 *
 * Extension and MIME are both used because providers disagree: a browser may
 * hand over a `.apkm` as `application/octet-stream` with an id-based URI that
 * has no extension at all, while a file manager sends the real name. Anything
 * that cannot be an installable file is refused instead of guessed at.
 */
object PackageFile {
	const val APK_MIME = "application/vnd.android.package-archive"

	private val ARCHIVE_EXTENSIONS = setOf("apks", "apkm", "xapk")
	private val ARCHIVE_MIMES = setOf(
		"application/zip",
		"application/x-zip-compressed",
		"application/octet-stream",
	)

	/** Lower-case extension without the dot, or an empty string. */
	fun extensionOf(name: String?): String {
		val trimmed = name?.trim().orEmpty()
		val dot = trimmed.lastIndexOf('.')
		if (dot < 0 || dot == trimmed.length - 1) return ""
		return trimmed.substring(dot + 1).lowercase()
	}

	fun classify(name: String?, mimeType: String?): PackageFileKind? {
		val extension = extensionOf(name)
		val mime = mimeType?.substringBefore(';')?.trim()?.lowercase()

		if (extension == "apk" || mime == APK_MIME) return PackageFileKind.APK
		if (extension in ARCHIVE_EXTENSIONS) return PackageFileKind.ARCHIVE
		if (mime in ARCHIVE_MIMES) return PackageFileKind.ARCHIVE
		return null
	}

	/** An archive member that the platform can install. */
	fun isApkMember(entryName: String): Boolean =
		entryName.endsWith(".apk", ignoreCase = true) &&
			!entryName.startsWith("__MACOSX/") &&
			!entryName.substringAfterLast('/').startsWith("._")

	/** The member whose metadata describes the bundle. */
	fun isBaseApk(file: File): Boolean =
		file.name.equals("base.apk", ignoreCase = true)

	fun isObbMember(entryName: String): Boolean = entryName.endsWith(".obb", ignoreCase = true)

	/** A single `.apk` renamed to something else is still a single file. */
	fun looksLikeApk(fileName: String?): Boolean = extensionOf(fileName) == "apk"
}
