package org.imdtv.iptvtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TabsTest {
    @Test fun recordingsHiddenWhenOff() = assertFalse(Tab.RECORDINGS in visibleTabs(false))
    @Test fun recordingsBeforeSettingsWhenOn() =
        assertEquals(listOf(Tab.SEARCH, Tab.LIVE, Tab.MOVIES, Tab.SERIES, Tab.RECORDINGS, Tab.SETTINGS), visibleTabs(true))

    @Test fun simpleModeKeepsToWatching() {
        simpleMode = true
        try {
            assertEquals(listOf(Tab.SEARCH, Tab.LIVE, Tab.MOVIES, Tab.SERIES, Tab.SETTINGS), visibleTabs(true, true))
            assertEquals(true, org.imdtv.iptvtv.ui.settings.SettingsGroup.SYSTEM in org.imdtv.iptvtv.ui.settings.settingsGroups(true)) // where it is switched off again
        } finally { simpleMode = false }
    }
}
