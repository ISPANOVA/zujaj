package com.smrh.zujaj.security

import android.content.Context
import zcompat.*

/** On iOS every app is signed and sealed by the system itself, so there is nothing to detect. */
object Guard {
    var reason = ""
    var remoteCerts: Set<String> = emptySet()
    const val isTest = false
    fun init(ctx: Context) {}
    fun compromised() = false
    fun certHashes(ctx: Context) = emptyList<String>()
    fun seal(value: String): String = java.security.MessageDigest.getInstance("SHA-256").digest("zujaj|$value|${zcompat.deviceId()}".toByteArray()).joinToString("") { "%02x".format(it) }
    fun verify(value: String, sig: String) = sig.isNotEmpty() && sig == seal(value)
}
object AdBlock { enum class Why { NONE, DNS, PRIVATE_DNS, APP }; val state = kotlinx.coroutines.flow.MutableStateFlow(Why.NONE); suspend fun check(ctx: Context) = Why.NONE }
