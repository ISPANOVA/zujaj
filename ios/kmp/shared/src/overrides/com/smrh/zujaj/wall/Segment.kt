package com.smrh.zujaj.wall

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zcompat.Host

/** Finds the main subject of a photo with Apple's own Vision, and the sky as the second try. */
object Segment {
    sealed class Result { data class Ok(val mask: Bitmap) : Result(); data class Fail(val why: String) : Result() }
    suspend fun run(ctx: Context, photo: Bitmap): Result = withContext(Dispatchers.Default) {
        val k = (maxOf(photo.width, photo.height) / 1600f).coerceAtLeast(1f)
        val src = if (k > 1f) Bitmap.createScaledBitmap(photo, (photo.width / k).toInt(), (photo.height / k).toInt(), true) else photo
        val subject = runCatching { src.encode(Bitmap.CompressFormat.JPEG, 95)?.let { Host.segment(it) }?.let { Bitmap.fromEncoded(it) } }.getOrNull()
        subject?.let { m -> if (WallRender.coverage(m) in 0.03f..0.62f) return@withContext Result.Ok(m) }
        WallRender.skyMask(photo)?.let { return@withContext Result.Ok(it) }
        subject?.let { if (WallRender.coverage(it) < 0.8f) return@withContext Result.Ok(it) }
        Result.Fail("not found")
    }
}
