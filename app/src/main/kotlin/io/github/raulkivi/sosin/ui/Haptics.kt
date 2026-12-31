package io.github.raulkivi.sosin.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf

/** Touch feedback for the main actions, so that a tap is felt without looking at the screen. */
fun interface Haptics {
    /** A short tick that confirms an action. */
    fun tick()
}

/** The feedback the screens use. Without a provider there is none (previews, tests of single screens). */
val LocalHaptics = staticCompositionLocalOf { Haptics { } }

/** Feedback through the phone itself. The system leaves it out when the user has turned touch feedback off. */
class ViewHaptics(private val view: View) : Haptics {
    override fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }
}
