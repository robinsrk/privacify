package dev.robin.privacify.pro.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellOutputParserTest {

    @Test
    fun extractsSectionBetweenMarkers() {
        val output = """
            noise before
            TOKEN_S
            first line
            second line
            TOKEN_E
            noise after
        """.trimIndent()

        assertEquals("first line\nsecond line", extractMarkedSection(output, "TOKEN_S", "TOKEN_E"))
    }

    @Test
    fun ignoresStaleOutputBeforeStartMarker() {
        val output = "stale\nTOKEN_S\nfresh\nTOKEN_E\n"

        assertEquals("fresh", extractMarkedSection(output, "TOKEN_S", "TOKEN_E"))
    }

    @Test
    fun missingSectionReturnsEmptyString() {
        assertEquals("", extractMarkedSection("unrelated output", "TOKEN_S", "TOKEN_E"))
        assertEquals("", extractMarkedSection("", "TOKEN_S", "TOKEN_E"))
    }

    @Test
    fun missingEndMarkerReturnsCollectedText() {
        val output = "TOKEN_S\nvalue\n"

        assertEquals("value", extractMarkedSection(output, "TOKEN_S", "TOKEN_E"))
    }

    @Test
    fun multipleSectionsAreSplitIndependently() {
        val output = buildString {
            appendLine("A_S")
            appendLine("mic")
            appendLine("A_E")
            appendLine("B_S")
            appendLine("camera")
            appendLine("B_E")
        }

        assertEquals("mic", extractMarkedSection(output, "A_S", "A_E"))
        assertEquals("camera", extractMarkedSection(output, "B_S", "B_E"))
    }
}
