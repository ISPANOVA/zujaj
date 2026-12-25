@file:Suppress("UNUSED_PARAMETER")
package com.google.firebase
object FirebaseApp {
    var key = ""; var project = ""
    fun getApps(c: android.content.Context): List<FirebaseApp> = if (key.isBlank()) emptyList() else listOf(this)
    fun initializeApp(c: android.content.Context, o: FirebaseOptions) { key = o.key; project = o.project }
}
class FirebaseOptions(internal val key: String, internal val project: String) { class Builder { private var k = ""; private var p = ""; fun setApiKey(s: String) = apply { k = s }; fun setApplicationId(s: String) = this; fun setProjectId(s: String) = apply { p = s }; fun setStorageBucket(s: String) = this; fun build() = FirebaseOptions(k, p) } }
