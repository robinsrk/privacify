package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
	fun `unsafe and duplicate member names are sanitised inside the target folder`() {
		val archive = zipOf(
			"../../evil.apk" to 10,
			"a/b/base.apk" to 20,
			"a/c/base.apk" to 30,
			"weird name;\$(id).apk" to 40,
			"dir/..hidden.apk" to 50,
		)
		val target = temp.newFolder("out")

		val result = BundleExtractor().extract(archive, target)

		val names = result.apkFiles.map { it.name }
		assertEquals(
			listOf("evil.apk", "base.apk", "base_1.apk", "weird_name___id_.apk", "hidden.apk"),
			names,
		)
		result.apkFiles.forEach { file ->
			assertEquals(target.canonicalPath, file.parentFile!!.canonicalPath)
			assertFalse(file.canonicalPath.contains(".."))
		}
		assertTrue(result.apkFiles.any { PackageFile.isBaseApk(it) })
		assertEquals(20L, result.apkFiles.first { it.name == "base.apk" }.length())
	}

	@Test
	fun `an archive with unsafe names cannot write outside the target folder`() {
		val archive = zipOf("../../escape.apk" to 10)
		val parent = temp.newFolder("parent")
		val target = File(parent, "out")

		val result = BundleExtractor().extract(archive, target)

		assertEquals(listOf("escape.apk"), result.apkFiles.map { it.name })
		assertFalse(File(parent, "escape.apk").exists())
		assertTrue(result.apkFiles.single().canonicalPath.startsWith(target.canonicalPath + File.separator))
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
	fun `the actual extracted bytes are capped not just the declared size`() {
		val archive = zipOf("base.apk" to 500)
		val target = temp.newFolder("out")
		try {
			BundleExtractor(maxTotalBytes = 100).extract(archive, target)
			fail("expected the oversized archive to be refused")
		} catch (e: BundleExtractionException) {
			assertTrue(e.message!!.contains("too large"))
		}
		assertTrue(target.listFiles().orEmpty().isEmpty())
	}

	@Test
	fun `a forged smaller declared size is still capped while streaming`() {
		val archive = zipWithPatchedUncompressedSize("base.apk" to 500, declaredUncompressed = 10)
		val target = temp.newFolder("out")
		try {
			BundleExtractor(maxTotalBytes = 100).extract(archive, target)
			fail("expected the archive with a forged header size to be refused")
		} catch (e: BundleExtractionException) {
			assertTrue(e.message!!.contains("too large"))
		}
		assertTrue(target.listFiles().orEmpty().isEmpty())
	}

	@Test
	fun `a failed extraction removes earlier partial APK files`() {
		val archive = zipOf(
			"base.apk" to 60,
			"split_config.arm64_v8a.apk" to 60,
		)
		val target = temp.newFolder("out")
		try {
			BundleExtractor(maxTotalBytes = 100).extract(archive, target)
			fail("expected the total size cap to win")
		} catch (e: BundleExtractionException) {
			assertTrue(e.message!!.contains("too large"))
		}
		assertTrue(target.listFiles().orEmpty().isEmpty())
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

	/**
	 * Writes a normal zip, then rewrites the uncompressed-size fields to a
	 * smaller value, simulating an archive that lies about how much it holds.
	 */
	private fun zipWithPatchedUncompressedSize(entry: Pair<String, Int>, declaredUncompressed: Int): File {
		val file = zipOf(entry)
		val bytes = file.readBytes()
		val patched = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
		for (i in 0 until bytes.size - 4) {
			if (patched.getInt(i) == 0x04034b50) {
				patched.putInt(i + 22, declaredUncompressed)
			}
			if (patched.getInt(i) == 0x02014b50) {
				patched.putInt(i + 24, declaredUncompressed)
			}
		}
		file.writeBytes(bytes)
		return file
	}
}
