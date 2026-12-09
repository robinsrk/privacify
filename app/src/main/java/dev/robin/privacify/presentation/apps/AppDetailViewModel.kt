package dev.robin.privacify.presentation.apps

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.robin.privacify.core.provider.AppControlProvider
import dev.robin.privacify.data.apps.SystemPermissionScanner
import dev.robin.privacify.domain.apps.AppControlCapabilities
import dev.robin.privacify.domain.apps.AppControlRepository
import dev.robin.privacify.domain.apps.AppRiskLevel
import dev.robin.privacify.domain.apps.ExportedApk
import dev.robin.privacify.domain.apps.PermissionScanner
import dev.robin.privacify.domain.apps.ShellBackend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppDetailViewModel(
    private val packageName: String,
    private val appContext: Context,
    private val packageManager: PackageManager,
    private val repository: AppControlRepository,
    private val scanner: PermissionScanner,
) : ViewModel() {

    private val mutableState = MutableStateFlow<AppDetailInfo?>(null)
    val state: StateFlow<AppDetailInfo?> = mutableState

    val capabilities: StateFlow<AppControlCapabilities> = repository.capabilities

    private val _actionResult = MutableStateFlow<String?>(null)
    val actionResult: StateFlow<String?> = _actionResult

    private val _sensorBlocked = MutableStateFlow<Boolean?>(null)
    val sensorBlocked: StateFlow<Boolean?> = _sensorBlocked

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending

    private val _pendingReason = MutableStateFlow<String?>(null)
    val pendingReason: StateFlow<String?> = _pendingReason

    private val _shareRequest = MutableStateFlow<ExportedApk?>(null)
    val shareRequest: StateFlow<ExportedApk?> = _shareRequest

    private val _closeSheet = MutableStateFlow(false)
    val closeSheet: StateFlow<Boolean> = _closeSheet

    init {
        loadAppDetails()
        // A privilege grant arrives after the tap (Shizuku result, root probe), so the
        // pending action is retried the moment a backend becomes effective.
        viewModelScope.launch {
            repository.capabilities.collect { capabilities ->
                val actionId = _pending.value ?: return@collect
                if (capabilities.effectiveBackend == ShellBackend.NONE) return@collect
                clearPending()
                perform(actionId)
            }
        }
    }

    fun clearActionResult() {
        _actionResult.value = null
    }

    fun onOpen() {
        viewModelScope.launch {
            repository.refreshCapabilities(probeRoot = false)
            _sensorBlocked.value = repository.sensorAccess(packageName)
        }
    }

    fun perform(actionId: String) {
        viewModelScope.launch {
            when (actionId) {
                "uninstall" -> apply(actionId, uiForActionResult(repository.uninstall(packageName)))
                "freeze" -> {
                    val freeze = state.value?.enabled ?: true
                    apply(actionId, uiForActionResult(repository.freeze(packageName, freeze)))
                }
                "clear_cache" -> apply(actionId, uiForActionResult(repository.clearCache(packageName)))
                "clear_data" -> apply(actionId, uiForActionResult(repository.clearData(packageName)))
                "force_stop" -> apply(actionId, uiForActionResult(repository.forceStop(packageName)))
                "share" -> share()
                "open_info" -> openAppInfo()
                "sensor" -> {
                    val blocked = _sensorBlocked.value != true
                    apply(actionId, uiForActionResult(repository.setSensorAccess(packageName, blocked)))
                }
                "revoke" -> apply(actionId, uiForActionResult(repository.revokePermissions(packageName)))
            }
        }
    }

    fun onPendingPrivilege() {
        viewModelScope.launch {
            repository.refreshCapabilities(probeRoot = true)
            val actionId = _pending.value ?: return@launch
            if (repository.capabilities.value.effectiveBackend != ShellBackend.NONE) {
                clearPending()
                perform(actionId)
            }
        }
    }

    fun dismissPending() {
        clearPending()
    }

    fun clearShareRequest() {
        _shareRequest.value = null
    }

    fun ackClose() {
        _closeSheet.value = false
    }

    private fun clearPending() {
        _pending.value = null
        _pendingReason.value = null
    }

    private suspend fun apply(actionId: String, ui: AppActionResultUi) {
        ui.toast?.let { _actionResult.value = it }
        if (ui.pendingReason != null) {
            _pending.value = actionId
            _pendingReason.value = ui.pendingReason
        }
        if (ui.closeSheet) _closeSheet.value = true
        if (ui.refresh) reload()
    }

    private suspend fun reload() {
        loadAppDetails()
        scanner.refresh()
        _sensorBlocked.value = repository.sensorAccess(packageName)
    }

    private suspend fun share() {
        repository.exportApk(packageName)
            .onSuccess { _shareRequest.value = it }
            .onFailure { _actionResult.value = it.message ?: "Could not export the APK" }
    }

    private fun openAppInfo() {
        try {
            appContext.startActivity(repository.appInfoIntent(packageName))
        } catch (_: Exception) {
            _actionResult.value = "Could not open app info"
        }
    }

    private fun loadAppDetails() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pkgInfo = packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                val appInfo = pkgInfo.applicationInfo ?: return@launch
                val appName = appInfo.loadLabel(packageManager).toString()

                val requested = pkgInfo.requestedPermissions?.toList().orEmpty()
                val flags = pkgInfo.requestedPermissionsFlags?.toList().orEmpty()

                val sensitivePermissions = mapOf(
                    android.Manifest.permission.RECORD_AUDIO to "Record audio through the microphone",
                    android.Manifest.permission.CAMERA to "Take photos and record video",
                    android.Manifest.permission.ACCESS_FINE_LOCATION to "Access precise GPS location",
                    android.Manifest.permission.ACCESS_COARSE_LOCATION to "Access approximate location",
                    android.Manifest.permission.READ_CONTACTS to "Read your contacts list",
                    android.Manifest.permission.WRITE_CONTACTS to "Modify your contacts list",
                    android.Manifest.permission.READ_EXTERNAL_STORAGE to "Read files from storage",
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE to "Write files to storage",
                    android.Manifest.permission.READ_SMS to "Read your SMS messages",
                    android.Manifest.permission.SEND_SMS to "Send SMS messages",
                    android.Manifest.permission.READ_CALL_LOG to "Read your call history",
                    android.Manifest.permission.READ_PHONE_STATE to "Read phone state and identity",
                    android.Manifest.permission.INTERNET to "Full network access"
                )

                val permDetails = mutableListOf<PermissionDetail>()

                requested.forEachIndexed { index, perm ->
                    val desc = sensitivePermissions[perm]
                    if (desc != null) {
                        val granted = if (index < flags.size) {
                            (flags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                        } else false

                        val shortName = perm.substringAfterLast(".")
                            .replace("_", " ")
                            .lowercase()
                            .replaceFirstChar { it.uppercase() }

                        permDetails.add(
                            PermissionDetail(
                                permission = perm,
                                name = shortName,
                                description = desc,
                                isGranted = granted
                            )
                        )
                    }
                }

                val grantedCount = permDetails.count { it.isGranted }
                val risk = calculateRiskFromDetails(permDetails, requested)

                mutableState.value = AppDetailInfo(
                    packageName = packageName,
                    appName = appName,
                    riskLevel = risk,
                    permissions = permDetails,
                    grantedCount = grantedCount,
                    totalCount = permDetails.size,
                    enabled = appInfo.enabled
                )
            } catch (e: Exception) {
                mutableState.value = null
            }
        }
    }

    private fun calculateRiskFromDetails(perms: List<PermissionDetail>, requested: List<String>): AppRiskLevel {
        val hasInternet = requested.any { it == android.Manifest.permission.INTERNET }
        val grantedNames = perms.filter { it.isGranted }.map { it.name.lowercase() }

        val hasMic = grantedNames.any { it.contains("record") || it.contains("audio") }
        val hasCamera = grantedNames.any { it.contains("camera") }
        val hasLocation = grantedNames.any { it.contains("location") }
        val hasContacts = grantedNames.any { it.contains("contacts") }
        val hasSms = grantedNames.any { it.contains("sms") }

        val sensitiveGranted = listOf(hasMic, hasCamera, hasLocation, hasContacts, hasSms).count { it }

        if (sensitiveGranted == 0) return AppRiskLevel.Low
        if (sensitiveGranted >= 3 && hasInternet) return AppRiskLevel.High
        if ((hasMic || hasCamera) && hasInternet) return AppRiskLevel.High
        return AppRiskLevel.Medium
    }

    companion object {
        fun factory(packageName: String, context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppDetailViewModel(
                        packageName = packageName,
                        appContext = appContext,
                        packageManager = appContext.packageManager,
                        repository = AppControlProvider.get(appContext),
                        scanner = SystemPermissionScanner.getInstance(appContext),
                    ) as T
                }
            }
        }
    }
}
