package app.pdfextractor.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import app.pdfextractor.R
import java.io.File
import java.io.IOException

/** Teilen / Speichern des Debug-Protokolls. */
object LogTools {

    fun share(ctx: Context, f: File): Intent {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, f.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, ctx.getString(R.string.log_share_title)
        )
    }

    /** Kopiert das Protokoll in den Ausgabeordner (gewählter Ordner, sonst Eingabeordner, sonst Standard). */
    fun saveToOutput(ctx: Context, f: File, outTree: Uri?, sourceDir: File?): String {
        val canFiles = Paths.hasAllFilesAccess()
        var dir: File? = null
        var tree: Uri? = null
        if (outTree != null) {
            val r = Paths.resolveTreeDir(outTree)
            if (r != null && canFiles) dir = r else tree = outTree
        } else {
            dir = sourceDir ?: Paths.fallbackDir()
        }
        if (dir != null) {
            if (!canFiles) throw IOException(ctx.getString(R.string.err_no_all_files))
            dir.mkdirs()
            var dest = File(dir, f.name)
            var n = 1
            while (dest.exists()) { dest = File(dir, f.nameWithoutExtension + " ($n).txt"); n++ }
            f.copyTo(dest)
            return dest.absolutePath
        }
        val doc = DocumentFile.fromTreeUri(ctx, tree!!) ?: throw IOException(ctx.getString(R.string.err_output_unavailable))
        val created = doc.createFile("text/plain", f.nameWithoutExtension)
            ?: throw IOException(ctx.getString(R.string.err_output_create))
        ctx.contentResolver.openOutputStream(created.uri, "w")?.use { o -> f.inputStream().use { it.copyTo(o) } }
        return (doc.name ?: "…") + "/" + (created.name ?: f.name)
    }
}
