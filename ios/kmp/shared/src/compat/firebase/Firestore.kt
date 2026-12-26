@file:Suppress("unused", "UNUSED_PARAMETER", "UNCHECKED_CAST")
package com.google.firebase.firestore

import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/* The few Firestore calls the app makes, over Firestore's own web address (no Google library on iOS). */

private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
class Task<T> internal constructor(internal val d: Deferred<T>)
internal fun <T> task(b: suspend () -> T) = Task(scope.async { b() })

class FirebaseFirestoreException(m: String, val code: Int) : Exception(m)
class FieldValue private constructor(internal val kind: String, internal val v: Any) {
    companion object {
        fun increment(n: Long) = FieldValue("increment", n)
        fun increment(n: Int) = FieldValue("increment", n.toLong())
        fun arrayUnion(vararg v: Any) = FieldValue("appendMissingElements", v.toList())
        fun arrayRemove(vararg v: Any) = FieldValue("removeAllFromArray", v.toList())
    }
}
class SetOptions private constructor() { companion object { private val m = SetOptions(); fun merge() = m } }
class ListenerRegistration internal constructor(private val j: Job) { fun remove() = j.cancel() }

internal object Net {
    private val base get() = "https://firestore.googleapis.com/v1/projects/${FirebaseApp.project}/databases/(default)/documents"
    val root get() = "projects/${FirebaseApp.project}/databases/(default)/documents"
    fun call(path: String, body: JSONObject? = null): Any? {
        val c = URL(base + path + (if ('?' in path) "&" else "?") + "key=" + FirebaseApp.key).openConnection() as HttpURLConnection
        c.connectTimeout = 12000; c.readTimeout = 20000
        com.google.firebase.auth.FirebaseAuth.token()?.let { c.setRequestProperty("Authorization", "Bearer $it") }
        if (body != null) { c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.write(body.toString().encodeToByteArray()) }
        val code = c.responseCode
        if (code == 404 && body == null) return null
        val t = (if (code >= 400) c.errorStream else c.inputStream)?.readBytes()?.decodeToString().orEmpty().trim()
        if (code >= 400) throw FirebaseFirestoreException("Firestore $code ${t.take(200)}", code)
        return if (t.startsWith("[")) JSONArray(t) else JSONObject(t)
    }
    fun enc(v: Any?): JSONObject = JSONObject().also { o -> when (v) {
        null -> o.put("nullValue", JSONObject.NULL); is Boolean -> o.put("booleanValue", v); is String -> o.put("stringValue", v)
        is Double, is Float -> o.put("doubleValue", (v as Number).toDouble()); is Number -> o.put("integerValue", v.toLong().toString())
        is Map<*, *> -> o.put("mapValue", JSONObject().put("fields", fields(v as Map<String, Any?>)))
        is Collection<*> -> o.put("arrayValue", list(v)); else -> o.put("stringValue", v.toString()) } }
    fun list(v: Collection<*>) = JSONObject().put("values", JSONArray(v.map { enc(it) }))
    fun fields(m: Map<String, Any?>) = JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, enc(v)) } }
    fun dec(o: JSONObject): Any? { val k = o.keys().next(); return when (k) {
        "integerValue" -> o.getLong(k); "doubleValue" -> o.getDouble(k); "booleanValue" -> o.getBoolean(k); "nullValue" -> null
        "arrayValue" -> o.getJSONObject(k).optJSONArray("values")?.let { a -> (0 until a.length()).map { dec(a.getJSONObject(it)) } } ?: emptyList<Any?>()
        "mapValue" -> map(o.getJSONObject(k).optJSONObject("fields")); else -> o.optString(k) } }
    fun map(f: JSONObject?): Map<String, Any?> = f?.let { j -> buildMap { j.keys().forEach { put(it, dec(j.getJSONObject(it))) } } } ?: emptyMap()
    /** one write of a commit */
    fun write(d: DocumentReference, m: Map<String, Any?>, merge: Boolean, mustExist: Boolean?, updateTime: String? = null): JSONObject {
        val plain = m.filterValues { it !is FieldValue }; val special = m.filterValues { it is FieldValue }
        val w = JSONObject().put("update", JSONObject().put("name", root + "/" + d.path).put("fields", fields(plain)))
        if (merge) w.put("updateMask", JSONObject().put("fieldPaths", JSONArray(plain.keys)))
        if (special.isNotEmpty()) w.put("updateTransforms", JSONArray(special.map { (k, v) -> v as FieldValue; JSONObject().put("fieldPath", k).put(v.kind, if (v.v is List<*>) list(v.v) else enc(v.v)) }))
        if (updateTime != null) w.put("currentDocument", JSONObject().put("updateTime", updateTime)) else if (mustExist != null) w.put("currentDocument", JSONObject().put("exists", mustExist))
        return w
    }
    fun commit(w: List<JSONObject>) { call(":commit", JSONObject().put("writes", JSONArray(w))) }
}

