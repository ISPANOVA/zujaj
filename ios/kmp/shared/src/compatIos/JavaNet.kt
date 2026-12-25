@file:Suppress("unused")
package java.net

import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.toBytes
import java.io.nsData
import kotlinx.cinterop.convert
import platform.Foundation.*
import platform.darwin.DISPATCH_TIME_FOREVER
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait

class URL(private val s: String) {
    fun openConnection() = HttpURLConnection(s)
    fun openStream(): InputStream = openConnection().inputStream
    val host get() = s.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':')
    val path get() = "/" + s.substringAfter("://").substringAfter('/', "").substringBefore('?').substringBefore('#')
    fun readBytes() = openStream().readBytes()
    fun readText() = readBytes().decodeToString()
    override fun toString() = s
}
/** A blocking request, as the Android code expects; always called off the main thread. */
class HttpURLConnection internal constructor(private val url: String) {
    var connectTimeout = 15000; var readTimeout = 15000; var requestMethod = "GET"; var doOutput = false; var doInput = true; var instanceFollowRedirects = true; var useCaches = true
    private val head = HashMap<String, String>()
    val outputStream = ByteArrayOutputStream()
    private var body: ByteArray? = null; private var code = -1; private var resp: NSHTTPURLResponse? = null; private var done = false
    fun setRequestProperty(k: String, v: String) { head[k] = v }
    private fun run() {
        if (done) return; done = true
        val u = NSURL.URLWithString(url) ?: NSURL.URLWithString(url.replace(" ", "%20").replace("|", "%7C")) ?: throw IOException("bad url $url")
        val r = NSMutableURLRequest.requestWithURL(u)
        r.setTimeoutInterval((connectTimeout + readTimeout) / 1000.0); r.setHTTPMethod(if (outputStream.size() > 0 && requestMethod == "GET") "POST" else requestMethod)
        head.forEach { (k, v) -> r.setValue(v, forHTTPHeaderField = k) }
        if (outputStream.size() > 0) r.setHTTPBody(outputStream.toByteArray().nsData())
        val sem = dispatch_semaphore_create(0); var err: String? = null
        NSURLSession.sharedSession.dataTaskWithRequest(r) { d, rs, e -> body = d?.toBytes(); resp = rs as? NSHTTPURLResponse; code = resp?.statusCode?.toInt() ?: -1; err = e?.localizedDescription; dispatch_semaphore_signal(sem) }.resume()
        dispatch_semaphore_wait(sem, DISPATCH_TIME_FOREVER)
        err?.let { throw IOException(it) }
    }
    fun connect() = run()
    val responseCode: Int get() { run(); return code }
    val inputStream: InputStream get() { run(); if (code >= 400) throw IOException("HTTP $code"); return ByteArrayInputStream(body ?: ByteArray(0)) }
    val errorStream: InputStream? get() { run(); return ByteArrayInputStream(body ?: ByteArray(0)) }
    fun getHeaderField(k: String): String? { run(); return resp?.valueForHTTPHeaderField(k) }
    fun disconnect() {}
}
object URLEncoder {
    fun encode(s: String, enc: String): String { val o = StringBuilder(); for (b in s.encodeToByteArray()) { val c = (b.toInt() and 0xFF).toChar(); when { c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in ".-*_" -> o.append(c); c == ' ' -> o.append('+'); else -> { o.append('%'); o.append((b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')) } } }; return o.toString() }
}
object URLDecoder { fun decode(s: String, enc: String): String = (s.replace("+", " ") as NSString).stringByRemovingPercentEncoding ?: s }
