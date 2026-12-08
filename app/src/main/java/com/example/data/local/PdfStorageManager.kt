package com.example.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

class PdfStorageManager(context: Context) {
    private val appContext = context.applicationContext
    private val baseDir: File = File(appContext.filesDir, "secure_pdfs").apply {
        if (!exists()) mkdirs()
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun sanitizeFileName(rawName: String): String {
        val cleaned = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .take(96)
            .ifBlank { "document_${System.currentTimeMillis()}" }
        return if (cleaned.endsWith(".pdf", ignoreCase = true)) cleaned else "$cleaned.pdf"
    }

    /**
     * Resolves a filename strictly inside filesDir/secure_pdfs/ preventing path traversal.
     */
    fun resolveConfinedFile(fileName: String): File {
        val safeName = sanitizeFileName(File(fileName).name)
        val candidate = File(baseDir, safeName)
        val canonicalBase = baseDir.canonicalPath
        val canonicalTarget = candidate.canonicalPath
        require(canonicalTarget.startsWith(canonicalBase + File.separator)) {
            "Invalid file path outside secure PDF directory"
        }
        return candidate
    }

    fun fileExists(fileName: String): Boolean = runCatching {
        val f = resolveConfinedFile(fileName)
        f.exists() && f.isFile && f.length() > 0L
    }.getOrDefault(false)

    fun deleteFile(fileName: String): Boolean = runCatching {
        resolveConfinedFile(fileName).delete()
    }.getOrDefault(false)

    /**
     * Validates remote PDF URL to restrict strictly to HTTPS and block loopback/private/link-local hosts.
     */
    fun validateSafeHttpsUrl(url: String): Result<URI> = runCatching {
        val trimmed = url.trim()
        require(trimmed.startsWith("https://", ignoreCase = true)) {
            "Only secure HTTPS PDF links are allowed."
        }
        val uri = URI(trimmed)
        val host = uri.host?.lowercase() ?: throw IllegalArgumentException("URL must contain a valid host.")
        require(host != "localhost" && !host.endsWith(".local")) {
            "Local network hosts are not allowed."
        }
        val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull()
        addresses?.forEach { addr ->
            require(
                !addr.isAnyLocalAddress &&
                    !addr.isLoopbackAddress &&
                    !addr.isLinkLocalAddress &&
                    !addr.isSiteLocalAddress
            ) {
                "Private or internal network addresses are blocked."
            }
        }
        uri
    }

    /**
     * Downloads a remote HTTPS PDF into private app storage with streaming progress and PDF signature verification.
     */
    suspend fun downloadHttpsPdf(
        url: String,
        targetFileName: String,
        onProgress: (Float) -> Unit = {}
    ): Result<Pair<File, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = validateSafeHttpsUrl(url).getOrThrow()
            val destination = resolveConfinedFile(targetFileName)
            val tempFile = resolveConfinedFile("tmp_${System.currentTimeMillis()}_${targetFileName}")

            val request = Request.Builder()
                .url(uri.toString())
                .header("Accept", "application/pdf,*/*")
                .build()

            httpClient.newCall(request).execute().use { response ->
                require(response.isSuccessful) {
                    "Download failed with HTTP ${response.code}. Verify the PDF link is publicly accessible."
                }
                val body = response.body ?: throw IllegalStateException("Empty download response.")
                val totalBytes = body.contentLength()
                val maxAllowedBytes = 50L * 1024L * 1024L // 50 MB safety cap
                require(totalBytes <= maxAllowedBytes) { "PDF exceeds maximum 50 MB limit." }

                var copied = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var read = input.read(buffer)
                        while (read >= 0) {
                            copied += read
                            if (copied > maxAllowedBytes) {
                                throw IllegalStateException("PDF exceeds maximum 50 MB limit.")
                            }
                            output.write(buffer, 0, read)
                            if (totalBytes > 0L) {
                                onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                            read = input.read(buffer)
                        }
                    }
                }
            }

            require(hasPdfHeader(tempFile)) {
                tempFile.delete()
                "The link did not return a valid PDF document."
            }

