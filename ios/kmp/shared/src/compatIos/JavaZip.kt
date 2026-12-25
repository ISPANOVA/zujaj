@file:Suppress("unused", "UNUSED_PARAMETER")
package java.util.zip

import kotlinx.cinterop.*
import platform.zlib.*

private fun run(b: ByteArray, inflate: Boolean): ByteArray = memScoped {
    val z = alloc<z_stream>(); val out = ArrayList<ByteArray>()
    if (inflate) inflateInit2_(z.ptr, -15, ZLIB_VERSION, sizeOf<z_stream>().convert()) else deflateInit2_(z.ptr, 9, Z_DEFLATED, -15, 8, Z_DEFAULT_STRATEGY, ZLIB_VERSION, sizeOf<z_stream>().convert())
    val src = if (b.isEmpty()) ByteArray(1) else b
    src.usePinned { p ->
        z.next_in = p.addressOf(0).reinterpret(); z.avail_in = b.size.convert()
        while (true) {
            val buf = ByteArray(4096); var r = 0
            buf.usePinned { q -> z.next_out = q.addressOf(0).reinterpret(); z.avail_out = 4096u; r = if (inflate) inflate(z.ptr, Z_NO_FLUSH) else deflate(z.ptr, Z_FINISH) }
            val n = 4096 - z.avail_out.toInt(); out += buf.copyOf(n)
            if (r == Z_STREAM_END) break
            if (r != Z_OK || n == 0) { if (inflate) inflateEnd(z.ptr) else deflateEnd(z.ptr); error("bad data") }
        }
    }
    if (inflate) inflateEnd(z.ptr) else deflateEnd(z.ptr)
    val o = ByteArray(out.sumOf { it.size }); var i = 0; for (a in out) { a.copyInto(o, i); i += a.size }; o
}
class Deflater(level: Int = 9, nowrap: Boolean = false) { private var d = ByteArray(0); private var i = 0; private var o: ByteArray? = null
    fun setInput(b: ByteArray) { d = b }; fun finish() { o = run(d, false) }; fun finished() = o != null && i >= o!!.size
    fun deflate(b: ByteArray): Int { val n = minOf(b.size, o!!.size - i); o!!.copyInto(b, 0, i, i + n); i += n; return n }; fun end() {}
    companion object { const val BEST_COMPRESSION = 9 } }
class Inflater(nowrap: Boolean = false) { private var i = 0; private var o = ByteArray(0)
    fun setInput(b: ByteArray) { o = run(b, true) }; fun finished() = i >= o.size; fun needsInput() = false; fun needsDictionary() = false
    fun inflate(b: ByteArray): Int { val n = minOf(b.size, o.size - i); o.copyInto(b, 0, i, i + n); i += n; return n }; fun end() {} }
