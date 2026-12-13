package dev.robin.privacify.ui.expressive

import android.os.Build
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException

/**
 * Predictive-back wrapper.
 *
 * On Android 14+ (API 34) this uses [PredictiveBackHandler]: [onBackProgress] receives every
 * [BackEventCompat] emitted by the in-flight back gesture (progress in `0f..1f`, touch
 * coordinates, swipe edge), [onBackCancelled] fires if the gesture is released before
 * committing, and [onBack] fires once when back is committed. On older APIs (minSdk 26) it
 * degrades to a plain [BackHandler] that only invokes [onBack]; no progress is reported.
 *
 * Exactly one back action is dispatched per gesture. Callers should not register an
 * additional handler for the same event. When [enabled] is `false` this is a no-op, leaving
 * existing back navigation untouched.
 *
 * Note: on Android 14+, in-flight progress events are only delivered when the host activity
 * sets `android:enableOnBackInvokedCallback="true"`; without it back still commits normally
 * through [onBack].
 *
 * @param enabled whether back interception is active.
 * @param onBackProgress invoked for each in-flight [BackEventCompat]; no-op below API 34.
 * @param onBackCancelled invoked when an in-flight gesture is cancelled; no-op below API 34.
 * @param onBack invoked once when back is committed.
 */
@Composable
fun ExpressivePredictiveBack(
    enabled: Boolean = true,
    onBackProgress: (BackEventCompat) -> Unit = {},
    onBackCancelled: () -> Unit = {},
    onBack: () -> Unit,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        PredictiveBackHandler(enabled = enabled) { progress ->
            try {
                progress.collect { event -> onBackProgress(event) }
            } catch (cancelled: CancellationException) {
                // Gesture released before committing; reset any in-flight effect and rethrow.
                onBackCancelled()
                throw cancelled
            }
            onBack()
        }
    } else {
        BackHandler(enabled = enabled) { onBack() }
    }
}
