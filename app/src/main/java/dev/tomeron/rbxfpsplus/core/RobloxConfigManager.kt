package dev.tomeron.rbxfpsplus.core

import android.content.Context
import android.content.pm.PackageManager
import android.util.Base64

data class ConfigStatus(
    val appInstalled: Boolean,
    val fileExists: Boolean,
    val configuredFps: Int?,
    val backupExists: Boolean,
    val dataDir: String?,
    val detail: String
)

class RobloxConfigManager(context: Context) {
    private val appContext = context.applicationContext
    companion object {
        const val PACKAGE = "com.roblox.client"
        private const val CONFIG_RELATIVE_PATH = "files/exe/ClientSettings/ClientAppSettings.json"

        internal fun extractDataDir(packageDump: String): String? =
            Regex("dataDir=([^\\s]+)").find(packageDump)?.groupValues?.getOrNull(1)
    }

    private data class ConfigPaths(val file: String) {
        val directory = file.substringBeforeLast('/')
        val backup = "$file.rbxboost.bak"
        val noneMarker = "$file.rbxboost.none"
    }

    private suspend fun resolveDataDir(): String? {
        val packageManagerPath = try {
            @Suppress("DEPRECATION")
            appContext.packageManager.getApplicationInfo(PACKAGE, 0).dataDir
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }

        val shellDump = if (packageManagerPath.isNullOrBlank()) {
            RootShell.run("dumpsys package $PACKAGE", 5_000).stdout
        } else {
            ""
        }
        val shellPath = extractDataDir(shellDump)
        val candidates = listOfNotNull(packageManagerPath, shellPath).distinct()

        for (candidate in candidates) {
            if (!candidate.startsWith("/") || candidate.contains("/../")) continue
            val check = RootShell.run("[ -d ${RootShell.quote(candidate)} ]", 3_000)
            if (check.success) return candidate
        }
        return null
    }

    private fun paths(dataDir: String) = ConfigPaths("$dataDir/$CONFIG_RELATIVE_PATH")

    suspend fun inspect(): ConfigStatus {
        val installed = RootShell.run("pm path $PACKAGE", 4_000)
        if (!installed.success || installed.stdout.isBlank()) {
            return ConfigStatus(false, false, null, false, null, "Roblox not installed")
        }

        val dataDir = resolveDataDir()
            ?: return ConfigStatus(
                true, false, null, false, null,
                "Roblox data folder is not accessible. Open Roblox once, then run diagnostics again."
            )
        val p = paths(dataDir)
        val read = RootShell.run(
            "if [ -f ${RootShell.quote(p.file)} ]; then cat ${RootShell.quote(p.file)}; fi",
            4_000
        )
        if (!read.success) {
            return ConfigStatus(true, false, null, false, dataDir,
                read.stderr.ifBlank { "Unable to read configuration" })
        }
        val backup = RootShell.run(
            "[ -f ${RootShell.quote(p.backup)} ] || [ -f ${RootShell.quote(p.noneMarker)} ]",
            3_000
        ).success
        val fps = read.stdout.takeIf { it.isNotBlank() }?.let(FpsConfig::readConfiguredFps)
        return ConfigStatus(true, read.stdout.isNotBlank(), fps, backup, dataDir, "Diagnostics complete")
    }

    suspend fun apply(fps: Int): ShellResult {
        require(fps in FpsConfig.supportedValues)
        val installed = RootShell.run("pm path $PACKAGE", 4_000)
        if (!installed.success || installed.stdout.isBlank()) {
            return ShellResult(1, "", "Roblox not installed")
        }

        val dataDir = resolveDataDir()
            ?: return ShellResult(1, "", "Unable to resolve Roblox data folder. Open Roblox once and retry.")
        val p = paths(dataDir)
        val old = RootShell.run(
            "if [ -f ${RootShell.quote(p.file)} ]; then cat ${RootShell.quote(p.file)}; fi",
            4_000
        )
        if (!old.success) return old

        val merged = runCatching { FpsConfig.merge(old.stdout, fps) }
            .getOrElse {
                return ShellResult(1, "", "Existing JSON is invalid: ${it.message}. No file was changed.")
            }
        val encoded = Base64.encodeToString(merged.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val parent = p.directory
        val appRoot = dataDir

        val script = """
            set -eu
            am force-stop $PACKAGE
            app_owner=$(stat -c '%u:%g' ${RootShell.quote(appRoot)})
            umask 077
            mkdir -p ${RootShell.quote(parent)}
            chown "${'$'}app_owner" ${RootShell.quote(parent)}
            chmod 700 ${RootShell.quote(parent)}
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(parent)} || true

            if [ ! -e ${RootShell.quote(p.backup)} ] && [ ! -e ${RootShell.quote(p.noneMarker)} ]; then
                if [ -f ${RootShell.quote(p.file)} ]; then
                    cp -p ${RootShell.quote(p.file)} ${RootShell.quote(p.backup)}
                else
                    touch ${RootShell.quote(p.noneMarker)}
                    chown "${'$'}app_owner" ${RootShell.quote(p.noneMarker)}
                fi
            fi

            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote(p.file + ".tmp")}
            chown "${'$'}app_owner" ${RootShell.quote(p.file + ".tmp")}
            chmod 600 ${RootShell.quote(p.file + ".tmp")}
            mv ${RootShell.quote(p.file + ".tmp")} ${RootShell.quote(p.file)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(p.file)} || true
            echo CONFIG_APPLIED
        """.trimIndent()
        return RootShell.run(script, 10_000)
    }

    suspend fun restore(): ShellResult {
        val dataDir = resolveDataDir()
            ?: return ShellResult(1, "", "Unable to resolve Roblox data folder.")
        val p = paths(dataDir)
        val appRoot = dataDir
        val script = """
            set -eu
            if [ -f ${RootShell.quote(p.backup)} ]; then
                am force-stop $PACKAGE
                app_owner=$(stat -c '%u:%g' ${RootShell.quote(appRoot)})
                cp -p ${RootShell.quote(p.backup)} ${RootShell.quote(p.file + ".restore")}
                chown "${'$'}app_owner" ${RootShell.quote(p.file + ".restore")}
                mv ${RootShell.quote(p.file + ".restore")} ${RootShell.quote(p.file)}
                command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(p.file)} || true
                rm -f ${RootShell.quote(p.backup)} ${RootShell.quote(p.noneMarker)}
                echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(p.noneMarker)} ]; then
                am force-stop $PACKAGE
                rm -f ${RootShell.quote(p.file)} ${RootShell.quote(p.noneMarker)}
                rmdir ${RootShell.quote(p.directory)} 2>/dev/null || true
                echo REMOVED_CREATED_FILE
            else
                echo NO_BACKUP
                exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 10_000)
    }
}
