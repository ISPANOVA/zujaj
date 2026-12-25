@file:Suppress("unused")
package zcompat

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** One of the app's vector pictures in a single colour (the spinning shapes of the live widgets). */
fun drawVector(c: Canvas, id: Int, box: RectF, color: Int) {
    val v = com.smrh.zujaj.R.vector(id); val k = box.width() / v.viewportWidth
    c.save(); c.translate(box.left, box.top); c.scale(k, box.height() / v.viewportHeight)
    fun walk(g: VectorGroup) { for (n in g) when (n) {
        is VectorGroup -> walk(n)
        is VectorPath -> { val p = android.graphics.Path(); p.sk = n.pathData.toPath().asSkiaPath()
            fun paint(alpha: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.alpha = (Color.alpha(color) * alpha).toInt() }
            if (n.fill != null) c.drawPath(p, paint(n.fillAlpha))
            if (n.stroke != null) c.drawPath(p, paint(n.strokeAlpha).apply { style = Paint.Style.STROKE; strokeWidth = n.strokeLineWidth; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }) }
    } }
    walk(v.root); c.restore()
}

/** Saves to Photos and waits for the answer; fails when the user said no. Call off the main thread. */
fun savePhoto(b: Bitmap) = runBlocking {
    val d = CompletableDeferred<Boolean>(); Host.savePhoto(b.encode(Bitmap.CompressFormat.PNG, 100)!!) { d.complete(it) }
    check(withTimeout(60_000) { d.await() }) { "not allowed" }
}

/** iOS doesn't tell an app the wallpaper: its colours come from the last wallpaper made or saved in Zujaj. */
fun wallColours(): List<Int>? {
    val f = java.io.File("/zujaj/files/wall_seen.jpg"); if (!f.exists()) return null
    val s = Bitmap.fromEncoded(f.readBytes())?.let { Bitmap.createScaledBitmap(it, 24, 48, true) } ?: return null
    val px = IntArray(24 * 48); s.getPixels(px, 0, 24, 0, 0, 24, 48); val h = FloatArray(3); val n = HashMap<Int, IntArray>()
    for (c in px) { Color.colorToHSV(c, h); val key = if (h[1] < 0.15f) 100 + (h[2] * 3).toInt() else (h[0] / 30).toInt(); val a = n.getOrPut(key) { IntArray(4) }; a[0]++; a[1] += Color.red(c); a[2] += Color.green(c); a[3] += Color.blue(c) }
    return n.values.sortedByDescending { it[0] }.take(3).map { Color.rgb(it[1] / it[0], it[2] / it[0], it[3] / it[0]) }
}

/** The app opened by a widget button: a link the app understands, since iOS starts apps by address. */
class KnownApp(val name: String, val scheme: String, private val color: Long) {
    /** a plain tile with the first letter (other companies' logos aren't ours to ship) */
    fun icon(px: Int): Bitmap {
        val b = Bitmap.make(px, px); val c = Canvas(b); val s = px.toFloat(); val base = color.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.shader = LinearGradient(0f, 0f, 0f, s, androidx.core.graphics.ColorUtils.blendARGB(base, Color.WHITE, 0.18f), base, Shader.TileMode.CLAMP)
        c.drawRoundRect(0f, 0f, s, s, s * 0.225f, s * 0.225f, p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE; textSize = s * 0.54f; textAlign = Paint.Align.CENTER; typeface = asset("font/manrope_bold.ttf")?.let { android.graphics.Typeface.fromBytes(it) } }
        c.drawText(name.take(1), s / 2, s / 2 - (t.ascent() + t.descent()) / 2, t); return b
    }
}
object KnownApps {
    val list = listOf(
        KnownApp("App Store", "itms-apps://", 0xFF1E88F5), KnownApp("Calendar", "calshow://", 0xFFE5484D), KnownApp("ChatGPT", "chatgpt://", 0xFF10A37F), KnownApp("Chrome", "googlechrome://", 0xFF3B7DED), KnownApp("Clock", "clock-alarm://", 0xFF2A2A33),
        KnownApp("Discord", "discord://", 0xFF5865F2), KnownApp("Facebook", "fb://", 0xFF1877F2), KnownApp("Files", "shareddocuments://", 0xFF2F9BF4), KnownApp("Gmail", "googlegmail://", 0xFFD93025), KnownApp("Google", "googleapp://", 0xFF4285F4), KnownApp("Google Maps", "comgooglemaps://", 0xFF1FA463),
        KnownApp("Instagram", "instagram://", 0xFFC13584), KnownApp("LinkedIn", "linkedin://", 0xFF0A66C2), KnownApp("Mail", "message://", 0xFF2F9BF4), KnownApp("Maps", "maps://", 0xFF34A853), KnownApp("Messages", "sms://", 0xFF34C759), KnownApp("Messenger", "fb-messenger://", 0xFF8A4DFF),
        KnownApp("Music", "music://", 0xFFFA2D48), KnownApp("Netflix", "nflx://", 0xFFB20710), KnownApp("Notes", "mobilenotes://", 0xFFE0A800), KnownApp("Phone", "mobilephone://", 0xFF34C759), KnownApp("Photos", "photos-redirect://", 0xFFFF8A4C), KnownApp("Pinterest", "pinterest://", 0xFFE60023), KnownApp("Reddit", "reddit://", 0xFFFF4500),
        KnownApp("Reminders", "x-apple-reminderkit://", 0xFF5A5A66), KnownApp("Shortcuts", "shortcuts://", 0xFF6A5CFF), KnownApp("Snapchat", "snapchat://", 0xFFD6C400), KnownApp("Spotify", "spotify://", 0xFF1DB954), KnownApp("Telegram", "tg://", 0xFF229ED9), KnownApp("TikTok", "snssdk1233://", 0xFF111114),
        KnownApp("Wallet", "shoebox://", 0xFF1A1A1F), KnownApp("WhatsApp", "whatsapp://", 0xFF25D366), KnownApp("X", "twitter://", 0xFF14171A), KnownApp("YouTube", "youtube://", 0xFFE02020), KnownApp("Zoom", "zoomus://", 0xFF2D8CFF),
    )
    /** Android package names used by a few designs, and the same app here */
    private val same = mapOf("com.google.android.googlequicksearchbox" to "googleapp://", "com.google.android.youtube" to "youtube://", "com.google.android.apps.maps" to "comgooglemaps://")
    fun of(key: String) = (same[key] ?: key).let { k -> list.firstOrNull { it.scheme == k } }
}
