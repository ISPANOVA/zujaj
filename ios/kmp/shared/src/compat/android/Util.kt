@file:Suppress("unused", "UNUSED_PARAMETER")
package android.util

import kotlin.io.encoding.Base64 as B64
import zcompat.Host

class DisplayMetrics { val density get() = Host.density; val scaledDensity get() = Host.density; val widthPixels get() = Host.widthPx; val heightPixels get() = Host.heightPx; val densityDpi get() = (Host.density * 160).toInt() }
object Log { fun w(t: String, m: String, e: Throwable? = null): Int { println("W/$t: $m ${e ?: ""}"); return 0 }; fun d(t: String, m: String): Int { println("D/$t: $m"); return 0 }; fun e(t: String, m: String, e: Throwable? = null) = w(t, m, e); fun i(t: String, m: String) = d(t, m) }
object Base64 {
    const val DEFAULT = 0; const val NO_PADDING = 1; const val NO_WRAP = 2; const val URL_SAFE = 8
    fun encodeToString(b: ByteArray, f: Int): String { val s = if (f and URL_SAFE != 0) B64.UrlSafe.encode(b) else B64.Default.encode(b); return if (f and NO_PADDING != 0) s.trimEnd('=') else s }
    fun decode(s: String, f: Int): ByteArray { val t = s.filterNot { it.isWhitespace() }.trimEnd('=').replace('-', '+').replace('_', '/'); return B64.Default.decode(t.padEnd((t.length + 3) / 4 * 4, '=')) }
}
open class LruCache<K : Any, V : Any>(private val max: Int) {
    private val m = LinkedHashMap<K, V>(); private var n = 0; private val l = zcompat.Lock()
    protected open fun sizeOf(key: K, value: V): Int = 1
    fun get(k: K): V? = l.run { m.remove(k)?.also { m[k] = it } }
    operator fun set(k: K, v: V) { put(k, v) }
    fun put(k: K, v: V): V? = l.run { val o = m.remove(k); if (o != null) n -= sizeOf(k, o); m[k] = v; n += sizeOf(k, v); while (n > max && m.size > 1) { val e = m.entries.first(); val ek = e.key; val ev = e.value; m.remove(ek); n -= sizeOf(ek, ev) }; o }
    fun remove(k: K): V? = l.run { m.remove(k)?.also { n -= sizeOf(k, it) } }
    fun evictAll() = l.run { m.clear(); n = 0 }
    fun size() = n
}
