package de.wobilix.mytimetagging

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
actual fun rememberHapticEngine(): HapticEngine {
    val view = LocalView.current
    return remember(view) {
        object : HapticEngine {
            override fun success() {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            }
            override fun confirm() {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            }
            override fun warning() {
                view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            }
        }
    }
}
