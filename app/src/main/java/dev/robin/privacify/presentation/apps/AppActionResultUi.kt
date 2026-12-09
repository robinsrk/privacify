package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppActionResult

data class AppActionResultUi(
    val toast: String? = null,
    val pendingReason: String? = null,
    val refresh: Boolean = false,
    val closeSheet: Boolean = false,
)

fun uiForActionResult(result: AppActionResult): AppActionResultUi = when (result) {
    is AppActionResult.Success -> AppActionResultUi(toast = result.message, refresh = true)
    is AppActionResult.Requested -> AppActionResultUi(toast = result.message, closeSheet = true)
    is AppActionResult.NeedsPrivilege -> AppActionResultUi(pendingReason = result.reason)
    is AppActionResult.Unsupported -> AppActionResultUi(toast = result.message)
    is AppActionResult.Failure -> AppActionResultUi(toast = result.message)
}
