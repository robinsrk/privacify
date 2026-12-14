package dev.robin.privacify.data.apps

import dev.robin.privacify.domain.apps.ShellBackend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstallPreviewTest {

	private fun preview(
		versionCode: Long = 20,
		versionName: String? = "2.0",
		installedCode: Long? = null,
		installedName: String? = null,
		foreignPackage: String? = null,
	) = InstallPreview(
		packageName = "com.example.app",
		label = "Example",
		versionName = versionName,
		versionCode = versionCode,
		minSdk = 26,
		targetSdk = 35,
		sizeBytes = 1024,
		splitCount = 0,
		installedVersionName = installedName,
		installedVersionCode = installedCode,
		foreignPackage = foreignPackage,
	)

	@Test
	fun `fresh install shows only the new version`() {
		assertEquals("Version 2.0 (20)", versionLine(preview()))
	}

	@Test
	fun `update shows both versions`() {
		assertEquals(
			"Update: 1.0 (10) → 2.0 (20)",
			versionLine(preview(installedCode = 10, installedName = "1.0")),
		)
	}

	@Test
	fun `same version code reads as a reinstall`() {
		assertEquals(
			"Reinstall 2.0 (20)",
			versionLine(preview(installedCode = 20, installedName = "2.0")),
		)
	}

	@Test
	fun `lower version code reads as a downgrade`() {
		assertEquals(
			"Downgrade: 3.0 (30) → 2.0 (20)",
			versionLine(preview(installedCode = 30, installedName = "3.0")),
		)
	}

	@Test
	fun `a missing version name falls back to the code`() {
		assertEquals("Version (20)", versionLine(preview(versionName = null)))
	}

	@Test
	fun `a bundle with no backend is blocked`() {
		assertEquals(
			"Bundles need root or Shizuku. The system installer can only install a single APK.",
			blockedReason(preview(), ShellBackend.NONE, isArchive = true),
		)
	}

	@Test
	fun `a single apk with no backend is allowed`() {
		assertNull(blockedReason(preview(), ShellBackend.NONE, isArchive = false))
	}

	@Test
	fun `a bundle with root is allowed`() {
		assertNull(blockedReason(preview(), ShellBackend.ROOT, isArchive = true))
	}

	@Test
	fun `a downgrade is blocked even with root`() {
		assertEquals(
			"Downgrades aren't supported",
			blockedReason(preview(installedCode = 30), ShellBackend.ROOT, isArchive = false),
		)
	}

	@Test
	fun `a bundle carrying another package is blocked`() {
		val reason = blockedReason(
			preview(foreignPackage = "com.other.app"),
			ShellBackend.ROOT,
			isArchive = true,
		)
		assertEquals(
			"This bundle also contains com.other.app, so it can't be installed as one app",
			reason,
		)
	}

	@Test
	fun `sizes are human readable`() {
		assertEquals("0 B", humanSize(0))
		assertEquals("512 B", humanSize(512))
		assertEquals("1.0 KB", humanSize(1024))
		assertEquals("11.0 MB", humanSize(11L * 1024 * 1024))
	}

	@Test
	fun `the sheet names each backend`() {
		assertEquals("Root", backendLabel(ShellBackend.ROOT))
		assertEquals("Shizuku", backendLabel(ShellBackend.SHIZUKU))
		assertEquals("System installer", backendLabel(ShellBackend.NONE))
	}
}
