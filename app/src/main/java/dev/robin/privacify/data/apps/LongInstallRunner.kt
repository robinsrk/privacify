package dev.robin.privacify.data.apps

import android.util.Log
import dev.robin.privacify.domain.apps.ShellBackend
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Runs one long privileged command without touching the shared shell.
 *
 * `ShellUtils` bounds every command at 5–15 s and destroys its persistent root
 * shell when a command times out; it also retries a failed root command once.
 * An install of a large split bundle breaks all three assumptions: it can take
 * minutes, it must never be retried blind, and killing the shell mid-install is
 * not recoverable. So installs get their own process with their own bound.
 *
 * A timeout is reported as [Result.TimedOut], not as failure: the caller
 * settles it by reading the installed version back.
 */
class LongInstallRunner(
	private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
) {

	sealed interface Result {
		data class Completed(val exitCode: Int, val output: String) : Result {
			val succeeded: Boolean get() = exitCode == 0
		}

		data class TimedOut(val output: String) : Result

		data class Unavailable(val message: String) : Result
	}

	fun run(backend: ShellBackend, command: String): Result = when (backend) {
		ShellBackend.ROOT -> runRoot(command)
		ShellBackend.SHIZUKU -> runShizuku(command)
		ShellBackend.NONE -> Result.Unavailable("This action needs root or Shizuku")
	}

	private fun runRoot(command: String): Result {
		var process: Process? = null
		var stdin: DataOutputStream? = null
		return try {
			process = Runtime.getRuntime().exec("su")
			stdin = DataOutputStream(process.outputStream)
			val output = StringBuilder()
			val stdoutReader = readerThread(process.inputStream, output)
			val stderrReader = readerThread(process.errorStream, output)
			stdoutReader.start()
			stderrReader.start()

			stdin.writeBytes(command + "\n")
			stdin.writeBytes("exit\n")
			stdin.flush()

			val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
			if (!finished) {
				Log.w(TAG, "Install command timed out after ${timeoutMs}ms")
				process.destroyForcibly()
				// The readers are still draining whatever the killed shell wrote.
				stdoutReader.join(500)
				stderrReader.join(500)
				return Result.TimedOut(output.toString().trim())
			}
			stdoutReader.join(500)
			stderrReader.join(500)
			val exit = try {
				process.exitValue()
			} catch (_: IllegalThreadStateException) {
				-1
			}
			Result.Completed(exit, output.toString().trim())
		} catch (e: Exception) {
			Log.e(TAG, "Root install command failed", e)
			Result.Unavailable(e.message ?: "Root command failed")
		} finally {
			try {
				stdin?.close()
				process?.destroy()
			} catch (_: Exception) {
			}
		}
	}

	private fun runShizuku(command: String): Result {
		var process: Process? = null
		return try {
			val shizukuProcess = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
			process = shizukuProcess
			val output = StringBuilder()
			val stdoutReader = readerThread(shizukuProcess.inputStream, output)
			val stderrReader = readerThread(shizukuProcess.errorStream, output)
			stdoutReader.start()
			stderrReader.start()

			val finished = shizukuProcess.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
			if (!finished) {
				Log.w(TAG, "Shizuku install command timed out after ${timeoutMs}ms")
				shizukuProcess.destroy()
				stdoutReader.join(500)
				stderrReader.join(500)
				return Result.TimedOut(output.toString().trim())
			}
			stdoutReader.join(500)
			stderrReader.join(500)
			val exit = try {
				shizukuProcess.exitValue()
			} catch (_: IllegalThreadStateException) {
				-1
			}
			Result.Completed(exit, output.toString().trim())
		} catch (e: Exception) {
			Log.e(TAG, "Shizuku install command failed", e)
			Result.Unavailable(e.message ?: "Shizuku command failed")
		} finally {
			try {
				process?.destroy()
			} catch (_: Exception) {
			}
		}
	}

	private fun readerThread(
		stream: java.io.InputStream,
		target: StringBuilder,
	): Thread = Thread {
		try {
			BufferedReader(InputStreamReader(stream)).use { reader ->
				var line: String?
				while (reader.readLine().also { line = it } != null) {
					synchronized(target) { target.append(line).append('\n') }
				}
			}
		} catch (_: Exception) {
		}
	}

	companion object {
		private const val TAG = "LongInstallRunner"
		private const val DEFAULT_TIMEOUT_MS = 5 * 60 * 1000L
	}
}
