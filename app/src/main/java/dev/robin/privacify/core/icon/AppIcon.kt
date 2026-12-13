package dev.robin.privacify.core.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.DrawableRes
import dev.robin.privacify.R
import dev.robin.privacify.core.provider.ProFeature
import dev.robin.privacify.core.settings.UserPreferencesManager

/**
 * The launcher entries declared in the manifest. Every icon is an
 * `<activity-alias>` pointing at [dev.robin.privacify.MainActivity]; exactly one
 * is enabled at a time, which is how the launcher icon is swapped without a
 * second APK or a shortcut-shortcut icon pack.
 */
enum class AppIcon(
    val id: String,
    val label: String,
    @DrawableRes val preview: Int,
    val aliasSuffix: String,
    val proOnly: Boolean,
) {
    INCOGNITO("incognito", "Incognito", R.drawable.ic_appicon_incognito, ".AppIconIncognito", false),
    PADLOCK("padlock", "Padlock", R.drawable.ic_appicon_padlock, ".AppIconPadlock", true),
    BLINDSPOT("blindspot", "Blind spot", R.drawable.ic_appicon_blindspot, ".AppIconBlindspot", true),
    SHIELD("shield", "Shield", R.drawable.ic_appicon_shield, ".AppIconShield", true);

    val enabledByDefault: Boolean get() = this == INCOGNITO

    companion object {
        val defaultIcon: AppIcon = INCOGNITO

        fun fromId(id: String?): AppIcon = entries.firstOrNull { it.id == id } ?: defaultIcon
    }
}

object AppIconManager {
    private const val TAG = "AppIconManager"

    fun alias(context: Context, icon: AppIcon): ComponentName =
        ComponentName(context.packageName, context.packageName + icon.aliasSuffix)

    private fun state(context: Context, icon: AppIcon): Int = runCatching {
        context.packageManager.getComponentEnabledSetting(alias(context, icon))
    }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

    /** The icon the launcher is currently showing, or null when the aliases drifted. */
    fun enabledIcon(context: Context): AppIcon? {
        val explicitlyEnabled = AppIcon.entries.firstOrNull {
            state(context, it) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        if (explicitlyEnabled != null) return explicitlyEnabled
        return AppIcon.entries.firstOrNull {
            it.enabledByDefault && state(context, it) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
    }

    /**
     * Enables [icon] before retiring the rest, so the app never ends up with no
     * launcher entry at all. [PackageManager.DONT_KILL_APP] keeps the running
     * process alive while the icon changes.
     */
    fun apply(context: Context, icon: AppIcon): Boolean {
        val pm = context.packageManager
        return try {
            pm.setComponentEnabledSetting(
                alias(context, icon),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            AppIcon.entries.filter { it != icon }.forEach { other ->
                pm.setComponentEnabledSetting(
                    alias(context, other),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not switch the launcher icon to ${icon.id}", e)
            false
        }
    }

    /**
     * Re-applies the stored icon at startup (an app update or a launcher reset can
     * leave the alias states behind) and keeps free builds on the default icon.
     */
    fun ensureApplied(context: Context) {
        val prefs = UserPreferencesManager.getInstance(context)
        val stored = AppIcon.fromId(prefs.appIcon.value)
        val desired = if (ProFeature.isAutoGuardAvailable()) stored else AppIcon.defaultIcon
        if (enabledIcon(context) == desired) return
        if (!apply(context, desired)) return
        if (stored != desired) prefs.setAppIcon(desired.id)
    }
}
