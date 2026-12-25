@file:Suppress("unused", "UNUSED_PARAMETER")
package java.security

import kotlinx.cinterop.*
import platform.CoreCrypto.CC_SHA256
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault

class MessageDigest private constructor() {
    fun digest(b: ByteArray): ByteArray { val o = ByteArray(32); val i = if (b.isEmpty()) ByteArray(1) else b; o.usePinned { p -> i.usePinned { q -> CC_SHA256(q.addressOf(0), b.size.convert(), p.addressOf(0).reinterpret()) } }; return o }
    companion object { fun getInstance(a: String) = MessageDigest(); fun isEqual(a: ByteArray, b: ByteArray) = a.contentEquals(b) }
}
class SecureRandom { private fun bytes(n: Int) = ByteArray(n).also { a -> a.usePinned { SecRandomCopyBytes(kSecRandomDefault, n.convert(), it.addressOf(0)) } }; fun nextInt(n: Int): Int { val b = bytes(4); return ((b[0].toLong() and 0x7F shl 24) or (b[1].toLong() and 0xFF shl 16) or (b[2].toLong() and 0xFF shl 8) or (b[3].toLong() and 0xFF)).rem(n).toInt() }; fun nextBytes(o: ByteArray) { bytes(o.size).copyInto(o) } }
