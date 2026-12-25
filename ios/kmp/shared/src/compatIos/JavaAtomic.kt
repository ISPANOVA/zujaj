package java.util.concurrent.atomic
import kotlin.concurrent.AtomicInt
class AtomicBoolean(v: Boolean = false) { private val a = AtomicInt(if (v) 1 else 0); fun get() = a.value == 1; fun set(v: Boolean) { a.value = if (v) 1 else 0 }; fun compareAndSet(e: Boolean, n: Boolean) = a.compareAndSet(if (e) 1 else 0, if (n) 1 else 0) }
class AtomicInteger(v: Int = 0) { private val a = AtomicInt(v); fun get() = a.value; fun set(v: Int) { a.value = v }; fun incrementAndGet() = a.incrementAndGet(); fun decrementAndGet() = a.decrementAndGet() }
