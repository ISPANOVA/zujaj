@file:Suppress("unused")
package androidx.activity.result.contract

import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import zcompat.Host

abstract class ActivityResultContract<I, O> { abstract fun run(i: I, done: (O) -> Unit) }
object ActivityResultContracts {
    class PickVisualMedia : ActivityResultContract<PickVisualMediaRequest, Uri?>() { override fun run(i: PickVisualMediaRequest, done: (Uri?) -> Unit) = Host.pickPhotos(1) { l -> done(l.firstOrNull()?.let { Uri.parse("file://$it") }) }; companion object { val ImageOnly = Any() } }
    class PickMultipleVisualMedia(private val max: Int) : ActivityResultContract<PickVisualMediaRequest, List<Uri>>() { override fun run(i: PickVisualMediaRequest, done: (List<Uri>) -> Unit) = Host.pickPhotos(max) { l -> done(l.map { Uri.parse("file://$it") }) } }
    class RequestMultiplePermissions : ActivityResultContract<Array<String>, Map<String, Boolean>>() { override fun run(i: Array<String>, done: (Map<String, Boolean>) -> Unit) = Host.askLocation { ok -> done(i.associateWith { ok }) } }
    class RequestPermission : ActivityResultContract<String, Boolean>() { override fun run(i: String, done: (Boolean) -> Unit) = Host.askNotifications(done) }
}
