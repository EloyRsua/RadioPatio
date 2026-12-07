package com.example.radiopatio.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object CloudinaryHelper {
    private const val CLOUD_NAME = "llzrrwz6"
    private const val UPLOAD_PRESET = "radioPatio"

    suspend fun subirUri(context: Context, uri: Uri, carpeta: String): String =
        withContext(Dispatchers.IO) {
            val textoUri = uri.toString()
            if (textoUri.startsWith("http://") || textoUri.startsWith("https://")) {
                return@withContext textoUri
            }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo leer la imagen")

            val boundary = "----${UUID.randomUUID()}"
            val url = URL("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "multipart/form-data;boundary=$boundary")
            }

            try {
                DataOutputStream(conn.outputStream).use { out ->
                    out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"upload_preset\"\r\n\r\n$UPLOAD_PRESET\r\n")
                    out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"folder\"\r\n\r\n$carpeta\r\n")
                    out.writeBytes("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"foto.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n")
                    out.write(bytes)
                    out.writeBytes("\r\n--$boundary--\r\n")
                    out.flush()
                }

                val respuesta = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(respuesta).optString("secure_url")
            } finally {
                conn.disconnect()
            }
        }
}