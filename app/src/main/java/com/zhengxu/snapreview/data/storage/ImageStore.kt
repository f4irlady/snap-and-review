package com.zhengxu.snapreview.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/**
 * Entry images live in internal storage (filesDir/entries) - no permission needed (EE5415 L06).
 * Only the file name is stored in Room; the absolute path is reconstructed on demand.
 */
class ImageStore(private val context: Context) {

    private val entryDir: File = File(context.filesDir, DIR_ENTRIES).apply { mkdirs() }
    private val cameraDir: File = File(context.cacheDir, DIR_CAMERA).apply { mkdirs() }

    fun newCameraUri(): Uri {
        val file = File(cameraDir, "cap_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, authority(), file)
    }

    fun authority(): String = "${context.packageName}.fileprovider"

    fun fileOf(relativeName: String?): File? =
        relativeName?.let { File(entryDir, it).takeIf { f -> f.exists() } }

    fun uriOf(relativeName: String?): Uri? =
        fileOf(relativeName)?.let { FileProvider.getUriForFile(context, authority(), it) }

    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampled(uri, MAX_DIMENSION) ?: return@runCatching null
            val name = "e_${System.currentTimeMillis()}_${Random.nextInt(1000)}.jpg"
            FileOutputStream(File(entryDir, name)).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            name
        }.getOrElse {
            Log.w(TAG, "import failed: $it")
            null
        }
    }

    suspend fun thumbnail(relativeName: String?, maxPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val file = fileOf(relativeName) ?: return@withContext null
        runCatching { decodeSampled(Uri.fromFile(file), maxPx) }.getOrNull()
    }

    private fun decodeSampled(uri: Uri, maxPx: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        var sample = 1
        while (options.outWidth / (sample * 2) >= maxPx && options.outHeight / (sample * 2) >= maxPx) {
            sample *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        }
    }

    companion object {
        private const val TAG = "ImageStore"
        private const val DIR_ENTRIES = "entries"
        private const val DIR_CAMERA = "camera"
        private const val MAX_DIMENSION = 1600
        private const val JPEG_QUALITY = 85
    }
}
