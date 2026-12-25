@file:Suppress("unused")
package java.io

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.convert
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDictionary
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.posix.memcpy
import zcompat.Storage

open class IOException(m: String? = null) : Exception(m)
class FileNotFoundException(m: String? = null) : IOException(m)

fun NSData.toBytes(): ByteArray { val n = length.toInt(); val o = ByteArray(n); if (n > 0) o.usePinned { memcpy(it.addressOf(0), bytes, length) }; return o }
fun ByteArray.nsData(): NSData = if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

abstract class OutputStream : AutoCloseable { abstract fun write(b: ByteArray); fun write(b: ByteArray, off: Int, len: Int) = write(b.copyOfRange(off, off + len)); fun write(b: Int) = write(byteArrayOf(b.toByte())); open fun flush() {}; override fun close() {} }
class ByteArrayOutputStream(cap: Int = 32) : OutputStream() {
    private val parts = ArrayList<ByteArray>()
    override fun write(b: ByteArray) { parts.add(b.copyOf()) }
    fun size() = parts.sumOf { it.size }
    fun toString(enc: String) = toByteArray().decodeToString()
    fun toByteArray(): ByteArray { val o = ByteArray(size()); var i = 0; for (p in parts) { p.copyInto(o, i); i += p.size }; return o }
}
class FileOutputStream(private val f: File) : OutputStream() { constructor(p: String) : this(File(p)); private val buf = ByteArrayOutputStream(); private var done = false; override fun write(b: ByteArray) = buf.write(b); override fun close() { if (!done) { done = true; f.writeBytes(buf.toByteArray()) } } }
open class InputStream(private val b: ByteArray) : AutoCloseable {
    private var i = 0
    fun readBytes(): ByteArray = b.copyOfRange(i, b.size).also { i = b.size }
    fun read(o: ByteArray): Int { if (i >= b.size) return -1; val n = minOf(o.size, b.size - i); b.copyInto(o, 0, i, i + n); i += n; return n }
    fun copyTo(o: OutputStream): Long { val r = readBytes(); o.write(r); return r.size.toLong() }
    fun bufferedReader() = Reader(this)
    override fun close() {}
}
class ByteArrayInputStream(b: ByteArray) : InputStream(b)
class Reader(private val s: InputStream) : AutoCloseable { fun readText() = s.readBytes().decodeToString(); fun readLines() = readText().lines(); override fun close() {} }

/**
 * Files live under a fixed virtual root ("/zujaj/files/…"): iOS moves an app's real folder at every update,
 * so a full path saved in a widget's settings would stop working.
 */
class File(val path: String) {
    constructor(parent: File, child: String) : this(parent.path.trimEnd('/') + "/" + child)
    constructor(parent: String, child: String) : this(parent.trimEnd('/') + "/" + child)
    val real: String get() = Storage.real(path)
    private val fm get() = NSFileManager.defaultManager
    val name get() = path.substringAfterLast('/')
    val extension get() = name.substringAfterLast('.', "")
    val nameWithoutExtension get() = name.substringBeforeLast('.')
    val absolutePath get() = path
    val parentFile: File? get() = path.substringBeforeLast('/', "").ifBlank { null }?.let { File(it) }
    fun exists() = fm.fileExistsAtPath(real)
    val isDirectory: Boolean get() = (fm.contentsOfDirectoryAtPath(real, null)) != null
    val isFile get() = exists() && !isDirectory
    fun mkdirs(): Boolean = fm.createDirectoryAtPath(real, true, null, null)
    fun mkdir() = mkdirs()
    fun delete(): Boolean = fm.removeItemAtPath(real, null)
    fun deleteRecursively() = delete()
    private fun attr(k: String?) = (fm.attributesOfItemAtPath(real, null))?.get(k)
    fun length(): Long = (attr(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
    fun lastModified(): Long = ((attr(NSFileModificationDate) as? NSDate)?.timeIntervalSince1970 ?: 0.0).times(1000).toLong()
    fun list(): Array<String>? = fm.contentsOfDirectoryAtPath(real, null)?.map { it.toString() }?.toTypedArray()
    fun listFiles(): Array<File>? = list()?.map { File(this, it) }?.toTypedArray()
    fun listFiles(p: (File) -> Boolean): Array<File>? = listFiles()?.filter(p)?.toTypedArray()
    fun readBytes(): ByteArray = (NSData.dataWithContentsOfFile(real) ?: throw FileNotFoundException(path)).toBytes()
    fun readText() = readBytes().decodeToString()
    fun writeBytes(b: ByteArray) { parentFile?.mkdirs(); if (!b.nsData().writeToFile(real, true)) throw IOException("can't write $path") }
    fun writeText(s: String) = writeBytes(s.encodeToByteArray())
    fun outputStream() = FileOutputStream(this)
    fun inputStream(): InputStream = ByteArrayInputStream(readBytes())
    fun renameTo(o: File): Boolean { o.delete(); return fm.moveItemAtPath(real, o.real, null) }
    fun copyTo(o: File, overwrite: Boolean = false): File { if (o.exists()) { if (!overwrite) throw IOException("exists"); o.delete() }; o.parentFile?.mkdirs(); o.writeBytes(readBytes()); return o }
    override fun equals(other: Any?) = other is File && other.path == path
    override fun hashCode() = path.hashCode()
    override fun toString() = path
}
