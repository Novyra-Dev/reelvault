package org.reelvault.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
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
            val orientation = context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            val upright = applyExifOrientation(bitmap, orientation)
            val dir = File(context.filesDir, "posters").apply { mkdirs() }
            val file = File(dir, "p_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { upright.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            file.absolutePath
        }
    } catch (e: Exception) {
        null
    }
}

// Turns the picture upright, as the camera recorded it. Returns the same bitmap when no change is needed.
private fun applyExifOrientation(src: Bitmap, orientation: Int): Bitmap {
    val m = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.preScale(1f, -1f)
        else -> return src
    }
    val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    if (out != src) src.recycle()
    return out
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
