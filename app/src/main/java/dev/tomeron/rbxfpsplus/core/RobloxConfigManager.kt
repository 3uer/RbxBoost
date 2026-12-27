package dev.tomeron.rbxfpsplus.core

import android.util.Base64

data class ConfigStatus(
    val appInstalled: Boolean,
    val fileExists: Boolean,
    val configuredFps: Int?,
    val backupExists: Boolean,
    val detail: String
)

class RobloxConfigManager {
    companion object {
        const val PACKAGE = "com.roblox.client"
        private const val APP_DIR = "/data/user/0/$PACKAGE"
        private const val FILES_DIR = "$APP_DIR/files"
        private const val EXE_DIR = "$FILES_DIR/exe"
        private const val DIR = "$EXE_DIR/ClientSettings"
        private const val FILE = "$DIR/ClientAppSettings.json"
        private const val BACKUP = "$FILE.rbxboost.bak"
        private const val NONE_MARKER = "$FILE.rbxboost.none"
    }

    suspend fun inspect(): ConfigStatus {
        val installed = RootShell.run("pm path $PACKAGE", 4_000)
        if (!installed.success || installed.stdout.isBlank()) {
            return ConfigStatus(false, false, null, false, "Roblox не найден")
        }
        val read = RootShell.run("if [ -f ${RootShell.quote(FILE)} ]; then cat ${RootShell.quote(FILE)}; fi", 4_000)
        if (!read.success) return ConfigStatus(true, false, null, false, read.stderr.ifBlank { "Не удалось прочитать конфигурацию" })
        val backup = RootShell.run("[ -f ${RootShell.quote(BACKUP)} ] || [ -f ${RootShell.quote(NONE_MARKER)} ]", 3_000).success
        val fps = read.stdout.takeIf { it.isNotBlank() }?.let(FpsConfig::readConfiguredFps)
        return ConfigStatus(true, read.stdout.isNotBlank(), fps, backup, "Проверка завершена")
    }

    suspend fun apply(fps: Int): ShellResult {
        require(fps in FpsConfig.supportedValues)
        val installed = RootShell.run("pm path $PACKAGE", 4_000)
        if (!installed.success || installed.stdout.isBlank()) return ShellResult(1, "", "Roblox не установлен")

        val old = RootShell.run("if [ -f ${RootShell.quote(FILE)} ]; then cat ${RootShell.quote(FILE)}; fi", 4_000)
        if (!old.success) return old
        val merged = runCatching { FpsConfig.merge(old.stdout, fps) }
            .getOrElse { return ShellResult(1, "", "Текущий JSON повреждён: ${it.message}. Файл не изменён.") }
        val encoded = Base64.encodeToString(merged.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val script = """
            set -eu
            am force-stop ${PACKAGE}
            app_owner=$(stat -c '%u:%g' ${RootShell.quote(APP_DIR)})
            umask 077
            for dir in ${RootShell.quote(EXE_DIR)} ${RootShell.quote(DIR)}; do
              if [ ! -d "${'" ]; then
                mkdir "$dir"
                chown "${'" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "$app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir" ]; then
                mkdir "${'"
                chown "${'" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "$app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir"
                chown "${'" "${'"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "$app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir"
                chmod 700 "${'"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "$app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" "$dir"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "$app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" "${'"
                chmod 700 "$dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir"
                chmod 700 "${'"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}dir"
              fi
            done
            command -v restorecon >/dev/null 2>&1 && restorecon -R ${RootShell.quote(EXE_DIR)} || true
            if [ ! -e ${RootShell.quote(BACKUP)} ] && [ ! -e ${RootShell.quote(NONE_MARKER)} ]; then
              if [ -f ${RootShell.quote(FILE)} ]; then cp -p ${RootShell.quote(FILE)} ${RootShell.quote(BACKUP)}; else touch ${RootShell.quote(NONE_MARKER)}; fi
            fi
            printf %s ${RootShell.quote(encoded)} | base64 -d > ${RootShell.quote("$FILE.tmp")}
            chown "${'" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
}app_owner" ${RootShell.quote("$FILE.tmp")}
            chmod 600 ${RootShell.quote("$FILE.tmp")}
            mv ${RootShell.quote("$FILE.tmp")} ${RootShell.quote(FILE)}
            command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
            cat ${RootShell.quote(FILE)}
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }

    suspend fun restore(): ShellResult {
        val script = """
            set -eu
            if [ -f ${RootShell.quote(BACKUP)} ]; then
              am force-stop ${PACKAGE}
              cp -p ${RootShell.quote(BACKUP)} ${RootShell.quote("$FILE.restore")}
              mv ${RootShell.quote("$FILE.restore")} ${RootShell.quote(FILE)}
              command -v restorecon >/dev/null 2>&1 && restorecon ${RootShell.quote(FILE)} || true
              rm -f ${RootShell.quote(BACKUP)} ${RootShell.quote(NONE_MARKER)}
              echo RESTORED_BACKUP
            elif [ -f ${RootShell.quote(NONE_MARKER)} ]; then
              rm -f ${RootShell.quote(FILE)} ${RootShell.quote(NONE_MARKER)}
              rmdir ${RootShell.quote(DIR)} 2>/dev/null || true
              rmdir ${RootShell.quote(EXE_DIR)} 2>/dev/null || true
              echo REMOVED_CREATED_FILE
            else
              echo NO_BACKUP
              exit 2
            fi
        """.trimIndent()
        return RootShell.run(script, 8_000)
    }
}