class DocumentSnapshot internal constructor(val reference: DocumentReference, private val j: JSONObject?) {
    val id get() = reference.id
    fun exists() = j != null
    val data: Map<String, Any?>? by lazy { j?.let { Net.map(it.optJSONObject("fields")) } }
    internal val updateTime get() = j?.optString("updateTime")?.ifBlank { null }
    internal val raw get() = j?.toString()
    fun get(k: String): Any? = data?.get(k)
    fun getString(k: String) = get(k) as? String
    fun getLong(k: String) = (get(k) as? Number)?.toLong()
    fun getDouble(k: String) = (get(k) as? Number)?.toDouble()
    fun getBoolean(k: String) = get(k) as? Boolean
}
class QuerySnapshot internal constructor(val documents: List<DocumentSnapshot>) { val isEmpty get() = documents.isEmpty(); fun size() = documents.size }

class DocumentReference internal constructor(internal val path: String) {
    val id get() = path.substringAfterLast('/')
    fun collection(n: String) = CollectionReference("$path/$n")
    internal fun read() = DocumentSnapshot(this, Net.call("/$path") as JSONObject?)
    fun get() = task { read() }
    fun set(m: Map<String, Any?>) = task { Net.commit(listOf(Net.write(this, m, false, null))) }
    fun set(m: Map<String, Any?>, o: SetOptions) = task { Net.commit(listOf(Net.write(this, m, true, null))) }
    fun update(m: Map<String, Any?>) = task { Net.commit(listOf(Net.write(this, m, true, true))) }
    fun update(k: String, v: Any?) = update(mapOf(k to v))
    fun delete() = task { Net.commit(listOf(JSONObject().put("delete", Net.root + "/" + path))) }
    /** Checked now and every ten minutes while the app is open (live updates need Google's own library). */
    fun addSnapshotListener(cb: (DocumentSnapshot?, Exception?) -> Unit) = ListenerRegistration(scope.launch {
        var last: String? = "-"
        while (isActive) { try { val s = read(); if (s.raw != last) { last = s.raw; cb(s, null) } } catch (e: Exception) { cb(null, e) }; delay(600_000) }
    })
}
open class Query internal constructor(internal val path: String, private val where: List<Pair<String, Any?>> = emptyList(), private val order: Pair<String, Direction>? = null, private val max: Int = 0) {
    enum class Direction { ASCENDING, DESCENDING }
    fun whereEqualTo(k: String, v: Any?) = Query(path, where + (k to v), order, max)
    fun orderBy(k: String, d: Direction = Direction.ASCENDING) = Query(path, where, k to d, max)
    fun limit(n: Long) = Query(path, where, order, n.toInt())
    fun get() = task {
        val q = JSONObject().put("from", JSONArray(listOf(JSONObject().put("collectionId", path.substringAfterLast('/')))))
        if (where.isNotEmpty()) { val f = where.map { (k, v) -> JSONObject().put("fieldFilter", JSONObject().put("field", JSONObject().put("fieldPath", k)).put("op", "EQUAL").put("value", Net.enc(v))) }; q.put("where", if (f.size == 1) f[0] else JSONObject().put("compositeFilter", JSONObject().put("op", "AND").put("filters", JSONArray(f)))) }
        order?.let { (k, d) -> q.put("orderBy", JSONArray(listOf(JSONObject().put("field", JSONObject().put("fieldPath", k)).put("direction", d.name)))) }
        if (max > 0) q.put("limit", max)
        val parent = path.substringBeforeLast('/', "")
        val a = Net.call((if (parent.isEmpty()) "" else "/$parent") + ":runQuery", JSONObject().put("structuredQuery", q)) as JSONArray
        QuerySnapshot((0 until a.length()).mapNotNull { i -> a.getJSONObject(i).optJSONObject("document")?.let { DocumentSnapshot(DocumentReference(it.getString("name").substringAfter("/documents/")), it) } })
    }
}
class CollectionReference internal constructor(p: String) : Query(p) {
    fun document(id: String) = DocumentReference("$path/$id")
    fun document() = document((1..20).map { (('A'..'Z') + ('a'..'z') + ('0'..'9')).random() }.joinToString(""))
    fun add(m: Map<String, Any?>) = task { document().also { Net.commit(listOf(Net.write(it, m, false, false))) } }
}
class Transaction internal constructor() {
    internal val w = ArrayList<JSONObject>(); private val seen = HashMap<String, String?>()
    fun get(d: DocumentReference) = d.read().also { seen[d.path] = it.updateTime }
    fun update(d: DocumentReference, m: Map<String, Any?>) = apply { w += Net.write(d, m, true, true, seen[d.path]) }
    fun set(d: DocumentReference, m: Map<String, Any?>) = apply { w += Net.write(d, m, false, null) }
}
class WriteBatch internal constructor() {
    private val w = ArrayList<JSONObject>()
    fun update(d: DocumentReference, m: Map<String, Any?>) = apply { w += Net.write(d, m, true, true) }
    fun set(d: DocumentReference, m: Map<String, Any?>) = apply { w += Net.write(d, m, false, null) }
    fun commit() = task { Net.commit(w) }
}
class FirebaseFirestore private constructor() {
    fun collection(n: String) = CollectionReference(n)
    fun batch() = WriteBatch()
    fun <T> runTransaction(b: (Transaction) -> T): Task<T> = task {
        var left = 4
        while (true) { val t = Transaction(); val r = b(t); try { if (t.w.isNotEmpty()) Net.commit(t.w); return@task r } catch (e: FirebaseFirestoreException) { if (--left == 0 || e.code !in listOf(400, 409)) throw e } }
        @Suppress("UNREACHABLE_CODE") error("")
    }
    companion object { private val i = FirebaseFirestore(); fun getInstance() = i }
}
