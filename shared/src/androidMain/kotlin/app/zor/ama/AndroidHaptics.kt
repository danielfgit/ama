package app.zor.ama

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Android: one short vibration of 30 ms with every change of the board (GUIA.md section 10, improvement 20). It needs
 * the VIBRATE permission of the manifest, which is a normal permission: the player is not asked. It never throws.
 */
class AndroidHaptics(context: Context) : Haptics {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    override val available: Boolean get() = vibrator?.hasVibrator() == true

    override fun vibrate() {
        try {
            vibrator?.vibrate(VibrationEffect.createOneShot(VIBRATION_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) {
            // Silent: a phone that cannot vibrate just does not.
        }
    }

    private companion object {
        const val VIBRATION_MILLIS = 30L
    }
}
