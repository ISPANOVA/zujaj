package zcompat
object Clock { var ahead = 0L; fun now() = java.lang.System.currentTimeMillis() + ahead }
object Storage { var root = java.lang.System.getProperty("java.io.tmpdir") + "/zujaj"; val group = ""; val shared = false; fun real(p: String) = if (p.startsWith("/zujaj/")) root + p.substring(7) else p }
fun monotonic() = java.lang.System.nanoTime()
class Lock { fun <T> run(b: () -> T): T = synchronized(this) { b() } }
var assetRoot = java.io.File("zassets")
fun asset(name: String): ByteArray? = java.io.File(assetRoot, name).takeIf { it.exists() }?.readBytes()
object Store { private val m = java.util.concurrent.ConcurrentHashMap<String, Any>(); fun get(k: String): Any? = m[k]; fun set(k: String, v: Any?) { if (v == null) m.remove(k) else m[k] = v }; fun keys(): List<String> = m.keys.toList() }
fun deviceId() = "desktop"
class Device(val battery: Int, val charging: Boolean, val total: Long, val free: Long, val ram: Long, val ramFree: Long, val uptime: Long)
fun device() = Device(76, false, 256_000_000_000, 98_000_000_000, 8_000_000_000, 3_100_000_000, 200_000)
object Place { fun allowed() = false; fun now(): Pair<Double, Double>? = null; fun city(a: Double, b: Double, l: String): String? = null }
object Notes { fun plan(group: String, list: List<Triple<Long, String, String>>) {}; fun now(id: Int, title: String, body: String, open: String) {} }
object Music { class Song(val title: String, val artist: String, val length: Long, val at: Long, val playing: Boolean, val key: String); fun allowed() = false; fun now(): Song? = null; fun art(): ByteArray? = null; fun command(c: String) {}; fun ask(done: (Boolean) -> Unit) = done(false) }
fun assetPath(name: String): String? = java.io.File(assetRoot, name).takeIf { it.exists() }?.path
object Secret { private val m = HashMap<String, String>(); fun set(k: String, v: String?) { if (v == null) m.remove(k) else m[k] = v }; fun get(k: String): String? = m[k] }
