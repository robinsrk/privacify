package dev.robin.privacify.pro.utils

import android.os.SystemClock
import android.util.Log
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Central shell access for root / Shizuku.
 *
 * Reliability notes:
 *  - A single persistent root shell is kept open after the first successful `su`,
 *    so polling loops no longer spawn a new `su` process (and two `su` processes per
 *    command through [isRootAvailable]) every second.
 *  - Every backend call is bounded by a timeout. Shizuku used to call `waitFor()`
 *    without a timeout, which could hang the automation service forever.
 *  - Root availability is cached. A failing device-locked `su` prompt no longer
 *    stalls every subsequent command for the full timeout.
 *  - If the persistent shell is unavailable on a ROM, the previous one-shot
 *    behaviour is used as a fallback.
 */
object ShellUtils {

    private const val TAG = "ShellUtils"
    private const val ROOT_TIMEOUT_MS = 5_000L
    private const val OUTPUT_TIMEOUT_MS = 8_000L
    private const val BATCH_TIMEOUT_MS = 15_000L
    private const val ROOT_CACHE_TTL_MS = 60_000L
    private const val MAX_PERSISTENT_FAILURES = 3
    private const val PERSISTENT_RETRY_COOLDOWN_MS = 5 * 60_000L
    private const val READER_CLOSED = "__PRIVACIFY_SHELL_READER_CLOSED__"

    @Volatile
    private var binderReceived = false

    var shellTypePreference: String = "auto"
        set(value) {
            field = value
            invalidateRootCache()
            Log.d(TAG, "Shell type preference set to: $value")
        }

