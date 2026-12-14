package dev.robin.privacify.data.apps

import dev.robin.privacify.domain.apps.AppActionResult
import dev.robin.privacify.domain.apps.AppControlRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class BatchAction { UNINSTALL, FREEZE, CLEAR_CACHE, FORCE_STOP }

data class BatchState(
	val running: Boolean = false,
	val action: BatchAction? = null,
	val total: Int = 0,
	val completed: Int = 0,
	val currentPackage: String? = null,
	val failures: List<String> = emptyList(),
	val finished: Boolean = false
)

/** Human readable progress line, e.g. `2 done · 1 failed`. */
fun batchSummary(state: BatchState): String {
	val done = state.completed - state.failures.size
	return if (state.failures.isEmpty()) "$done done" else "$done done · ${state.failures.size} failed"
}

/**
 * Runs one batch at a time over [repository], reporting progress through [state].
 *
 * The scope is owned here, so a batch keeps running while no screen observes it.
 */
class AppControlCoordinator(private val repository: AppControlRepository) {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
	private val cancelling = AtomicBoolean(false)
	private val mutableState = MutableStateFlow(BatchState())
	val state: StateFlow<BatchState> = mutableState

	private var job: Job? = null

	@Synchronized
	fun start(action: BatchAction, packages: List<String>, freeze: Boolean = true) {
		if (packages.isEmpty()) return
		if (job?.isActive == true || mutableState.value.running) return
		cancelling.set(false)
		mutableState.value = BatchState(running = true, action = action, total = packages.size)
		job = scope.launch {
			val failures = mutableListOf<String>()
			var completed = 0
			for (packageName in packages) {
				if (cancelling.get()) break
				mutableState.value = mutableState.value.copy(currentPackage = packageName)
				val result = perform(action, packageName, freeze)
				completed++
				if (result !is AppActionResult.Success && result !is AppActionResult.Requested) {
					failures += "$packageName: ${result.message()}"
				}
				mutableState.value = mutableState.value.copy(
					completed = completed,
					failures = failures.toList()
				)
			}
			mutableState.value = mutableState.value.copy(
				running = false,
				currentPackage = null,
				finished = true
			)
		}
	}

	/** Requests that the batch stop after the package currently in flight. */
	fun cancel() {
		cancelling.set(true)
	}

	fun dismiss() {
		mutableState.value = BatchState()
	}

	private suspend fun perform(action: BatchAction, packageName: String, freeze: Boolean): AppActionResult =
		try {
			when (action) {
				BatchAction.UNINSTALL -> repository.uninstall(packageName)
				BatchAction.FREEZE -> repository.freeze(packageName, freeze)
				BatchAction.CLEAR_CACHE -> repository.clearCache(packageName)
				BatchAction.FORCE_STOP -> repository.forceStop(packageName)
			}
		} catch (e: CancellationException) {
			throw e
		} catch (e: Exception) {
			AppActionResult.Failure(e.message ?: e.javaClass.simpleName)
		}

	private fun AppActionResult.message(): String = when (this) {
		is AppActionResult.Success -> message
		is AppActionResult.Requested -> message
		is AppActionResult.NeedsPrivilege -> reason
		is AppActionResult.Unsupported -> message
		is AppActionResult.Failure -> message
	}
}
