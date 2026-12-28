package dev.tomeron.rbxfpsplus.core

import android.content.Context

data class GameManagerStatus(
    val currentMode: String?,
    val fpsOverride: Int?,
    val customModeAvailable: Boolean,
    val restoreAvailable: Boolean,
    val detail: String
)

class GameManagerManager(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    companion object {
        const val PACKAGE = RobloxConfigManager.PACKAGE
        private const val PREFS = "game_manager_state"
        private const val KEY_PREVIOUS_MODE = "previous_mode"
        private const val KEY_PREVIOUS_FPS = "previous_fps"

        internal fun parseCurrentMode(output: String): String? =
            Regex("current mode:\\s*([a-zA-Z0-9_-]+)", RegexOption.IGNORE_CASE)
                .find(output)?.groupValues?.getOrNull(1)?.lowercase()

        internal fun parseCustomFps(output: String): Int? {
            val custom = Regex("Game Mode:\\s*4,([^\\]]*)", RegexOption.IGNORE_CASE)
                .find(output)?.groupValues?.getOrNull(1) ?: return null
            val raw = Regex("Fps:\\s*([^,\\]]*)", RegexOption.IGNORE_CASE)
                .find(custom)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            return raw.toIntOrNull()?.takeIf { it > 0 }
        }

        internal fun supportsCustomMode(output: String): Boolean =
            Regex("available game modes:.*\\bcustom\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(output)
    }

    suspend fun inspect(): GameManagerStatus {
        val modes = RootShell.run("cmd game list-modes $PACKAGE", 4_000)
        val configs = RootShell.run("cmd game list-configs $PACKAGE", 4_000)
        if (!modes.success) {
            return GameManagerStatus(null, null, false, false,
                modes.stderr.ifBlank { modes.stdout }.ifBlank { "GameManager unavailable" })
        }
        if (!configs.success) {
            return GameManagerStatus(parseCurrentMode(modes.stdout), null, supportsCustomMode(modes.stdout),
                preferences.contains(KEY_PREVIOUS_MODE),
                configs.stderr.ifBlank { configs.stdout }.ifBlank { "Unable to read GameManager config" })
        }
        return GameManagerStatus(
            currentMode = parseCurrentMode(modes.stdout),
            fpsOverride = parseCustomFps(configs.stdout),
            customModeAvailable = supportsCustomMode(modes.stdout),
            restoreAvailable = preferences.contains(KEY_PREVIOUS_MODE) || parseCustomFps(configs.stdout) != null,
            detail = "GameManager diagnostics complete"
        )
    }

    suspend fun apply(fps: Int): ShellResult {
        require(fps in listOf(60, 90, 120)) { "Choose 60, 90, or 120 FPS." }
        val before = inspect()
        if (!before.customModeAvailable) {
            return ShellResult(1, "", "This Android build does not expose GameManager custom mode for Roblox.")
        }
        if (!preferences.contains(KEY_PREVIOUS_MODE)) {
            preferences.edit()
                .putString(KEY_PREVIOUS_MODE, before.currentMode ?: "performance")
                .putInt(KEY_PREVIOUS_FPS, before.fpsOverride ?: 0)
                .apply()
        }

        val set = RootShell.run("cmd game set --fps $fps $PACKAGE", 5_000)
        if (!set.success) return set
        val activate = RootShell.run("cmd game mode custom $PACKAGE", 5_000)
        if (!activate.success) return activate

        val after = inspect()
        return if (after.currentMode == "custom" && after.fpsOverride == fps) {
            ShellResult(0, "GAME_MANAGER_APPLIED:$fps", "")
        } else {
            ShellResult(1, "", "Android did not retain the requested FPS override. ${after.detail}")
        }
    }

    suspend fun restore(): ShellResult {
        val previousMode = preferences.getString(KEY_PREVIOUS_MODE, "performance")
            ?.takeIf { it in listOf("standard", "performance", "battery", "custom") }
            ?: "performance"
        val previousFps = preferences.getInt(KEY_PREVIOUS_FPS, 0)
        val clear = RootShell.run("cmd game set --fps $previousFps $PACKAGE", 5_000)
        if (!clear.success) return clear
        val mode = RootShell.run("cmd game mode $previousMode $PACKAGE", 5_000)
        if (!mode.success) return mode
        preferences.edit().remove(KEY_PREVIOUS_MODE).remove(KEY_PREVIOUS_FPS).apply()
        return ShellResult(0, "GAME_MANAGER_RESTORED:$previousMode:$previousFps", "")
    }
}
