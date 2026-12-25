@file:Suppress("unused")
package androidx.compose.ui.graphics

import org.jetbrains.skia.ColorAlphaType

fun android.graphics.Bitmap?.asImageBitmap(): ImageBitmap { val sk = this!!.sk; sk.setImmutable(); return sk.asComposeImageBitmap() }
fun ImageBitmap.asAndroidBitmap(): android.graphics.Bitmap = android.graphics.Bitmap(asSkiaBitmap())
/** Android's drawing calls on a Compose canvas */
val Canvas.androidCanvas: android.graphics.Canvas get() = android.graphics.Canvas(nativeCanvas, null, 0, 0)
fun Color.toAndroid() = toArgb()
