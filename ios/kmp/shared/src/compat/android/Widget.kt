package android.widget
class Toast private constructor(private val s: String) {
    fun show() { zcompat.Host.toast.value = zcompat.monotonic() to s }
    companion object { const val LENGTH_SHORT = 0; const val LENGTH_LONG = 1; @Suppress("UNUSED_PARAMETER") fun makeText(c: android.content.Context, s: CharSequence, d: Int) = Toast(s.toString()) }
}
