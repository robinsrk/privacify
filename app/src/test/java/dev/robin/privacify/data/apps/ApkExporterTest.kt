package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkExporterTest {
    @Test fun plainAppsExportAnApk() {
        assertEquals("com.example.app.apk", exportFileName("com.example.app", false))
    }

    @Test fun splitAppsExportAnApksBundle() {
        assertEquals("com.example.app.apks", exportFileName("com.example.app", true))
    }

    @Test fun bundleSubjectSaysItIsASplitBundle() {
        assertTrue(shareSubject("Example", true).contains("split"))
        assertEquals("Example", shareSubject("Example", false))
    }

    @Test fun anAppIsSplitWhenItHasSplitApks() {
        assertFalse(isSplitApp(null))
        assertFalse(isSplitApp(emptyArray()))
        assertTrue(isSplitApp(arrayOf("/data/app/x/split_config.arm64.apk")))
    }
}
