package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BundleExtractorTest {

	@get:Rule
	val temp = TemporaryFolder()

	@Test
	fun `extracts APK members and ignores metadata and OBBs`() {
		val archive = zipOf(
			"base.apk" to 120,
			"splits/split_config.arm64_v8a.apk" to 80,
			"splits/split_config.xxhdpi.apk" to 40,
			"toc.pb" to 10,
			"meta.sai" to 10,
			"info.json" to 10,
			"icon.png" to 10,
			"Android/obb/com.game/main.1.com.game.obb" to 30,
		)

		val result = BundleExtractor().extract(archive, temp.newFolder("out"))

		assertEquals(setOf("base.apk", "split_config.arm64_v8a.apk", "split_config.xxhdpi.apk"),
			result.apkFiles.map { it.name }.toSet())
		assertEquals(120L, result.apkFiles.first { it.name == "base.apk" }.length())
		assertEquals(1, result.ignoredObbCount)
		assertEquals(4, result.ignoredOtherCount)
	}

	@Test
	fun `an archive with no APK is refused`() {
		val archive = zipOf("toc.pb" to 10, "info.json" to 10)
		try {
			BundleExtractor().extract(archive, temp.newFolder("out"))
			fail("expected the archive to be refused")
		} catch (e: BundleExtractionException) {
			assertTrue(e.message!!.contains("No APK"))
		}
	}

	@Test
	fun `a file that is not a zip is refused`() {
		val file = temp.newFile("broken.apks").apply { writeText("not a zip") }
		try {
			BundleExtractor().extract(file, temp.newFolder("out"))
			fail("expected the archive to be refused")
		} catch (e: BundleExtractionException) {
			assertTrue(e.message!!.contains("not a valid archive"))
		}
	}

	@Test
	fun `upper case members are still installed`() {
		val archive = zipOf("BASE.APK" to 20)
		val result = BundleExtractor().extract(archive, temp.newFolder("out"))
		assertEquals(listOf("BASE.APK"), result.apkFiles.map { it.name })
	}

	private fun zipOf(vararg entries: Pair<String, Int>): File {
		val file = temp.newFile("bundle.apks")
		ZipOutputStream(file.outputStream()).use { zip ->
			entries.forEach { (name, size) ->
				zip.putNextEntry(ZipEntry(name))
				zip.write(ByteArray(size) { 7 })
				zip.closeEntry()
			}
		}
		return file
	}
}
