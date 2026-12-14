package dev.robin.privacify.data.apps

import android.content.Context
import androidx.core.content.FileProvider
import dev.robin.privacify.domain.apps.ExportedApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal fun exportFileName(packageName: String, splitBundle: Boolean): String =
	if (splitBundle) "$packageName.apks" else "$packageName.apk"

internal fun shareSubject(appLabel: String, splitBundle: Boolean): String =
	if (splitBundle) "$appLabel (split APK bundle)" else appLabel

internal fun isSplitApp(splitSourceDirs: Array<String>?): Boolean = !splitSourceDirs.isNullOrEmpty()

/**
 * Copies an installed app's APK out of the system partition into the cache and
 * hands out a content URI the share sheet can read.
 *
 * Split apps export a zip of the base APK plus every split, because a base APK
 * on its own cannot be installed again.
 */
class ApkExporter(private val context: Context) {
	suspend fun export(packageName: String): Result<ExportedApk> = withContext(Dispatchers.IO) {
		try {
			val info = context.packageManager.getApplicationInfo(packageName, 0)
			val base = File(info.sourceDir)
			val splits = info.splitSourceDirs.orEmpty().map(::File).filter { it.isFile }
			val dir = File(context.cacheDir, "share").apply {
				deleteRecursively()
				mkdirs()
			}
			val out = File(dir, exportFileName(packageName, splits.isNotEmpty()))
			if (splits.isEmpty()) {
				base.copyTo(out, overwrite = true)
			} else {
				ZipOutputStream(out.outputStream()).use { zip ->
					(listOf(base) + splits).forEach { apk ->
						zip.putNextEntry(ZipEntry(apk.name))
						apk.inputStream().use { it.copyTo(zip) }
						zip.closeEntry()
					}
				}
			}
			val label = runCatching {
				context.packageManager.getApplicationLabel(info).toString()
			}.getOrDefault(packageName)
			val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
			Result.success(ExportedApk(uri, splits.isNotEmpty(), label))
		} catch (t: Throwable) {
			Result.failure(t)
		}
	}
}