    init {
        try {
            Shizuku.addBinderReceivedListenerSticky {
                binderReceived = true
                Log.d(TAG, "Shizuku binder received")
            }
            Shizuku.addBinderDeadListener {
                binderReceived = false
                Log.d(TAG, "Shizuku binder dead")
            }
            if (Shizuku.pingBinder()) {
                binderReceived = true
                Log.d(TAG, "Shizuku binder already available on init")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to setup Shizuku listeners", e)
        }
    }

    // ---------------------------------------------------------------------
    // Persistent root shell
    // ---------------------------------------------------------------------

    private data class ShellResult(val output: String, val success: Boolean)

    private val rootShellLock = Any()

    @Volatile
    private var rootShell: Process? = null

    @Volatile
    private var rootShellReader: Thread? = null

    /**
     * One queue per shell. A queue shared across shells let a dying shell's
     * sentinel leak into the next shell's command stream, which made every new
     * persistent shell look dead immediately.
     */
    private var rootShellLines = LinkedBlockingQueue<String>()
    private val commandSequence = AtomicLong(0L)

    @Volatile
    private var persistentFailures = 0

    @Volatile
    private var persistentDisabledUntil = 0L

    @Volatile
    private var lastRootCheckAt = 0L

    @Volatile
    private var lastRootCheckResult = false

    fun invalidateRootCache() {
        lastRootCheckAt = 0L
    }

    /**
     * Clears the root backoff after a user unlock. Root/Shizuku can fail while
     * the device is locked (Pixel OS); retrying immediately on unlock is what
     * makes Auto Guard restore the kill switches quickly.
     */
    fun resetRootBackoff() {
        invalidateRootCache()
        // Deliberately lock-free: this is called from broadcast receivers on the
        // main thread and must never wait for a long-running shell command.
        persistentFailures = 0
        persistentDisabledUntil = 0L
    }

    /** Must be called while holding [rootShellLock]. */
    private fun ensureRootShellLocked(): Process? {
        val existing = rootShell
        if (existing != null && existing.isAlive) return existing

        destroyRootShellLocked()
        return try {
            val process = ProcessBuilder("su").redirectErrorStream(true).start()
            val lines = LinkedBlockingQueue<String>()
            val reader = Thread {
                try {
                    BufferedReader(InputStreamReader(process.inputStream)).use { bufferedReader ->
                        while (true) {
                            val line = bufferedReader.readLine() ?: break
                            lines.offer(line)
                        }
                    }
                } catch (_: Exception) {
                    // Shell died; the sentinel below wakes any waiting command.
                } finally {
                    val exit = try {
                        process.waitFor(200, TimeUnit.MILLISECONDS)
                        if (process.isAlive) "alive" else process.exitValue().toString()
                    } catch (_: Exception) {
                        "unknown"
                    }
                    Log.w(TAG, "Root shell reader EOF, exit=$exit")
                    lines.offer(READER_CLOSED)
                }
            }
            reader.isDaemon = true
            reader.name = "privacify-root-shell"
            reader.start()
            rootShell = process
            rootShellReader = reader
            rootShellLines = lines
            Log.d(TAG, "Persistent root shell started")
            process
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start persistent root shell", e)
            null
        }
    }

    /** Must be called while holding [rootShellLock]. */
    private fun destroyRootShellLocked() {
        val process = rootShell
        rootShell = null
        rootShellReader = null
        rootShellLines.clear()
        try {
            process?.destroyForcibly()
        } catch (_: Exception) {
        }
    }

    /**
     * Runs [command] in the persistent shell.
     *
     * Returns null when the shell is unusable (could not start, died, or timed out),
     * in which case callers fall back to a one-shot `su` invocation.
     */
    private fun runPersistentRoot(command: String, timeoutMs: Long): ShellResult? {
        synchronized(rootShellLock) {
            val process = ensureRootShellLocked() ?: run {
                registerPersistentFailure()
                return null
            }
            val lines = rootShellLines

            val id = commandSequence.incrementAndGet()
            val begin = "__PRIV_BEGIN_${id}__"
            val end = "__PRIV_END_${id}__"
            val exitPrefix = "__PRIV_EXIT_${id}__:"

            // A subshell, not `{ ... ; }`: the latter is a syntax error when the
            // command ends with a newline (the batch runner always does), and
            // the root shell exits on the error instead of continuing.
            val script = "echo $begin\n( $command\n) 2>&1\n" +
                "echo \"$exitPrefix\$?\"\necho $end\n"
            try {
                val outputStream = process.outputStream
                outputStream.write(script.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            } catch (e: Exception) {
                Log.w(TAG, "Persistent shell write failed", e)
                destroyRootShellLocked()
                registerPersistentFailure()
                return null
            }

            val output = StringBuilder()
            var exitCode: Int? = null
            var collecting = false
            val deadline = SystemClock.elapsedRealtime() + timeoutMs

            while (true) {
                val remaining = deadline - SystemClock.elapsedRealtime()
                if (remaining <= 0) {
                    Log.w(TAG, "Persistent shell timed out after ${timeoutMs}ms: ${command.take(80)}")
                    destroyRootShellLocked()
                    registerPersistentFailure()
                    return null
                }
                val line = try {
                    lines.poll(remaining, TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    destroyRootShellLocked()
                    return null
                } ?: continue

                if (line == READER_CLOSED) {
                    Log.w(TAG, "Persistent root shell closed unexpectedly")
                    destroyRootShellLocked()
                    registerPersistentFailure()
                    return null
                }
                if (line == begin) {
                    collecting = true
                    continue
                }
                if (!collecting) {
                    // Anything before our marker is shell/su diagnostics. Do not
                    // drop it silently: it is the only clue when a root shell dies.
                    Log.d(TAG, "root shell said before marker: ${line.take(200)}")
                    continue
                }
                if (line == end) break
                if (line.startsWith(exitPrefix)) {
                    exitCode = line.removePrefix(exitPrefix).trim().toIntOrNull()
                    continue
                }
                output.append(line).append('\n')
            }

            persistentFailures = 0
            // A missing exit code means the command never reported completion
            // (for example the shell was replaced mid-command). Do not treat
            // that as success: a silently failed write must not look applied.
            return ShellResult(output.toString(), exitCode == 0)
        }
    }

    private fun registerPersistentFailure() {
        persistentFailures += 1
        if (persistentFailures >= MAX_PERSISTENT_FAILURES) {
            // Recover after a cool-down: a locked-device `su` prompt or a
            // temporarily denied grant should not disable the fast path forever.
            persistentDisabledUntil = SystemClock.elapsedRealtime() + PERSISTENT_RETRY_COOLDOWN_MS
            persistentFailures = 0
            Log.w(TAG, "Persistent root shell unavailable; retrying in 5 minutes")
        }
    }

    private fun shouldUsePersistentRoot(): Boolean {
        if (shellTypePreference.equals("shizuku", true)) return false
        return SystemClock.elapsedRealtime() >= persistentDisabledUntil
    }

    // ---------------------------------------------------------------------
    // One-shot root shell (fallback)
    // ---------------------------------------------------------------------

    private fun runRootCommandOneShot(command: String, timeoutMs: Long): ShellResult {
        var process: Process? = null
        var os: DataOutputStream? = null
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        return try {
            process = Runtime.getRuntime().exec("su")
            os = DataOutputStream(process.outputStream)

            val stdoutReader = Thread {
                try {
                    BufferedReader(InputStreamReader(process.inputStream)).use { br ->
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            stdout.append(line).append('\n')
                        }
                    }
                } catch (_: Exception) {
                }
            }
            val stderrReader = Thread {
                try {
                    BufferedReader(InputStreamReader(process.errorStream)).use { br ->
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            stderr.append(line).append('\n')
                        }
                    }
                } catch (_: Exception) {
                }
            }
            stdoutReader.start()
            stderrReader.start()

            os.writeBytes(command + "\n")
            os.writeBytes("exit\n")
            os.flush()

            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                Log.w(TAG, "One-shot root command timed out after ${timeoutMs}ms")
                process.destroyForcibly()
            }
            stdoutReader.join(750)
            stderrReader.join(750)

            val success = finished && try {
                process.exitValue() == 0
            } catch (_: IllegalThreadStateException) {
                false
            }
            logShellOutput("root", stdout, stderr)
            ShellResult(stdout.toString().trim(), success)
        } catch (e: Exception) {
            Log.e(TAG, "root command failed", e)
            ShellResult("", false)
        } finally {
            try {
                os?.close()
                process?.destroy()
            } catch (_: IOException) {
            }
        }
    }

