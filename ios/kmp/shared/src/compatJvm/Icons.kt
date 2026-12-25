package check

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.io.File

/** The app icons for Xcode, drawn from the same mark as the Android ones. Run: draw -Pmain=check.IconsKt -Pa=<assets folder> */
fun main(a: Array<String>) {
    val out = File(a[0])
    fun set(name: String, bg: Long, z: Long, dot: Long) {
        val b = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(bg.toInt())
        val k = 1024f / 88f; c.translate(-10 * k, -10 * k); c.scale(k, k); c.translate(18.16f, 20.96f); c.scale(0.28f, 0.28f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = z.toInt(); style = Paint.Style.STROKE; strokeWidth = 34f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        c.drawPath(Path().apply { moveTo(64f, 92f); lineTo(192f, 92f); lineTo(64f, 200f); lineTo(192f, 200f) }, p)
        c.drawPath(Path().apply { moveTo(128f, 10f); lineTo(154f, 36f); lineTo(128f, 62f); lineTo(102f, 36f); close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dot.toInt() })
        val d = File(out, "$name.appiconset").apply { mkdirs() }
        // no alpha channel: the App Store refuses icons that have one
        val px = IntArray(1024 * 1024); b.getPixels(px, 0, 1024, 0, 0, 1024, 1024)
        val im = java.awt.image.BufferedImage(1024, 1024, java.awt.image.BufferedImage.TYPE_INT_RGB); im.setRGB(0, 0, 1024, 1024, px, 0, 1024)
        javax.imageio.ImageIO.write(im, "png", File(d, "icon.png"))
        File(d, "Contents.json").writeText("""{"images":[{"filename":"icon.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}""")
    }
    set("AppIcon", 0xFF0E0E14, 0xFFFFFFFF, 0xFFE7B75F); set("IconViolet", 0xFF3B2E8F, 0xFFFFFFFF, 0xFFE7B75F); set("IconGold", 0xFFB8862B, 0xFFFFFFFF, 0xFFFFFFFF)
    set("IconLight", 0xFFF4F1EA, 0xFF141418, 0xFFB8862B); set("IconMint", 0xFF0E6F5C, 0xFFFFFFFF, 0xFFE7B75F); set("IconRose", 0xFF8E2A50, 0xFFFFFFFF, 0xFFFFFFFF)
    File(out, "Contents.json").writeText("""{"info":{"author":"xcode","version":1}}""")
    File(out, "LaunchBg.colorset").apply { mkdirs() }.let { File(it, "Contents.json").writeText("""{"colors":[{"idiom":"universal","color":{"color-space":"srgb","components":{"red":"0.055","green":"0.055","blue":"0.078","alpha":"1.000"}}}],"info":{"author":"xcode","version":1}}""") }
    kotlin.system.exitProcess(0)
}
