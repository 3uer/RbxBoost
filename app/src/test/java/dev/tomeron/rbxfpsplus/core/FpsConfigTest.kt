package dev.tomeron.rbxfpsplus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FpsConfigTest {
    @Test fun mergePreservesExistingFlagsAndSetsFps() {
        val merged = FpsConfig.merge("""{"CustomFlag":"keep","DFIntTaskSchedulerTargetFps":60}""", 120)
        assertEquals("keep", org.json.JSONObject(merged).getString("CustomFlag"))
        assertEquals(120, org.json.JSONObject(merged).getInt(FpsConfig.FPS_KEY))
    }

    @Test fun mergeDoesNotAddUnrelatedOrUnverifiedFlags() {
        val merged = FpsConfig.merge(null, 90)
        val json = org.json.JSONObject(merged)
        assertEquals(1, json.length())
        assertEquals(90, json.getInt(FpsConfig.FPS_KEY))
    }

    @Test fun mergeCreatesConfigWhenNoneExists() {
        val merged = FpsConfig.merge(null, 90)
        assertEquals(90, FpsConfig.readConfiguredFps(merged))
    }

    @Test fun rejectsUnsupportedFps() {
        assertThrows(IllegalArgumentException::class.java) { FpsConfig.merge(null, 121) }
    }

    @Test fun malformedJsonIsNotSilentlyOverwritten() {
        assertThrows(org.json.JSONException::class.java) { FpsConfig.merge("not-json", 120) }
    }

    @Test fun extractsAndroidReportedRobloxDataDirectory() {
        val dump = "Package [com.roblox.client]\\n    dataDir=/data/user/0/com.roblox.client\\n"
        assertEquals("/data/user/0/com.roblox.client", RobloxConfigManager.extractDataDir(dump))
    }

    @Test fun missingDataDirectoryIsNotGuessed() {
        assertEquals(null, RobloxConfigManager.extractDataDir("Package [com.roblox.client]"))
    }
}
