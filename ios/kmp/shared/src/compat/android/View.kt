@file:Suppress("unused", "UNUSED_PARAMETER")
package android.view
object HapticFeedbackConstants { const val LONG_PRESS = 0; const val VIRTUAL_KEY = 1; const val CLOCK_TICK = 4; const val CONFIRM = 16; const val REJECT = 17 }
object Gravity { const val START = 0x800003; const val END = 0x800005; const val CENTER = 17; const val LEFT = 3; const val RIGHT = 5; const val CENTER_VERTICAL = 16; const val CENTER_HORIZONTAL = 1; const val TOP = 48; const val BOTTOM = 80 }
object Window { val decorView = View }
object View { fun performHapticFeedback(k: Int): Boolean { zcompat.Host.haptic(k); return true } }
