package com.atanpa.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

object Exporter {

    fun savePng(context: Context, bitmap: Bitmap, baseName: String): Uri? {
        val fileName = safeName(baseName) + "_" + System.currentTimeMillis() + ".png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/ATAN PA"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        } catch (t: Throwable) {
            return null
        }

        val written = try {
            resolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            } ?: false
        } catch (t: Throwable) {
            false
        }
        if (!written) return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val done = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            } catch (_: Throwable) {
                // The image is already written.
            }
        }
        return uri
    }

    fun sharePng(context: Context, bitmap: Bitmap, baseName: String): Boolean {
        return try {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val file = File(dir, safeName(baseName) + ".png")
            file.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
            val uri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, null))
            true
        } catch (t: Throwable) {
            false
        }
    }

    private fun safeName(name: String): String {
        val trimmed = name.trim().ifEmpty { "ATANPA" }
        return trimmed.replace(Regex("[^A-Za-z0-9._-]"), "_").take(40)
    }
}
