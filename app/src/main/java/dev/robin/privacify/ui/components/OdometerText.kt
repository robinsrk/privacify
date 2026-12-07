package dev.robin.privacify.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import dev.robin.privacify.ui.expressive.LocalReduceMotion

@Composable
fun OdometerText(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge
) {
    val digits = value.toString().toList()
    val reduceMotion = LocalReduceMotion.current
    Row(modifier = modifier) {
        digits.forEach { digit ->
            AnimatedContent(
                targetState = digit,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(0)).togetherWith(fadeOut(animationSpec = tween(0)))
                    } else {
                        (slideInVertically(animationSpec = tween(300)) { height -> height } + fadeIn(tween(300)))
                            .togetherWith(slideOutVertically(animationSpec = tween(300)) { height -> -height } + fadeOut(tween(300)))
                    }
                },
                label = "odometer_$digit"
            ) { target ->
                Text(
                    text = target.toString(),
                    style = style
                )
            }
        }
    }
}

@Composable
fun OdometerText(
    value: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayLarge
) {
    val reduceMotion = LocalReduceMotion.current
    Row(modifier = modifier) {
        value.toList().forEach { char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(animationSpec = tween(0)).togetherWith(fadeOut(animationSpec = tween(0)))
                    } else {
                        (slideInVertically(animationSpec = tween(300)) { it } + fadeIn(tween(300)))
                            .togetherWith(slideOutVertically(animationSpec = tween(300)) { -it } + fadeOut(tween(300)))
                    }
                },
                label = "odometer_$char"
            ) { target ->
                Text(
                    text = target.toString(),
                    style = style
                )
            }
        }
    }
}