            if (destination.exists()) destination.delete()
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }
            val pageCount = countPdfPages(destination)
            onProgress(1f)
            destination to pageCount
        }
    }

    /**
     * Imports a user/admin-picked PDF via zero-permission Storage Access Framework URI.
     */
    suspend fun importFromSafUri(
        sourceUri: Uri,
        targetFileName: String
    ): Result<Pair<File, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val destination = resolveConfinedFile(targetFileName)
            val tempFile = resolveConfinedFile("import_${System.currentTimeMillis()}.pdf")
            val maxAllowedBytes = 50L * 1024L * 1024L

            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var copied = 0L
                    var read = input.read(buffer)
                    while (read >= 0) {
                        copied += read
                        require(copied <= maxAllowedBytes) { "Selected PDF exceeds 50 MB limit." }
                        output.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
            } ?: throw IllegalStateException("Unable to read selected file.")

            require(hasPdfHeader(tempFile)) {
                tempFile.delete()
                "Selected file is not a valid PDF document."
            }

            if (destination.exists()) destination.delete()
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }
            val pageCount = countPdfPages(destination)
            destination to pageCount
        }
    }

    /**
     * Generates a clean, real offline PDF sheet for original Study Reference notes or Math Formulas.
     * Clearly labeled as Study Reference (never mimics official KSEAB exam papers).
     */
    suspend fun exportStudyReferencePdf(
        fileName: String,
        headerTitle: String,
        subtitle: String,
        sections: List<Pair<String, List<String>>>
    ): Result<Pair<File, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val destination = resolveConfinedFile(fileName)
            val pdf = PdfDocument()
            val pageWidth = 595 // A4 points
            val pageHeight = 842
            val margin = 42f
            val contentWidth = pageWidth - (margin * 2)

            val headerBgPaint = Paint().apply { color = Color.parseColor("#0F3D91") }
            val accentPaint = Paint().apply { color = Color.parseColor("#F5B82E") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#DCE9FF")
                textSize = 10.5f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#0F3D91")
                textSize = 13.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1A2742")
                textSize = 10.5f
                isAntiAlias = true
            }
            val footerPaint = Paint().apply {
                color = Color.parseColor("#64748B")
                textSize = 8.5f
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CBD7EA")
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas

            fun drawHeader(firstPage: Boolean) {
                if (firstPage) {
                    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBgPaint)
                    canvas.drawRect(0f, 92f, pageWidth.toFloat(), 96f, accentPaint)
                    canvas.drawText(headerTitle.take(60), margin, 42f, titlePaint)
                    canvas.drawText(subtitle.take(90), margin, 62f, subPaint)
                    canvas.drawText(
                        "Karnataka SSLC Master 2027 • Original Study Reference (English Medium)",
                        margin,
                        80f,
                        subPaint
                    )
                } else {
                    canvas.drawText(headerTitle.take(70), margin, 32f, footerPaint)
                    canvas.drawLine(margin, 38f, pageWidth - margin, 38f, dividerPaint)
                }
            }

            fun drawFooter(num: Int) {
                canvas.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, dividerPaint)
                canvas.drawText(
                    "Study Reference — Not an Official KSEAB Exam Paper",
                    margin,
                    pageHeight - 20f,
                    footerPaint
                )
                canvas.drawText("Page $num", pageWidth - margin - 40f, pageHeight - 20f, footerPaint)
            }

            fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
                val words = text.replace("\t", "  ").split(" ")
                val lines = mutableListOf<String>()
                var current = ""
                for (w in words) {
                    val candidate = if (current.isEmpty()) w else "$current $w"
                    if (paint.measureText(candidate) <= maxWidth) {
                        current = candidate
                    } else {
                        if (current.isNotEmpty()) lines.add(current)
                        current = w
                    }
                }
                if (current.isNotEmpty()) lines.add(current)
                return lines.ifEmpty { listOf("") }
            }

            drawHeader(true)
            var y = 122f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 50f) {
                    drawFooter(pageNum)
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    drawHeader(false)
                    y = 60f
                }
            }

            for ((secTitle, items) in sections) {
                ensureSpace(34f)
                canvas.drawText(secTitle, margin, y, sectionPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 16f

                for (item in items) {
                    val paragraphs = item.split("\n")
                    for (p in paragraphs) {
                        val wrapped = wrapText(p, bodyPaint, contentWidth - 10f)
                        for (line in wrapped) {
                            ensureSpace(16f)
                            canvas.drawText(line, margin + 6f, y, bodyPaint)
                            y += 15f
                        }
                    }
                    y += 5f
                }
                y += 10f
            }

            drawFooter(pageNum)
            pdf.finishPage(page)

            FileOutputStream(destination).use { out ->
                pdf.writeTo(out)
            }
            pdf.close()
            destination to pageNum
        }
    }

    fun countPdfPages(file: File): Int = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }
    }.getOrDefault(0)

    private fun hasPdfHeader(file: File): Boolean = runCatching {
        if (!file.exists() || file.length() < 5L) return false
        val header = ByteArray(5)
        FileInputStream(file).use { it.read(header) }
        String(header, Charsets.US_ASCII) == "%PDF-"
    }.getOrDefault(false)

    fun sharePdf(activityContext: Context, file: File, title: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            activityContext,
            "${activityContext.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activityContext.startActivity(Intent.createChooser(intent, "Share PDF"))
    }

    fun printPdf(activityContext: Context, file: File, jobTitle: String): Result<Unit> = runCatching {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(countPdfPages(file).coerceAtLeast(1))
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                    } else {
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    }
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Failed to print PDF")
                }
            }
        }
        printManager.print(jobTitle, adapter, null)
    }
}
