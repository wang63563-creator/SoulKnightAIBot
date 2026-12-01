package tw.soulknight.aibot

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class GameAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no automatic game inputs in this starter.
        // Future actions should be user-enabled, visible, rate-limited and easy to stop.
    }

    override fun onInterrupt() = Unit
}