    private fun logShellOutput(kind: String, stdout: StringBuilder, stderr: StringBuilder) {
        if (stdout.isNotEmpty() && stdout.length <= 300) {
            Log.d(TAG, "$kind stdout: $stdout")
        }
        if (stderr.isNotEmpty()) {
            Log.d(TAG, "$kind stderr: ${stderr.take(300)}")
        }
    }

    // ---------------------------------------------------------------------
    // Shizuku
    // ---------------------------------------------------------------------

    private fun runShizukuCommandResult(command: String, timeoutMs: Long): ShellResult {
        var process: Process? = null
        val stdout = StringBuilder()
        val stderr = StringBuilder()
        return try {
            val shizukuProcess = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            process = shizukuProcess

            val stdoutReader = Thread {
                try {
                    BufferedReader(InputStreamReader(shizukuProcess.inputStream)).use { br ->
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            stdout.append(line).append('\n')
                        }
                    }
                } catch (_: Exception) {
                }
            }
            val stderrReader = Thread {
                try {
                    BufferedReader(InputStreamReader(shizukuProcess.errorStream)).use { br ->
                        var line: String?
                        while (br.readLine().also { line = it } != null) {
                            stderr.append(line).append('\n')
                        }
                    }
                } catch (_: Exception) {
                }
            }
            stdoutReader.start()
            stderrReader.start()

            val finished = shizukuProcess.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                Log.w(TAG, "Shizuku command timed out after ${timeoutMs}ms")
                shizukuProcess.destroyForcibly()
            }
            stdoutReader.join(750)
            stderrReader.join(750)

