@file:Suppress("unused", "UNUSED_PARAMETER")
package java.util.concurrent

import platform.Foundation.NSDate
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSRecursiveLock
import platform.Foundation.NSThread
import platform.Foundation.compare
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.operationCount

enum class TimeUnit(internal val ms: Long) { MILLISECONDS(1), SECONDS(1000), MINUTES(60000), HOURS(3600000), DAYS(86400000) }
class ExecutorService internal constructor(n: Int) {
    private val q = NSOperationQueue().apply { maxConcurrentOperationCount = n.toLong() }
    fun execute(r: () -> Unit) { q.addOperationWithBlock { runCatching(r) } }
    fun submit(r: () -> Unit) = execute(r)
    fun shutdown() {}
    fun awaitTermination(t: Long, u: TimeUnit): Boolean { val end = NSDate.dateWithTimeIntervalSinceNow(t * u.ms / 1000.0); while (q.operationCount > 0u) { if (end.compare(NSDate()) < 0) return false; NSThread.sleepForTimeInterval(0.02) }; return true }
}
object Executors { fun newFixedThreadPool(n: Int) = ExecutorService(n); fun newSingleThreadExecutor() = ExecutorService(1) }

open class ConcurrentHashMap<K, V> : AbstractMutableMap<K, V>() {
    private val m = HashMap<K, V>(); private val l = NSRecursiveLock()
    private inline fun <T> lock(b: () -> T): T { l.lock(); try { return b() } finally { l.unlock() } }
    override val entries: MutableSet<MutableMap.MutableEntry<K, V>> get() = lock { LinkedHashSet(HashMap(m).entries) }
    override val size: Int get() = lock { m.size }
    override fun put(key: K, value: V): V? = lock { m.put(key, value) }
    override fun get(key: K): V? = lock { m[key] }
    override fun remove(key: K): V? = lock { m.remove(key) }
    override fun containsKey(key: K) = lock { m.containsKey(key) }
    override fun clear() = lock { m.clear() }
}
class ConcurrentLinkedQueue<T> : AbstractMutableCollection<T>() {
    private val a = ArrayList<T>(); private val l = NSRecursiveLock()
    private inline fun <R> lock(b: () -> R): R { l.lock(); try { return b() } finally { l.unlock() } }
    override val size: Int get() = lock { a.size }
    override fun add(element: T): Boolean = lock { a.add(element) }
    override fun iterator(): MutableIterator<T> = lock { ArrayList(a).iterator() }
    fun poll(): T? = lock { a.removeFirstOrNull() }
}
