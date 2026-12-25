package androidx.compose.ui.text.font

fun Font(resId: Int, weight: FontWeight = FontWeight.Normal, style: FontStyle = FontStyle.Normal): Font {
    val n = com.smrh.zujaj.R.fonts.getValue(resId)
    return androidx.compose.ui.text.platform.Font(n + weight.weight, zcompat.asset("font/$n.ttf") ?: ByteArray(0), weight, style)
}
fun FontFamily(t: android.graphics.Typeface): FontFamily = FontFamily(androidx.compose.ui.text.platform.Typeface(t.sk))
