package dev.robin.privacify.core.icon

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import dev.robin.privacify.MainActivity
import dev.robin.privacify.core.settings.UserPreferencesManager

/**
 * Applies a launcher icon change from its own task.
 *
 * Switching icons disables the `<activity-alias>` the main task was started from,
 * and Android tears that task down with it. A tiny transparent activity in a
 * separate task (empty affinity) survives the teardown, and can start the app
 * again straight away — landing the user back on Settings with the new icon.
 */
class IconSwapActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val icon = AppIcon.fromId(intent?.getStringExtra(EXTRA_ICON))
        val applied = AppIconManager.apply(this, icon)
        if (applied) UserPreferencesManager.getInstance(this).setAppIcon(icon.id)

        Toast.makeText(
            applicationContext,
            if (applied) "${icon.label} icon applied" else "Could not change the icon",
            Toast.LENGTH_SHORT,
        ).show()

        if (applied) {
            try {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    }
                )
            } catch (_: Exception) {
            }
        }
        finish()
    }

    companion object {
        const val EXTRA_ICON = "icon"
    }
}
