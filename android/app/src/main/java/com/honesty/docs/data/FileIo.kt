package com.honesty.docs.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Writing files out: the share sheet and "Save to Files". */
object FileIo {
    /** The MIME type of an export format. */
    fun mime(format: String): String = when (format) {
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "pdf" -> "application/pdf"
        "odt" -> "application/vnd.oasis.opendocument.text"
        "md" -> "text/markdown"
        "html" -> "text/html"
        "rtf" -> "application/rtf"
        "json" -> "application/json"
        else -> "text/plain"
    }

    /** Put the bytes in the app's cache and hand them to Android's share sheet. */
    fun share(context: Context, name: String, format: String, bytes: ByteArray) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, safeName(name))
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime(format)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share “$name”"))
    }

    /** Keep the file in the app's own files directory and open it with whatever can show it. */
    fun openIn(context: Context, name: String, format: String, bytes: ByteArray): Boolean = runCatching {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, safeName(name))
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime(format))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(view, "Open “$name”"))
        true
    }.getOrDefault(false)

    /** The URI a "Save to Files" picker should write to, given the session's suggested name. */
    fun suggestedName(session: Session, format: String): String {
        val base = session.state.value.ref.fileName.substringBeforeLast('.')
            .ifBlank { session.state.value.document.title.ifBlank { "Untitled" } }
            .replace(Regex("[/\\\\:*?\"<>|]"), "-")
        val ext = when (format) {
            "docx" -> "docx"
            "pdf" -> "pdf"
            "odt" -> "odt"
            "md" -> "md"
            "html" -> "html"
            "rtf" -> "rtf"
            else -> "txt"
        }
        return "$base.$ext"
    }

    private fun safeName(name: String): String = name.replace(Regex("[/\\\\:*?\"<>|]"), "-").ifBlank { "document" }
}
