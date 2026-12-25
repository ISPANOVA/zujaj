@file:Suppress("unused")
package org.json

class JSONException(m: String) : RuntimeException(m)

private class P(private val s: String) {
    var i = 0
    private fun ws() { while (i < s.length && s[i] <= ' ') i++ }
    fun value(): Any? {
        ws(); if (i >= s.length) throw JSONException("End of input")
        when (s[i]) {
            '{' -> { i++; val o = JSONObject(); ws(); if (s[i] == '}') { i++; return o }; while (true) { ws(); val k = str(); ws(); if (s[i] != ':') throw JSONException("Expected ':' at $i"); i++; o.map[k] = value(); ws(); when (s[i++]) { ',' -> continue; '}' -> return o; else -> throw JSONException("Unterminated object at $i") } } }
            '[' -> { i++; val a = JSONArray(); ws(); if (s[i] == ']') { i++; return a }; while (true) { a.list.add(value()); ws(); when (s[i++]) { ',' -> continue; ']' -> return a; else -> throw JSONException("Unterminated array at $i") } } }
            '"' -> return str()
        }
        val b = i; while (i < s.length && s[i] !in ",:]}" && s[i] > ' ') i++
        val t = s.substring(b, i)
        return when (t) { "true" -> true; "false" -> false; "null" -> JSONObject.NULL; else -> t.toIntOrNull() ?: t.toLongOrNull() ?: t.toDoubleOrNull() ?: throw JSONException("Bad value $t at $b") }
    }
    private fun str(): String {
        if (s[i] != '"') throw JSONException("Expected a string at $i"); i++
        val o = StringBuilder()
        while (true) { val c = s[i++]; if (c == '"') return o.toString(); if (c != '\\') { o.append(c); continue }
            when (val e = s[i++]) { 'n' -> o.append('\n'); 't' -> o.append('\t'); 'r' -> o.append('\r'); 'b' -> o.append('\b'); 'f' -> o.append('\u000C'); 'u' -> { o.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }; else -> o.append(e) } }
    }
}
private fun parse(s: String): Any? = try { P(s).value() } catch (e: IndexOutOfBoundsException) { throw JSONException("Unterminated input") }
internal fun quote(s: String): String { val o = StringBuilder("\""); for (c in s) when (c) { '"' -> o.append("\\\""); '\\' -> o.append("\\\\"); '\n' -> o.append("\\n"); '\r' -> o.append("\\r"); '\t' -> o.append("\\t"); else -> if (c < ' ') o.append("\\u" + c.code.toString(16).padStart(4, '0')) else o.append(c) }; return o.append('"').toString() }
internal fun text(v: Any?): String = when (v) { null, JSONObject.NULL -> "null"; is String -> quote(v); is Float, is Double -> { val d = (v as Number).toDouble(); if (d == kotlin.math.floor(d) && kotlin.math.abs(d) < 1e15) d.toLong().toString() else d.toString() }; is Number, is Boolean, is JSONObject, is JSONArray -> v.toString(); is Map<*, *> -> JSONObject(v).toString(); is Collection<*> -> JSONArray(v).toString(); else -> quote(v.toString()) }
private fun num(v: Any?): Number? = when (v) { is Number -> v; is String -> v.toLongOrNull() ?: v.toDoubleOrNull(); else -> null }
private fun bool(v: Any?): Boolean? = when (v) { is Boolean -> v; is String -> v.lowercase().toBooleanStrictOrNull(); else -> null }

class JSONObject() {
    object NULL { override fun toString() = "null" }
    internal val map = LinkedHashMap<String, Any?>()
    constructor(s: String) : this() { val v = parse(s) as? JSONObject ?: throw JSONException("not an object"); map.putAll(v.map) }
    constructor(m: Map<*, *>) : this() { m.forEach { (k, v) -> map[k.toString()] = v } }
    fun put(k: String, v: Any?) = apply { if (v == null) map.remove(k) else map[k] = v }
    fun has(k: String) = map.containsKey(k)
    fun isNull(k: String) = map[k].let { it == null || it == NULL }
    fun length() = map.size
    fun keys(): Iterator<String> = map.keys.toList().iterator()
    fun names() = JSONArray(map.keys)
    fun remove(k: String): Any? = map.remove(k)
    fun opt(k: String): Any? = map[k]
    fun get(k: String): Any = map[k] ?: throw JSONException("No value for $k")
    fun optString(k: String, d: String = ""): String = map[k]?.toString() ?: d
    fun getString(k: String) = get(k).toString()
    fun optInt(k: String, d: Int = 0) = num(map[k])?.toInt() ?: d
    fun getInt(k: String) = num(get(k))?.toInt() ?: throw JSONException("$k is not an int")
    fun optLong(k: String, d: Long = 0) = num(map[k])?.toLong() ?: d
    fun getLong(k: String) = num(get(k))?.toLong() ?: throw JSONException("$k is not a long")
    fun optDouble(k: String, d: Double = Double.NaN) = num(map[k])?.toDouble() ?: d
    fun getDouble(k: String) = num(get(k))?.toDouble() ?: throw JSONException("$k is not a double")
    fun optBoolean(k: String, d: Boolean = false) = bool(map[k]) ?: d
    fun getBoolean(k: String) = bool(get(k)) ?: throw JSONException("$k is not a boolean")
    fun optJSONObject(k: String) = map[k] as? JSONObject
    fun getJSONObject(k: String) = map[k] as? JSONObject ?: throw JSONException("No object for $k")
    fun optJSONArray(k: String) = map[k] as? JSONArray
    fun getJSONArray(k: String) = map[k] as? JSONArray ?: throw JSONException("No array for $k")
    override fun toString() = map.entries.joinToString(",", "{", "}") { quote(it.key) + ":" + text(it.value) }
}
class JSONArray() {
    internal val list = ArrayList<Any?>()
    constructor(s: String) : this() { val v = parse(s) as? JSONArray ?: throw JSONException("not an array"); list.addAll(v.list) }
    constructor(c: Collection<*>) : this() { list.addAll(c) }
    fun put(v: Any?) = apply { list.add(v) }
    fun length() = list.size
    fun opt(i: Int): Any? = list.getOrNull(i)
    fun get(i: Int): Any = opt(i) ?: throw JSONException("No value at $i")
    fun optString(i: Int, d: String = "") = opt(i)?.toString() ?: d
    fun getString(i: Int) = get(i).toString()
    fun optInt(i: Int, d: Int = 0) = num(opt(i))?.toInt() ?: d
    fun getInt(i: Int) = num(get(i))?.toInt() ?: throw JSONException("not an int")
    fun getLong(i: Int) = num(get(i))?.toLong() ?: throw JSONException("not a long")
    fun getDouble(i: Int) = num(get(i))?.toDouble() ?: throw JSONException("not a double")
    fun optJSONObject(i: Int) = opt(i) as? JSONObject
    fun getJSONObject(i: Int) = opt(i) as? JSONObject ?: throw JSONException("No object at $i")
    fun optJSONArray(i: Int) = opt(i) as? JSONArray
    fun getJSONArray(i: Int) = opt(i) as? JSONArray ?: throw JSONException("No array at $i")
    override fun toString() = list.joinToString(",", "[", "]") { text(it) }
}
