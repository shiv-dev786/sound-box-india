package dev.soundbox.local.detection

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Tracks whether [dev.soundbox.local.MainActivity] is currently resumed in the foreground.
 *
 * When a real UPI payment arrives:
 * - If foreground is true: MainActivity immediately presents the in-app full-screen pop-up overlay.
 * - If foreground is false (background / lock screen): [PaymentPopupNotifier] posts a silent
 *   high-priority full-screen intent notification that opens [dev.soundbox.local.PaymentPopupActivity].
 */
object AppLifecycleTracker {
    private val foreground = AtomicBoolean(false)

    val isMainForeground: Boolean
        get() = foreground.get()

    fun setMainForeground(active: Boolean) {
        foreground.set(active)
    }
}
