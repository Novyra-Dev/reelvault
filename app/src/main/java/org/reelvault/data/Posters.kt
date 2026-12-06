package org.reelvault.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Copies the picked image into the app's private storage, shrunk so it stays light.
suspend fun savePoster(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        if (bitmap == null) {
            null
        } else {
            val dir = File(context.filesDir, "posters").apply { mkdirs() }
            val file = File(dir, "p_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            file.absolutePath
        }
    } catch (e: Exception) {
        null
    }
}

fun deletePosterFile(path: String) {
    if (path.isNotEmpty()) {
        try {
            File(path).delete()
        } catch (e: Exception) {
            // ignore
        }
    }
}

fun deleteAllPosters(context: Context) {
    try {
        File(context.filesDir, "posters").deleteRecursively()
    } catch (e: Exception) {
        // ignore
    }
}