            if (stderr.isNotEmpty()) {
                Log.d(TAG, "Shizuku stderr: ${stderr.take(300)}")
            }
            val success = finished && try {
                shizukuProcess.exitValue() == 0
            } catch (_: IllegalThreadStateException) {
                false
            }
            ShellResult(stdout.toString().trim(), success)
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku command failed", e)
            ShellResult("", false)
        } finally {
            try {
                process?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    // ---------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------

    fun setShellType(type: String) {
        shellTypePreference = type
    }

    fun runRootCommand(command: String): Boolean {
        return runRootCommandResult(command, ROOT_TIMEOUT_MS)?.success ?: false
    }

    private fun runRootCommandResult(command: String, timeoutMs: Long): ShellResult? {
        if (shouldUsePersistentRoot()) {
            runPersistentRoot(command, timeoutMs)?.let { return it }
        }
        return runRootCommandOneShot(command, timeoutMs)
    }

    fun isRootAvailable(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (lastRootCheckAt != 0L && now - lastRootCheckAt < ROOT_CACHE_TTL_MS) {
            return lastRootCheckResult
        }

        // Do not trust "the process started" as proof of root: some ROMs ship
        // an `su` stub that exits successfully without granting anything. Only
        // `id` reporting uid=0 counts, otherwise the app would believe writes
        // succeeded and report sensors as blocked when nothing was applied.
        val result = runRootCommandResult("id", ROOT_TIMEOUT_MS)
        val available = result != null && result.success && result.output.contains("uid=0")
        if (!available) {
            Log.w(
                TAG,
                "isRootAvailable=false success=${result?.success} out=${result?.output?.take(120)}"
            )
        }
        lastRootCheckResult = available
        lastRootCheckAt = SystemClock.elapsedRealtime()
        return available
    }

    /**
     * True when the backend selected by the user (root, Shizuku, or auto) can
     * run commands. Respects the preference so choosing Shizuku never triggers
     * a surprise `su` prompt.
     */
    fun isBackendReady(): Boolean {
        return try {
            when (shellTypePreference.lowercase()) {
                "root" -> isRootAvailable()
                "shizuku" -> isShizukuReady()
                else -> isRootAvailable() || isShizukuReady()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun runAdbCommand(command: String): Boolean {
        var process: Process? = null
        return try {
            val shellCmd = if (command.startsWith("adb ")) {
                command.removePrefix("adb ")
            } else {
                command
            }
            process = Runtime.getRuntime().exec(arrayOf("adb", "shell", shellCmd))
            val finished = process.waitFor(ROOT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            if (!finished) process.destroyForcibly()
            finished && process.exitValue() == 0
        } catch (e: Exception) {
            Log.e(TAG, "adb command failed", e)
            false
        } finally {
            process?.destroy()
        }
    }

    fun isShizukuAvailable(): Boolean {
        return try {
            val available = Shizuku.pingBinder()
            if (available) {
                binderReceived = true
            }
            available
        } catch (e: Exception) {
            Log.d(TAG, "Shizuku not available: ${e.message}")
            false
        }
    }

    fun isShizukuGranted(): Boolean {
        if (!binderReceived && !Shizuku.pingBinder()) {
            return false
        }

        return try {
            Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku permission check failed", e)
            false
        }
    }

    fun isShizukuReady(): Boolean {
        return isShizukuAvailable() && isShizukuGranted()
    }

    fun requestShizukuPermission(requestCode: Int, callback: Shizuku.OnRequestPermissionResultListener) {
        try {
            Shizuku.addRequestPermissionResultListener(callback)
            Shizuku.requestPermission(requestCode)
        } catch (e: Exception) {
            Log.e(TAG, "Shizuku permission request failed", e)
        }
    }

    fun getShizukuStatus(context: android.content.Context? = null): String {
        val pingResult = try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            Log.d(TAG, "Shizuku ping failed: ${e.message}")
            if (context != null) {
                val packageInstalled = try {
                    context.packageManager.getPackageInfo("rikka.shizuku.privileged.api", 0)
                    true
                } catch (_: Exception) {
                    false
                }
                return if (!packageInstalled) "Not installed" else "Not running"
            }
            return "Not installed"
        }

        if (!pingResult) return "Not running"

        val granted = try {
            Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            Log.d(TAG, "Shizuku checkSelfPermission failed: ${e.message}")
            false
        }
        return if (!granted) "Not granted" else "Ready"
    }

    fun checkShizukuPackageInstalled(context: android.content.Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("rikka.shizuku.privileged.api", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isShizukuAutoStartEnabled(context: android.content.Context): Boolean {
        return try {
            val prefs = context.getSharedPreferences("shizuku_prefs", android.content.Context.MODE_PRIVATE)
            prefs.getBoolean("auto_start", false)
        } catch (_: Exception) {
            false
        }
    }

    fun requestShizukuAutoStart(context: android.content.Context): Boolean {
        return try {
            val intent = android.content.Intent("moe.shizuku.action.REQUEST_AUTO_START")
            intent.setPackage("rikka.shizuku.privileged.api")
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to request Shizuku autostart", e)
            false
        }
    }

    fun openShizukuAutoStartSettings(context: android.content.Context) {
        try {
            val intent = android.content.Intent("moe.shizuku.action.APP_SETTINGS")
            intent.setPackage("rikka.shizuku.privileged.api")
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Shizuku settings", e)
            openShizukuSettings(context)
        }
    }

    fun openShizukuSettings(context: android.content.Context) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage("rikka.shizuku.privileged.api")
            if (intent != null) {
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                val settingsIntent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:rikka.shizuku.privileged.api")
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open Shizuku", e)
        }
    }

    fun runShizukuCommand(command: String): Boolean {
        return runShizukuCommandResult(command, ROOT_TIMEOUT_MS).success
    }

    fun runCommandWithFallback(command: String): Boolean {
        return executeWithPreferredBackend(command, ROOT_TIMEOUT_MS).success
    }

    fun runRootCommandWithOutput(command: String): String {
        return runRootCommandResult(command, OUTPUT_TIMEOUT_MS)?.output ?: ""
    }

    fun runShizukuCommandWithOutput(command: String): String {
        return runShizukuCommandResult(command, OUTPUT_TIMEOUT_MS).output
    }

    fun runCommandWithFallbackOutput(command: String): String {
        return executeWithPreferredBackend(command, OUTPUT_TIMEOUT_MS).output
    }

    /**
     * Executes several commands in one shell invocation and returns their stdout
     * in the same order. This avoids one root round-trip per command in the
     * automation safety net and location checks.
     */
    fun runCommandsWithFallbackOutput(vararg commands: String): List<String> {
        if (commands.isEmpty()) return emptyList()

        val session = "P${SystemClock.elapsedRealtime()}_${commandSequence.incrementAndGet()}"
        val tokens = commands.indices.map { "${session}_$it" }
        val script = buildString {
            commands.forEachIndexed { index, command ->
                append("echo ${tokens[index]}_S\n")
                append(command)
                append("\necho ${tokens[index]}_E\n")
            }
        }

        val raw = executeWithPreferredBackend(script, BATCH_TIMEOUT_MS).output
        return tokens.map { token ->
            extractMarkedSection(raw, "${token}_S", "${token}_E")
        }
    }

    private fun executeWithPreferredBackend(command: String, timeoutMs: Long): ShellResult {
        return when (shellTypePreference.lowercase()) {
            "root" -> {
                if (isRootAvailable()) runRootCommandResult(command, timeoutMs) ?: ShellResult("", false)
                else ShellResult("", false)
            }
            "shizuku" -> {
                if (isShizukuReady()) runShizukuCommandResult(command, timeoutMs)
                else ShellResult("", false)
            }
            else -> when {
                isRootAvailable() -> runRootCommandResult(command, timeoutMs) ?: ShellResult("", false)
                isShizukuReady() -> runShizukuCommandResult(command, timeoutMs)
                else -> ShellResult("", false)
            }
        }
    }
}
