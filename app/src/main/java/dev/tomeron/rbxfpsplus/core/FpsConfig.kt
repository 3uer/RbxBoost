package dev.tomeron.rbxfpsplus.core

import org.json.JSONObject

object FpsConfig {
    const val FPS_KEY = "DFIntTaskSchedulerTargetFps"
    const val CAP_KEY = "FFlagGameBasicSettingsFramerateCap"
    val supportedValues = listOf(60, 90, 120, 144, 165, 240)

    fun merge(original: String?, fps: Int): String {
        require(fps in supportedValues) { "Unsupported FPS value" }
        val root = if (original.isNullOrBlank()) JSONObject() else JSONObject(original)
        root.put(FPS_KEY, fps)
        root.put(CAP_KEY, "True")
        return root.toString(2)
    }

    fun readConfiguredFps(json: String): Int? = runCatching {
        JSONObject(json).optInt(FPS_KEY).takeIf { it > 0 }
    }.getOrNull()
}
