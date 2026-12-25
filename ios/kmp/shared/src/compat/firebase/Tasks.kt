package kotlinx.coroutines.tasks
suspend fun <T> com.google.firebase.firestore.Task<T>.await(): T = d.await()
