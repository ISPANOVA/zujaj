package check

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.render.Renderer
import java.io.File
import kotlin.system.measureTimeMillis

/** Draws every design into contact sheets, for looking at on a computer. args: out folder, language */
fun main(a: Array<String>) {
    val out = File(a[0]).apply { mkdirs() }; val lang = a.getOrElse(1) { "ar" }
    zcompat.assetRoot = File("../../zassets"); zcompat.Storage.root = "/tmp/zstore"
    val ctx = zcompat.Host.context
    Prefs.init(ctx); Prefs.appLanguage = lang; Prefs.saveLocation(30.0444, 31.2357, if (lang == "ar") "القاهرة" else "Cairo", false); Prefs.purchasedPro = true
    val one = a.getOrNull(2)
    val list = Catalog.all.filter { one == null || it.id.startsWith(one) }
    var bad = 0; var ms = 0L; var worst = 0L to ""
    list.chunked(40).forEachIndexed { n, part ->
        val cw = 330; val ch = 250; val cols = 8
        val sheet = Bitmap.createBitmap(cols * cw, ((part.size + cols - 1) / cols) * ch, Bitmap.Config.ARGB_8888); val c = Canvas(sheet); c.drawColor(0xFF3B4A6B.toInt())
        val lab = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = -1; textSize = 15f }
        part.forEachIndexed { i, st ->
            Renderer.lastError = null
            val s = st.shape; val k = minOf((cw - 24) / s.dw, (ch - 34) / s.dh)
            val t = measureTimeMillis { runCatching { Renderer.render(ctx, st.defaultConfig(), s.dw, s.dh, true, 2f, bake = true) }.onFailure { println("${st.id}: $it"); bad++ }.onSuccess { r ->
                val x = (i % cols) * cw + (cw - s.dw * k) / 2; val y = (i / cols) * ch + 22f
                c.drawBitmap(r.bitmap, null, android.graphics.RectF(x, y, x + s.dw * k, y + s.dh * k), Paint(Paint.FILTER_BITMAP_FLAG))
            } }
            ms += t; if (t > worst.first) worst = t to st.id
            Renderer.lastError?.let { println("! $it"); bad++ }
            c.drawText(st.id, (i % cols) * cw + 12f, (i / cols) * ch + 16f, lab)
        }
        File(out, "sheet_${lang}_$n.jpg").writeBytes(sheet.encode(Bitmap.CompressFormat.JPEG, 88)!!)
    }
    if (one != null) { val st = list.first(); repeat(3) { n -> val t = measureTimeMillis { repeat(20) { Renderer.render(ctx, st.defaultConfig(), st.shape.dw, st.shape.dh, false, 3f, bake = true).bitmap.recycle() } }; println("${st.id} round $n: ${t / 20} ms") } }
    println("${list.size} designs, $bad problems, avg ${ms / list.size} ms, slowest $worst")
    kotlin.system.exitProcess(0)
}
