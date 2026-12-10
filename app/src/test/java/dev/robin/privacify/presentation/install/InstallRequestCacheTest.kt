package dev.robin.privacify.presentation.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InstallRequestCacheTest {

	@get:Rule
	val temp = TemporaryFolder()

	@Test
	fun `stale request folders are swept and fresh ones are kept`() {
		val root = temp.newFolder("install")
		val fresh = root.resolve("fresh-request").apply { mkdirs() }.resolve("picked.apk").apply {
			writeText("apk")
		}
		val stale = root.resolve("stale-request").apply { mkdirs() }.resolve("picked.apk").apply {
			writeText("apk")
		}
		stale.parentFile!!.setLastModified(System.currentTimeMillis() - 2 * 60 * 60 * 1000L)

		InstallRequestViewModel.cleanStale(root)

		assertTrue(fresh.exists())
		assertTrue(!stale.exists())
		assertTrue(!stale.parentFile!!.exists())
		assertEquals(setOf("fresh-request"), root.list()!!.toSet())
	}

	@Test
	fun `a missing install folder is not a failure`() {
		InstallRequestViewModel.cleanStale(temp.root.resolve("absent"))
	}
}
