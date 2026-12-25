@file:Suppress("unused", "UNUSED_PARAMETER")
package android.net
class Uri private constructor(private val s: String) {
    val scheme get() = s.substringBefore(':', "").ifBlank { null }
    val host get() = s.substringAfter("://", "").substringBefore('/').substringBefore('?').substringBefore('#').ifBlank { null }
    val path: String? get() = if (s.startsWith("file:")) s.removePrefix("file://") else ("/" + s.substringAfter("://", "").substringAfter('/', "").substringBefore('?').substringBefore('#')).takeIf { it.length > 1 }
    val fragment get() = s.substringAfter('#', "").ifBlank { null }
    val pathSegments get() = path?.split('/')?.filter { it.isNotBlank() } ?: emptyList()
    val lastPathSegment get() = pathSegments.lastOrNull()
    fun getQueryParameter(k: String) = s.substringAfter('?', "").substringBefore('#').split('&').firstOrNull { it.startsWith("$k=") }?.substringAfter('=')
    override fun toString() = s
    override fun equals(other: Any?) = other is Uri && other.s == s
    override fun hashCode() = s.hashCode()
    companion object { fun parse(s: String) = Uri(s); fun fromFile(f: java.io.File) = Uri("file://" + f.path); fun encode(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20"); val EMPTY = Uri("") }
}
