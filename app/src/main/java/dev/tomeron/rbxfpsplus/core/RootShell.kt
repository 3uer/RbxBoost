package dev.tomeron.rbxfpsplus.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class ShellResult(val exitCode: Int, val stdout: String, val stderr: String) {
    val success: Boolean get() = exitCode == 0
}

object RootShell {
    suspend fun run(command: String, timeoutMs: Long = 8_000): ShellResult = withContext(Dispatchers.IO) {
        try {
            withTimeout(timeoutMs + 1_000) {
                val process = ProcessBuilder("su", "-c", command).start()
                val stdout = ByteArrayOutputStream()
                val stderr = ByteArrayOutputStream()
                val outThread = Thread { process.inputStream.use { it.copyTo(stdout) } }.apply { start() }
                val errThread = Thread { process.errorStream.use { it.copyTo(stderr) } }.apply { start() }
                try {
                    val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
                    if (!finished) {
                        process.destroyForcibly()
                        outThread.join(300)
                        errThread.join(300)
                        return@withTimeout ShellResult(124, String(stdout.toByteArray(), Charsets.UTF_8), "Command timed out")
                    }
                    outThread.join(500)
                    errThread.join(500)
                    ShellResult(process.exitValue(), String(stdout.toByteArray(), Charsets.UTF_8).trim(), String(stderr.toByteArray(), Charsets.UTF_8).trim())
                } finally {
                    if (process.isAlive) process.destroyForcibly()
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            ShellResult(127, "", "${failure.javaClass.simpleName}: ${failure.message ?: "Root shell unavailable"}")
        }
    }

    suspend fun isRootAvailable(): Boolean {
        val result = run("id -u", 3_000)
        return result.success && result.stdout.trim() == "0"
    }

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
