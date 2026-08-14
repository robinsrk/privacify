package dev.robin.privacify.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext

data class AppIconInfo(
	val name: String?,
	val painter: Painter?
)

@Composable
fun rememberAppIcon(pkg: String?): AppIconInfo {
	val context = LocalContext.current
	val resolved = remember(pkg) {
		if (pkg.isNullOrBlank()) null
		else try {
			val pm = context.packageManager
			val ai = pm.getApplicationInfo(pkg, 0)
			Pair(pm.getApplicationLabel(ai).toString(), pm.getApplicationIcon(ai))
		} catch (_: Exception) {
			Pair(pkg, null)
		}
	}
	val painter = remember(resolved) {
		val drawable = resolved?.second
			?: try {
				context.packageManager.getApplicationIcon("android")
			} catch (_: Exception) {
				null
			}
		if (drawable == null) {
			null
		} else {
			val w = drawable.intrinsicWidth.coerceAtLeast(1)
			val h = drawable.intrinsicHeight.coerceAtLeast(1)
			val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
			val c = Canvas(bmp)
			drawable.setBounds(0, 0, w, h)
			drawable.draw(c)
			BitmapPainter(bmp.asImageBitmap())
		}
	}
	return AppIconInfo(name = resolved?.first, painter = painter)
}