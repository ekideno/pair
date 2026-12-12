package com.ekideno.pair.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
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

/** One stage of the logo-spin haptic choreography; see [rememberLogoHapticPulse]. */
internal enum class LogoHapticPulse { Press, Buildup, MidSpin, Settled }

/**
 * Graded haptic pulses that accompany the top-bar logo spin, one per visual
 * stage of the animation: [LogoHapticPulse.Press] is the minimal contact tick
 * as the scale bump starts, [LogoHapticPulse.Buildup]/[LogoHapticPulse.MidSpin]
 * are barely-there ticks while the logo gathers speed and turns, and
 * [LogoHapticPulse.Settled] is a slightly firmer soft click as the logo lands
 * back upright. On API 31+ supported devices the pulses are vibration
 * primitives scaled per stage; otherwise they fall back to view haptic
 * constants of matching strength. Nothing plays when the in-app haptics
 * toggle is off or when system haptic feedback is disabled; both settings
 * are re-read on every pulse, so changes take effect immediately.
 */
@Composable
internal fun rememberLogoHapticPulse(): (LogoHapticPulse) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { pulse: LogoHapticPulse ->
            val context = view.context
            val systemHapticsEnabled = Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) != 0
            if (UserPrefs.hapticsEnabled(context) && systemHapticsEnabled) {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                val played = vibrator != null &&
                    vibrator.hasVibrator() &&
                    playLogoPulseWithPrimitive(vibrator, pulse)
                if (!played) {
                    val fallback = when (pulse) {
                        LogoHapticPulse.Press -> HapticFeedbackConstants.KEYBOARD_TAP
                        LogoHapticPulse.Buildup, LogoHapticPulse.MidSpin ->
                            HapticFeedbackConstants.TEXT_HANDLE_MOVE
                        LogoHapticPulse.Settled -> HapticFeedbackConstants.CONTEXT_CLICK
                    }
                    view.performHapticFeedback(fallback)
                }
            }
        }
    }
}

/**
 * Plays [pulse] as a scaled vibration primitive (API 31+) and returns true,
 * or returns false when primitives are unavailable/unsupported so the caller
 * can fall back to view haptic feedback.
 */
private fun playLogoPulseWithPrimitive(vibrator: Vibrator, pulse: LogoHapticPulse): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val primitive = when (pulse) {
        LogoHapticPulse.Press, LogoHapticPulse.Buildup, LogoHapticPulse.MidSpin ->
            VibrationEffect.Composition.PRIMITIVE_TICK
        LogoHapticPulse.Settled -> VibrationEffect.Composition.PRIMITIVE_CLICK
    }
    val scale = when (pulse) {
        LogoHapticPulse.Press -> 0.35f
        LogoHapticPulse.Buildup -> 0.18f
        LogoHapticPulse.MidSpin -> 0.12f
        LogoHapticPulse.Settled -> 0.5f
    }
    if (!vibrator.areAllPrimitivesSupported(primitive)) return false
    val effect = VibrationEffect.startComposition()
        .addPrimitive(primitive, scale)
        .compose()
    vibrator.vibrate(effect)
    return true
}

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