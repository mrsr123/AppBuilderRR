package com.appbuilderrr.app.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ProjectExporter {

    /**
     * Exports the complete Kotlin Native Android project as a .zip archive directly
     * into the device's Downloads/AppBuilderRR/ folder so it's visible in File Manager.
     */
    suspend fun exportProjectZipToDownloads(
        context: Context,
        appName: String,
        files: Map<String, String>
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val slug = appName.trim()
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .ifEmpty { "MyNativeApp" }
            val fileName = "${slug}_KotlinNative_${System.currentTimeMillis() / 1000}.zip"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/AppBuilderRR"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Downloads ফোল্ডারে ফাইল তৈরি করা যায়নি।"))

                resolver.openOutputStream(uri)?.use { out ->
                    writeZip(out, files)
                } ?: return@withContext Result.failure(IllegalStateException("Output stream খোলা যায়নি।"))

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                Result.success("Downloads/AppBuilderRR/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "AppBuilderRR"
                )
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val outFile = File(downloadsDir, fileName)
                FileOutputStream(outFile).use { out ->
                    writeZip(out, files)
                }
                Result.success(outFile.absolutePath)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeZip(outputStream: java.io.OutputStream, files: Map<String, String>) {
        ZipOutputStream(outputStream).use { zos ->
            for ((path, content) in files) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }
}
