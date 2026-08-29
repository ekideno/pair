package com.ekideno.pair.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.ekideno.pair.data.prefs.UserPrefs

/**
 * Returns a non-composable callback that plays the given view haptic feedback if
 * the user enabled vibrations. Credentials are read at invocation time, so
 * toggling the setting takes effect immediately.
 */
@Composable
fun rememberHaptic(feedback: Int): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        {
            if (UserPrefs.hapticsEnabled(view.context)) {
                val effective = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    feedback
                } else {
                    when (feedback) {
                        HapticFeedbackConstants.CONFIRM -> HapticFeedbackConstants.LONG_PRESS
                        else -> HapticFeedbackConstants.KEYBOARD_TAP
                    }
                }
                view.performHapticFeedback(effective)
            }
        }
    }
}

/** Material confirmation haptic, used for general taps and save actions. */
@Composable
fun rememberHapticConfirm(): () -> Unit = rememberHaptic(HapticFeedbackConstants.CONFIRM)

/** Background haptic at the moment a lesson starts (Confirm, a pleasant double pulse). */
fun vibrateLessonStart(context: Context) {
    vibrate(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        } else {
            VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }
}

/** Background haptic at the moment a lesson ends (Thud, a heavy deep pulse). */
fun vibrateLessonEnd(context: Context) {
    vibrate(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        } else {
            VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }
}

private fun vibrate(context: Context, effect: () -> VibrationEffect) {
    if (!UserPrefs.hapticsEnabled(context)) return
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    if (!vibrator.hasVibrator()) return
    vibrator.vibrate(effect())
}