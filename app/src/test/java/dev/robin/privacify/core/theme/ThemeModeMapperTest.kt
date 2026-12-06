package dev.robin.privacify.core.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeMapperTest {
    @Test fun roundTrip() {
        for (mode in AppThemeMode.entries) assertEquals(mode, mode.toDataStoreValue().toAppThemeMode())
    }

    @Test fun unknownValueFallsBackToSystem() {
        assertEquals(AppThemeMode.System, "Nonsense".toAppThemeMode())
    }
}
