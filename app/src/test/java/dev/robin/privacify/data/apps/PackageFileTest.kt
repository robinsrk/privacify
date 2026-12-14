package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageFileTest {

	@Test
	fun `extension is lower-cased and ignores dots in folders`() {
		assertEquals("apk", PackageFile.extensionOf("Download/My App.APK"))
		assertEquals("apkm", PackageFile.extensionOf("game.apkm"))
		assertEquals("", PackageFile.extensionOf("no-extension"))
		assertEquals("", PackageFile.extensionOf(null))
	}

	@Test
	fun `apk extension classifies as a single file`() {
		assertEquals(PackageFileKind.APK, PackageFile.classify("app.apk", "application/octet-stream"))
		assertEquals(PackageFileKind.APK, PackageFile.classify("APP.APK", null))
	}

	@Test
	fun `apk mime classifies even without an extension`() {
		assertEquals(
			PackageFileKind.APK,
			PackageFile.classify("msf:1234", PackageFile.APK_MIME),
		)
		assertEquals(
			PackageFileKind.APK,
			PackageFile.classify(null, "application/vnd.android.package-archive; charset=binary"),
		)
	}

	@Test
	fun `bundle extensions classify as archives`() {
		assertEquals(PackageFileKind.ARCHIVE, PackageFile.classify("bundle.apks", null))
		assertEquals(PackageFileKind.ARCHIVE, PackageFile.classify("bundle.apkm", null))
		assertEquals(PackageFileKind.ARCHIVE, PackageFile.classify("bundle.XAPK", null))
	}

	@Test
	fun `browser mime classifies as an archive without an extension`() {
		assertEquals(PackageFileKind.ARCHIVE, PackageFile.classify("document/msf:99", "application/zip"))
		assertEquals(
			PackageFileKind.ARCHIVE,
			PackageFile.classify(null, "application/x-zip-compressed"),
		)
		assertEquals(PackageFileKind.ARCHIVE, PackageFile.classify(null, "application/octet-stream"))
	}

	@Test
	fun `unknown files are refused instead of guessed`() {
		assertEquals(null, PackageFile.classify("photo.jpg", "image/jpeg"))
		assertEquals(null, PackageFile.classify("notes.txt", "text/plain"))
		assertEquals(null, PackageFile.classify(null, null))
	}

	@Test
	fun `archive members keep apks and skip the rest`() {
		assertTrue(PackageFile.isApkMember("base.apk"))
		assertTrue(PackageFile.isApkMember("splits/split_config.arm64_v8a.apk"))
		assertTrue(!PackageFile.isApkMember("toc.pb"))
		assertTrue(!PackageFile.isApkMember("meta.sai"))
		assertTrue(!PackageFile.isApkMember("AndroidManifest.xml"))
		assertTrue(!PackageFile.isApkMember("__MACOSX/base.apk"))
		assertTrue(!PackageFile.isApkMember("._base.apk"))
	}

	@Test
	fun `obb members are recognised`() {
		assertTrue(PackageFile.isObbMember("Android/obb/com.game/main.1.com.game.obb"))
		assertTrue(!PackageFile.isObbMember("base.apk"))
	}
}
