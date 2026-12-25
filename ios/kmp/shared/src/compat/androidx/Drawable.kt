package androidx.core.graphics.drawable
fun android.graphics.Bitmap.toBitmap(w: Int, h: Int) = android.graphics.Bitmap.createScaledBitmap(this, w, h, true)
