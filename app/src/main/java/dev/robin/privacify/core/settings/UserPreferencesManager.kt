package dev.robin.privacify.core.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class UserPreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("privacify_prefs", Context.MODE_PRIVATE)

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications_enabled", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled

    private val _automationEnabled = MutableStateFlow(prefs.getBoolean("automation_enabled", false))
    val automationEnabled: StateFlow<Boolean> = _automationEnabled

    private val _autostartEnabled = MutableStateFlow(prefs.getBoolean("autostart_enabled", false))
    val autostartEnabled: StateFlow<Boolean> = _autostartEnabled

    private val _scanFrequency = MutableStateFlow(prefs.getString("scan_frequency", "Daily") ?: "Daily")
    val scanFrequency: StateFlow<String> = _scanFrequency

    private val _shellType = MutableStateFlow(prefs.getString("shell_type", "auto") ?: "auto")
    val shellType: StateFlow<String> = _shellType

    private val _autoGuardToastEnabled = MutableStateFlow(prefs.getBoolean("auto_guard_toast_enabled", true))
    val autoGuardToastEnabled: StateFlow<Boolean> = _autoGuardToastEnabled

    private val _bloomEnabled = MutableStateFlow(prefs.getBoolean("ui_bloom", true))
    val bloomEnabled: StateFlow<Boolean> = _bloomEnabled

    private val _navLabelsEnabled = MutableStateFlow(prefs.getBoolean("ui_nav_labels", true))
    val navLabelsEnabled: StateFlow<Boolean> = _navLabelsEnabled

    private val _expressiveShapesEnabled = MutableStateFlow(prefs.getBoolean("ui_expressive_shapes", true))
    val expressiveShapesEnabled: StateFlow<Boolean> = _expressiveShapesEnabled

    private val _reduceMotion = MutableStateFlow(prefs.getBoolean("ui_reduce_motion", false))
    val reduceMotion: StateFlow<Boolean> = _reduceMotion

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean("ui_haptics", true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled

    private val _navSoundsEnabled = MutableStateFlow(prefs.getBoolean("ui_nav_sounds", false))
    val navSoundsEnabled: StateFlow<Boolean> = _navSoundsEnabled

    private val _navBarStyle = MutableStateFlow(prefs.getString("ui_nav_bar_style", "standard") ?: "standard")
    val navBarStyle: StateFlow<String> = _navBarStyle

    private val _installNotifications = MutableStateFlow(prefs.getBoolean("install_notifications", true))
    val installNotifications: StateFlow<Boolean> = _installNotifications

    private val _installAutoBackground = MutableStateFlow(prefs.getBoolean("install_auto_background", false))
    val installAutoBackground: StateFlow<Boolean> = _installAutoBackground

    private val _installShowChanges = MutableStateFlow(prefs.getBoolean("install_show_changes", true))
    val installShowChanges: StateFlow<Boolean> = _installShowChanges

    private val _appIcon = MutableStateFlow(prefs.getString("app_icon", "incognito") ?: "incognito")
    val appIcon: StateFlow<String> = _appIcon

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
    }

    fun setAutomationEnabled(enabled: Boolean) {
        _automationEnabled.value = enabled
        prefs.edit().putBoolean("automation_enabled", enabled).apply()
    }

    fun setAutostartEnabled(enabled: Boolean) {
        _autostartEnabled.value = enabled
        prefs.edit().putBoolean("autostart_enabled", enabled).apply()
    }

    fun setScanFrequency(frequency: String) {
        _scanFrequency.value = frequency
        prefs.edit().putString("scan_frequency", frequency).apply()
    }

    fun setShellType(type: String) {
        _shellType.value = type
        prefs.edit().putString("shell_type", type).apply()
    }

    fun setAutoGuardToastEnabled(enabled: Boolean) {
        _autoGuardToastEnabled.value = enabled
        prefs.edit().putBoolean("auto_guard_toast_enabled", enabled).apply()
    }

    fun setBloomEnabled(enabled: Boolean) {
        _bloomEnabled.value = enabled
        prefs.edit().putBoolean("ui_bloom", enabled).apply()
    }

    fun setNavLabelsEnabled(enabled: Boolean) {
        _navLabelsEnabled.value = enabled
        prefs.edit().putBoolean("ui_nav_labels", enabled).apply()
    }

    fun setExpressiveShapesEnabled(enabled: Boolean) {
        _expressiveShapesEnabled.value = enabled
        prefs.edit().putBoolean("ui_expressive_shapes", enabled).apply()
    }

    fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
        prefs.edit().putBoolean("ui_reduce_motion", enabled).apply()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        prefs.edit().putBoolean("ui_haptics", enabled).apply()
    }

    fun setNavSoundsEnabled(enabled: Boolean) {
        _navSoundsEnabled.value = enabled
        prefs.edit().putBoolean("ui_nav_sounds", enabled).apply()
    }

    fun setNavBarStyle(style: String) {
        _navBarStyle.value = style
        prefs.edit().putString("ui_nav_bar_style", style).apply()
    }

    fun setInstallNotifications(enabled: Boolean) {
        _installNotifications.value = enabled
        prefs.edit().putBoolean("install_notifications", enabled).apply()
    }

    fun setInstallAutoBackground(enabled: Boolean) {
        _installAutoBackground.value = enabled
        prefs.edit().putBoolean("install_auto_background", enabled).apply()
    }

    fun setInstallShowChanges(enabled: Boolean) {
        _installShowChanges.value = enabled
        prefs.edit().putBoolean("install_show_changes", enabled).apply()
    }

    fun setAppIcon(id: String) {
        _appIcon.value = id
        prefs.edit().putString("app_icon", id).apply()
    }

    fun isDiscountPopupSeen(promoId: String): Boolean =
        prefs.getString("pro_discount_popup_seen", null) == promoId

    fun markDiscountPopupSeen(promoId: String) {
        prefs.edit().putString("pro_discount_popup_seen", promoId).apply()
    }

    companion object {
        private var instance: UserPreferencesManager? = null
        fun getInstance(context: Context): UserPreferencesManager {
            return instance ?: synchronized(this) {
                instance ?: UserPreferencesManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
