@file:Suppress("unused", "UNUSED_PARAMETER", "MemberVisibilityCanBePrivate")
package android.content

import android.content.pm.PackageManager
import android.net.Uri
import java.io.File
import zcompat.Host

open class Context {
    val applicationContext: Context get() = this
    val packageName: String get() = "com.smrh.zujaj"
    val packageManager = PackageManager()
    val contentResolver = ContentResolver()
    val resources = android.content.res.Resources()
    val assets = android.content.res.AssetManager()
    val filesDir: File get() = File("/zujaj/files").also { it.mkdirs() }
    val cacheDir: File get() = File("/zujaj/cache").also { it.mkdirs() }
    fun getString(id: Int): String = com.smrh.zujaj.R.strings[id].orEmpty()
    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = SharedPreferences.of(name)
    fun checkSelfPermission(p: String): Int = if (p.contains("NOTIFICATIONS") && Host.notificationsAllowed()) 0 else -1
    fun getSystemService(name: String): Any? = when (name) { CLIPBOARD_SERVICE -> ClipboardManager; else -> null }
    fun startActivity(i: Intent) { if (!i.run()) throw ActivityNotFoundException() }
    companion object { const val MODE_PRIVATE = 0; const val CLIPBOARD_SERVICE = "clipboard"; const val POWER_SERVICE = "power"; const val AUDIO_SERVICE = "audio"; const val ALARM_SERVICE = "alarm" }
}
class ActivityNotFoundException : RuntimeException("no app for this")

class ComponentName(val packageName: String, val className: String)

class ContentResolver {
    fun openInputStream(u: Uri): java.io.InputStream? = u.path?.let { File(it) }?.takeIf { it.exists() }?.let { java.io.ByteArrayInputStream(it.readBytes()) }
}

object ClipboardManager {
    class Item(val text: CharSequence?)
    val primaryClip: ClipData? get() = Host.clipboardGet()?.let { ClipData(it) }
    fun setPrimaryClip(c: ClipData) = Host.clipboardSet(c.text)
}
class ClipData(internal val text: String) { fun getItemAt(i: Int) = ClipboardManager.Item(text); companion object { fun newPlainText(label: String, t: String) = ClipData(t) } }

/** Only what an iPhone can act on: open a link, call, message, share. */
class Intent(var action: String? = null, var data: Uri? = null) {
    constructor(o: Intent) : this(o.action, o.data) { type = o.type; pkg = o.pkg; extras.putAll(o.extras); inner = o.inner }
    var type: String? = null
    var pkg: String? = null
    var inner: Intent? = null
    val extras = HashMap<String, Any?>()
    fun setType(t: String?) = apply { type = t }
    fun setAction(a: String?) = apply { action = a }
    fun setData(u: Uri?) = apply { data = u }
    fun setPackage(p: String?) = apply { pkg = p }
    fun setComponent(c: ComponentName?) = apply { pkg = c?.packageName }
    fun addFlags(f: Int) = this
    fun addCategory(c: String) = this
    fun putExtra(k: String, v: Any?) = apply { extras[k] = v }
    fun getStringExtra(k: String) = extras[k] as? String
    fun getIntExtra(k: String, d: Int) = extras[k] as? Int ?: d
    fun resolveActivity(pm: PackageManager): ComponentName? = null
    /** the address this intent opens on an iPhone, if any */
    fun url(): String? = when (action) {
        ACTION_VIEW, ACTION_DIAL -> data?.toString()
        ACTION_SENDTO -> data?.toString()?.replace("smsto:", "sms:")
        ACTION_WEB_SEARCH -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(extras["query"]?.toString().orEmpty(), "UTF-8")
        "android.speech.action.WEB_SEARCH" -> "googleapp://"
        ACTION_ASSIST -> "https://gemini.google.com"
        "calendar" -> "calshow://"
        "alarms" -> "clock-alarm://"
        "timers" -> "clock-timer://"
        "camera" -> "camera://"
        "settings", "app", "battery", "storage", "power", "wifi", "wireless", "listener" -> "app-settings:"
        ACTION_MAIN -> pkg?.takeIf { "://" in it }
        else -> null
    }
    fun run(): Boolean {
        val i = inner ?: this
        if (i.action == ACTION_SEND) { Host.share(i.extras[EXTRA_TEXT]?.toString(), listOfNotNull((i.extras[EXTRA_STREAM] as? Uri)?.path)); return true }
        return i.url()?.let { Host.open(it) } ?: false
    }
    companion object {
        const val ACTION_VIEW = "view"; const val ACTION_DIAL = "dial"; const val ACTION_SENDTO = "sendto"; const val ACTION_SEND = "send"; const val ACTION_WEB_SEARCH = "websearch"; const val ACTION_ASSIST = "assist"
        const val ACTION_MAIN = "main"; const val ACTION_POWER_USAGE_SUMMARY = "power"; const val CATEGORY_LAUNCHER = "l"; const val CATEGORY_APP_CALCULATOR = "calc"; const val CATEGORY_APP_MUSIC = "music"; const val CATEGORY_APP_CALENDAR = "cal"
        const val EXTRA_TEXT = "text"; const val EXTRA_STREAM = "stream"; const val EXTRA_SUBJECT = "subject"
        const val FLAG_ACTIVITY_NEW_TASK = 1; const val FLAG_ACTIVITY_CLEAR_TOP = 2; const val FLAG_GRANT_READ_URI_PERMISSION = 4
        fun createChooser(i: Intent, title: String?) = Intent(i.action).also { it.inner = i }
    }
}

