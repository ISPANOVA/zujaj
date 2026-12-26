package com.google.firebase.auth

import com.google.firebase.FirebaseApp
import zcompat.*
import com.google.firebase.firestore.Task
import com.google.firebase.firestore.task
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/* Signing in to the control panel, over Firebase's own web address. Kept in memory only. */
class FirebaseUser internal constructor(val email: String?, internal var token: String, internal var refresh: String, internal var until: Long) {
    fun updatePassword(p: String): Task<Unit> = task { val j = FirebaseAuth.post("accounts:update", JSONObject().put("idToken", token).put("password", p).put("returnSecureToken", true)); FirebaseAuth.take(j, email) }
}
class FirebaseAuth private constructor() {
    val currentUser: FirebaseUser? get() = user
    fun signInWithEmailAndPassword(e: String, p: String): Task<Unit> = task { take(post("accounts:signInWithPassword", body(e, p)), e) }
    fun createUserWithEmailAndPassword(e: String, p: String): Task<Unit> = task { take(post("accounts:signUp", body(e, p)), e) }
    private fun body(e: String, p: String) = JSONObject().put("email", e).put("password", p).put("returnSecureToken", true)

    companion object {
        private val one = FirebaseAuth()
        private var user: FirebaseUser? = null
        fun getInstance() = one
        internal fun take(j: JSONObject, e: String?) { user = FirebaseUser(j.optString("email").ifBlank { e }, j.getString("idToken"), j.optString("refreshToken").ifBlank { user?.refresh ?: "" }, System.currentTimeMillis() + 50 * 60_000L) }
        internal fun post(what: String, b: JSONObject): JSONObject = send("https://identitytoolkit.googleapis.com/v1/$what?key=" + FirebaseApp.key, b)
        private fun send(u: String, b: JSONObject): JSONObject {
            val c = URL(u).openConnection() as HttpURLConnection
            c.connectTimeout = 12000; c.readTimeout = 20000; c.requestMethod = "POST"; c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.write(b.toString().encodeToByteArray())
            val code = c.responseCode; val t = (if (code >= 400) c.errorStream else c.inputStream)?.readBytes()?.decodeToString().orEmpty()
            if (code >= 400) throw Exception(runCatching { JSONObject(t).getJSONObject("error").getString("message") }.getOrDefault("HTTP $code"))
            return JSONObject(t)
        }
        /** the signed-in admin's pass for the database; renewed when it is about to end */
        internal fun token(): String? {
            val u = user ?: return null
            if (System.currentTimeMillis() > u.until && u.refresh.isNotBlank()) runCatching {
                val j = send("https://securetoken.googleapis.com/v1/token?key=" + FirebaseApp.key, JSONObject().put("grant_type", "refresh_token").put("refresh_token", u.refresh))
                u.token = j.getString("id_token"); u.refresh = j.optString("refresh_token").ifBlank { u.refresh }; u.until = System.currentTimeMillis() + 50 * 60_000L
            }
            return u.token.ifBlank { null }
        }
    }
}
