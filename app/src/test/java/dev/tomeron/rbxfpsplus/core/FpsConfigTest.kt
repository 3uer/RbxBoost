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

    @Test fun mergeDoesNotAddUnrelatedOrUnverifiedFlags() {\n        val merged = FpsConfig.merge(null, 90)\n        val json = org.json.JSONObject(merged)\n        assertEquals(1, json.length())\n        assertEquals(90, json.getInt(FpsConfig.FPS_KEY))\n    }\n\n    @Test fun mergeCreatesConfigWhenNoneExists() {
        val merged = FpsConfig.merge(null, 90)
        assertEquals(90, FpsConfig.readConfiguredFps(merged))
    }

    @Test fun rejectsUnsupportedFps() {
        assertThrows(IllegalArgumentException::class.java) { FpsConfig.merge(null, 121) }
    }

    @Test fun malformedJsonIsNotSilentlyOverwritten() {
        assertThrows(org.json.JSONException::class.java) { FpsConfig.merge("not-json", 120) }
    }
}
