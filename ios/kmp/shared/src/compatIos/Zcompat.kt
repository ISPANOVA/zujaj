@file:Suppress("unused", "UNUSED_PARAMETER")
package zcompat

import kotlinx.cinterop.convert
import kotlinx.cinterop.alloc
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.*
import kotlin.concurrent.Volatile
import kotlin.math.PI

/** The clock everything reads. A widget timeline moves it ahead to draw the coming minutes. */
object Clock { @Volatile var ahead = 0L; fun now(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong() + ahead }

object Storage {
    /** The folder the app and its widgets share. The group id is read from the signature: re-signing tools rename it. */
    val group: String by lazy { groupIds().firstOrNull { NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(it) != null } ?: "" }
    private fun groupIds(): List<String> {
        val i = NSBundle.mainBundle
        val alt = (i.objectForInfoDictionaryKey("ALTAppGroups") as? List<*>)?.map { it.toString() } ?: emptyList()
        val prov = i.pathForResource("embedded", "mobileprovision")?.let { p -> NSData.dataWithContentsOfFile(p) }?.let { d ->
            val s = NSString.create(d, NSISOLatin1StringEncoding)?.toString().orEmpty()
            s.substringAfter("com.apple.security.application-groups", "").substringBefore("</array>").split("<string>").drop(1).map { it.substringBefore("</string>") }
        } ?: emptyList()
        return alt + prov.filter { !it.contains('*') } + "group.com.smrh.zujaj"
    }
    val root: String by lazy {
        val c = if (group.isNotBlank()) NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(group)?.path else null
        (c ?: (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String)) + "/Zujaj"
    }
    val shared get() = group.isNotBlank()
    fun real(p: String) = if (p.startsWith("/zujaj/")) root + p.substring(7) else p
}

object System {
    fun currentTimeMillis() = Clock.now()
    fun nanoTime(): Long = (NSProcessInfo.processInfo.systemUptime * 1e9).toLong()
    fun identityHashCode(o: Any?) = o.hashCode()
    fun getProperty(k: String): String? = null
}
object Math {
    const val PI = kotlin.math.PI
    fun toRadians(d: Double) = d / 180 * PI
    fun toDegrees(r: Double) = r * 180 / PI
    fun floorMod(a: Int, b: Int) = a.mod(b)
    fun floorMod(a: Long, b: Long) = a.mod(b)
    fun floorMod(a: Long, b: Int) = a.mod(b)
    fun floorDiv(a: Int, b: Int) = a.floorDiv(b)
    fun sin(a: Double) = kotlin.math.sin(a); fun cos(a: Double) = kotlin.math.cos(a); fun sqrt(a: Double) = kotlin.math.sqrt(a)
    fun abs(a: Int) = kotlin.math.abs(a); fun max(a: Int, b: Int) = maxOf(a, b); fun min(a: Int, b: Int) = minOf(a, b); fun round(a: Float) = kotlin.math.floor(a + 0.5f).toInt()
}
object Integer { fun parseInt(s: String, r: Int = 10) = s.toInt(r); fun bitCount(i: Int) = i.countOneBits(); fun toHexString(i: Int) = i.toUInt().toString(16) }
class Thread(private val r: () -> Unit) {
    var isDaemon = false
    fun start(): Thread { val t = NSThread { runCatching(r) }; t.setStackSize(1uL shl 21); t.start(); return this }
    companion object { fun sleep(ms: Long) = NSThread.sleepForTimeInterval(ms / 1000.0) }
}
@kotlin.native.concurrent.ThreadLocal private val perThread = HashMap<Any, Any>()
class ThreadLocal<T : Any> { @Suppress("UNCHECKED_CAST") fun get(): T? = perThread[this] as T?; fun set(v: T?) { if (v == null) perThread.remove(this) else perThread[this] = v }; fun remove() = set(null) }
@Target(AnnotationTarget.FUNCTION) annotation class Synchronized
private val lock = NSRecursiveLock()
fun <T> synchronized(o: Any, b: () -> T): T { lock.lock(); try { return b() } finally { lock.unlock() } }

val Any.javaClass: JClass get() = JClass(this::class.simpleName ?: "Object")
class JClass(val simpleName: String) { val name get() = simpleName }

/** String.format for the few forms the app uses: %d %s %f %x with width, zero padding and precision. */
fun String.format(vararg a: Any?): String {
    val l = a.toList().let { if (it.firstOrNull() is java.util.Locale) it.drop(1) else it }; var n = 0
    return Regex("%(\\d+\\$)?([-+ 0,]*)(\\d+)?(?:\\.(\\d+))?([dsfxX%])").replace(this) { m ->
        val (pos, fl, w, pr, c) = m.destructured
        if (c == "%") return@replace "%"
        val v = l[if (pos.isNotEmpty()) pos.dropLast(1).toInt() - 1 else n++]
        var s = when (c) {
            "d" -> (v as Number).toLong().toString().let { if (',' in fl) group(it) else it }
            "x", "X" -> (if (v is Long) v.toULong().toString(16) else if (v is Byte) v.toUByte().toString(16) else if (v is Short) v.toUShort().toString(16) else (v as Number).toInt().toUInt().toString(16)).let { if (c == "X") it.uppercase() else it }
            "f" -> fixed((v as Number).toDouble(), pr.ifEmpty { "6" }.toInt()).let { if (',' in fl) group(it.substringBefore('.')) + (if ('.' in it) "." + it.substringAfter('.') else "") else it }
            else -> v.toString().let { if (pr.isNotEmpty()) it.take(pr.toInt()) else it }
        }
        if ('+' in fl && !s.startsWith("-")) s = "+$s"
        val wi = w.ifEmpty { "0" }.toInt()
        if ('-' in fl) s.padEnd(wi) else if ('0' in fl) (if (s.startsWith("-")) "-" + s.drop(1).padStart(wi - 1, '0') else s.padStart(wi, '0')) else s.padStart(wi)
    }
}
fun String.Companion.format(f: String, vararg a: Any?): String = f.format(*a)
fun String.Companion.format(l: java.util.Locale, f: String, vararg a: Any?): String = f.format(*a)
private fun group(s: String): String { val neg = s.startsWith("-"); val d = s.removePrefix("-"); return (if (neg) "-" else "") + d.reversed().chunked(3).joinToString(",").reversed() }
private fun fixed(v: Double, p: Int): String {
    var m = 1L; repeat(p) { m *= 10 }; val neg = v < 0; val x = kotlin.math.floor(kotlin.math.abs(v) * m + 0.5).toLong()
    val s = (x / m).toString() + if (p > 0) "." + (x % m).toString().padStart(p, '0') else ""; return if (neg && x != 0L) "-$s" else s
}
fun String.toByteArray(): ByteArray = encodeToByteArray()
fun String.uppercase(l: java.util.Locale) = uppercase()
fun String.lowercase(l: java.util.Locale) = lowercase()
fun <K, V> Map<K, V>.getOrDefault(k: K, d: V): V = this[k] ?: d

fun monotonic(): Long = System.nanoTime()
class Lock { private val l = NSRecursiveLock(); fun <T> run(b: () -> T): T { l.lock(); try { return b() } finally { l.unlock() } } }
/** Files shipped with the app: fonts and translations. The widget reads the app's own copy instead of carrying a second one. */
fun assetPath(name: String): String? { val b = NSBundle.mainBundle.bundlePath; return listOf("$b/zassets/$name", "$b/../../zassets/$name").firstOrNull { NSFileManager.defaultManager.fileExistsAtPath(it) } }
fun asset(name: String): ByteArray? = assetPath(name)?.let { p -> runCatching { java.io.File(p).readBytes() }.getOrNull() }
/** Settings shared by the app and its widgets. */
object Store {
    private val d: NSUserDefaults by lazy { if (Storage.shared) NSUserDefaults(suiteName = Storage.group) else NSUserDefaults.standardUserDefaults }
    fun get(k: String): Any? = d.objectForKey(k)
    fun set(k: String, v: Any?) { when (v) { null -> d.removeObjectForKey(k); is Boolean -> d.setBool(v, k); is Long -> d.setObject(NSNumber(longLong = v), k); is Double -> d.setObject(NSNumber(double = v), k); else -> d.setObject(v, k) } }
    fun keys(): List<String> = d.dictionaryRepresentation().keys.map { it.toString() }
}
/** Stays the same for this phone and this app: kept in the shared settings the first time. */
fun deviceId(): String = (Store.get("dev/id") as? String) ?: NSUUID().UUIDString.replace("-", "").lowercase().take(16).also { Store.set("dev/id", it) }
class Device(val battery: Int, val charging: Boolean, val total: Long, val free: Long, val ram: Long, val ramFree: Long, val uptime: Long)

fun <T : Comparable<T>> Iterable<T>.toSortedSet(): List<T> = distinct().sorted()
object Charsets { class C { fun name() = "UTF-8" }; val UTF_8 = C() }

/** Small secrets in the iPhone's keychain: this device only, never in a backup. */
object Secret {
    private fun q(k: String) = mutableMapOf<Any?, Any?>(bridge(platform.Security.kSecClass) to bridge(platform.Security.kSecClassGenericPassword), bridge(platform.Security.kSecAttrService) to "zujaj", bridge(platform.Security.kSecAttrAccount) to k)
    private fun bridge(s: platform.CoreFoundation.CFStringRef?): Any? = CFBridgingRelease(platform.CoreFoundation.CFRetain(s))
    private fun <T> cf(m: Map<Any?, Any?>, b: (platform.CoreFoundation.CFDictionaryRef?) -> T): T { val r = CFBridgingRetain(m); try { @Suppress("UNCHECKED_CAST") return b(r as platform.CoreFoundation.CFDictionaryRef?) } finally { platform.CoreFoundation.CFRelease(r) } }
    fun set(k: String, v: String?) {
        cf(q(k)) { platform.Security.SecItemDelete(it) }
        if (v != null) cf(q(k).also { it[bridge(platform.Security.kSecValueData)] = NSString.create(string = v).dataUsingEncoding(NSUTF8StringEncoding); it[bridge(platform.Security.kSecAttrAccessible)] = bridge(platform.Security.kSecAttrAccessibleWhenUnlockedThisDeviceOnly) }) { platform.Security.SecItemAdd(it, null) }
    }
    fun get(k: String): String? = kotlinx.cinterop.memScoped {
        val out = alloc<platform.CoreFoundation.CFTypeRefVar>()
        val r = cf(q(k).also { it[bridge(platform.Security.kSecReturnData)] = true }) { platform.Security.SecItemCopyMatching(it, out.ptr) }
        if (r != 0) null else (CFBridgingRelease(out.value) as? NSData)?.let { NSString.create(it, NSUTF8StringEncoding)?.toString() }
    }
}
