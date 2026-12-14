package dev.robin.privacify.data.apps

import android.content.Intent

internal fun packageEventRequiresRefresh(action: String?): Boolean = when (action) {
	Intent.ACTION_PACKAGE_ADDED,
	Intent.ACTION_PACKAGE_REMOVED,
	Intent.ACTION_PACKAGE_REPLACED,
	Intent.ACTION_PACKAGE_CHANGED -> true
	else -> false
}
