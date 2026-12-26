package check

import android.graphics.*
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.render.Renderer
import java.io.File

/** The little pictures beside the designs in "Edit Widget": ios/thumbs/<id>.jpg. Run again when designs change. */
object Thumbs { @JvmStatic fun main(a: Array<String>) {
    val out = File(a[0]).apply { mkdirs() }; zcompat.assetRoot = File("../../zassets"); zcompat.Storage.root = "/tmp/zthumbs"
    val ctx = zcompat.Host.context; Prefs.init(ctx); Prefs.appLanguage = "ar"; Prefs.purchasedPro = true
    val keep = Catalog.all.map { it.id + ".jpg" }.toSet(); out.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    for (st in Catalog.all) {
        val n = 132; val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, n.toFloat(), n.toFloat(), 0xFF56658C.toInt(), 0xFF2B3350.toInt(), Shader.TileMode.CLAMP) })
        val k = minOf(120f / st.shape.dw, 120f / st.shape.dh); val r = Renderer.render(ctx, st.defaultConfig(), st.shape.dw, st.shape.dh, true, 2f, bake = true).bitmap
        val w = st.shape.dw * k; val h = st.shape.dh * k; c.drawBitmap(r, null, RectF((n - w) / 2, (n - h) / 2, (n + w) / 2, (n + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        File(out, st.id + ".jpg").writeBytes(b.encode(Bitmap.CompressFormat.JPEG, 78)!!)
    }
    println("${Catalog.all.size} thumbs"); kotlin.system.exitProcess(0)
} }
