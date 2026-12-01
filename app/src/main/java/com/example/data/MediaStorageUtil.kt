package com.example.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

object MediaStorageUtil {
    fun copyUriToInternalStorage(context: Context, uri: Uri, prefix: String = "img"): String? {
        return try {
            val dir = File(context.filesDir, "uploads").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(dir, "${prefix}_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