class SharedPreferences private constructor(private val name: String) {
    private fun k(s: String) = "$name/$s"
    fun getString(key: String, d: String?): String? = zcompat.Store.get(k(key)) as? String ?: d
    fun getInt(key: String, d: Int): Int = (zcompat.Store.get(k(key)) as? Number)?.toInt() ?: d
    fun getLong(key: String, d: Long): Long = (zcompat.Store.get(k(key)) as? Number)?.toLong() ?: d
    fun getFloat(key: String, d: Float): Float = (zcompat.Store.get(k(key)) as? Number)?.toFloat() ?: d
    fun getBoolean(key: String, d: Boolean): Boolean = when (val v = zcompat.Store.get(k(key))) { is Boolean -> v; is Number -> v.toInt() != 0; else -> d }
    fun getStringSet(key: String, d: Set<String>?): Set<String>? = (zcompat.Store.get(k(key)) as? List<*>)?.map { it.toString() }?.toSet() ?: d
    fun contains(key: String) = zcompat.Store.get(k(key)) != null
    val all: Map<String, Any?> get() = zcompat.Store.keys().filter { it.startsWith("$name/") }.associate { it.removePrefix("$name/") to zcompat.Store.get(it) }
    fun edit() = Editor()
    inner class Editor {
        private val ops = ArrayList<Pair<String, Any?>>()
        fun putString(key: String, v: String?) = apply { ops += key to v }
        fun putInt(key: String, v: Int) = apply { ops += key to v.toLong() }
        fun putLong(key: String, v: Long) = apply { ops += key to v }
        fun putFloat(key: String, v: Float) = apply { ops += key to v.toDouble() }
        fun putBoolean(key: String, v: Boolean) = apply { ops += key to v }
        fun putStringSet(key: String, v: Set<String>?) = apply { ops += key to v?.toList() }
        fun remove(key: String) = apply { ops += key to null }
        fun clear() = apply { all.keys.forEach { ops += it to null } }
        fun apply() { ops.forEach { (a, b) -> zcompat.Store.set(k(a), b) }; ops.clear() }
        fun commit(): Boolean { apply(); return true }
    }
    companion object { private val m = HashMap<String, SharedPreferences>(); fun of(n: String) = m.getOrPut(n) { SharedPreferences(n) } }
}
