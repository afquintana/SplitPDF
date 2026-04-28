package com.afquintana.splitpdf.data.pdf

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.afquintana.splitpdf.domain.model.PdfPagePreview
import com.afquintana.splitpdf.domain.model.SelectedPdf
import com.afquintana.splitpdf.domain.model.SplitOutput
import com.afquintana.splitpdf.domain.model.SplitRequest
import com.afquintana.splitpdf.domain.repository.PdfRepository
import com.tom_roush.pdfbox.pdmodel.PDDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class AndroidPdfRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PdfRepository {

    private val resolver: ContentResolver = context.contentResolver

    override suspend fun readPdf(uri: Uri): SelectedPdf = withContext(Dispatchers.IO) {
        val pageCount = resolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
        } ?: error("No se pudo abrir el PDF")

        SelectedPdf(
            uri = uri,
            name = resolver.displayName(uri).orEmpty().ifBlank { "document.pdf" },
            pageCount = pageCount,
        )
    }

    override suspend fun renderPreviews(pdf: SelectedPdf): List<PdfPagePreview> =
        withContext(Dispatchers.IO) {
            resolver.openFileDescriptor(pdf.uri, "r")?.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    (0 until renderer.pageCount).map { index ->
                        renderer.openPage(index).use { page ->
                            val width = 320
                            val height = (width * page.height / page.width.toFloat()).toInt()
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            PdfPagePreview(pageNumber = index + 1, thumbnail = bitmap)
                        }
                    }
                }
            } ?: emptyList()
        }

    override suspend fun split(
        pdf: SelectedPdf,
        request: SplitRequest,
        outputFolder: Uri,
    ): List<SplitOutput> =
        withContext(Dispatchers.IO) {
            val outputDir = File(context.cacheDir, "split_outputs").apply { mkdirs() }
            val targetFolder = DocumentFile.fromTreeUri(context, outputFolder)
                ?: error("No se pudo abrir la carpeta seleccionada")
            val baseName = pdf.name.removeSuffix(".pdf").sanitizeFileName()
            val timestamp = System.currentTimeMillis()

            resolver.openInputStream(pdf.uri)?.use { input ->
                PDDocument.load(input).use { source ->
                    val groups = request.toPageGroups(pdf.pageCount)
                    groups.mapIndexed { index, pages ->
                        val fileName = buildFileName(
                            baseName = baseName,
                            pages = pages,
                            groupIndex = index,
                            groupCount = groups.size,
                        )
                        val file = File(outputDir, "${timestamp}_$fileName")
                        PDDocument().use { target ->
                            pages.forEach { pageNumber ->
                                target.importPage(source.getPage(pageNumber - 1))
                            }
                            target.save(file)
                        }
                        targetFolder.copyPdf(file, fileName)
                        SplitOutput(
                            file = file,
                            displayName = fileName,
                            pageCount = pages.size,
                        )
                    }
                }
            } ?: error("No se pudo leer el PDF seleccionado")
        }

    private fun DocumentFile.copyPdf(source: File, displayName: String) {
        findFile(displayName)?.delete()
        val document = createFile("application/pdf", displayName)
            ?: error("No se pudo crear el archivo de salida")
        resolver.openOutputStream(document.uri)?.use { output ->
            source.inputStream().use { input -> input.copyTo(output) }
        } ?: error("No se pudo guardar el archivo")
    }

    override suspend fun saveToDocuments(output: SplitOutput): Uri = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val directory = File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                "SplitPDF",
            ).apply { mkdirs() }
            val target = File(directory, output.displayName)
            output.file.copyTo(target, overwrite = true)
            return@withContext Uri.fromFile(target)
        }

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, output.displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(
                MediaStore.Downloads.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOCUMENTS}/SplitPDF",
            )
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("No se pudo crear el archivo de salida")

        resolver.openOutputStream(uri)?.use { outputStream ->
            output.file.inputStream().use { inputStream ->
                inputStream.copyTo(outputStream)
            }
        } ?: error("No se pudo guardar el archivo")

        uri
    }

    private fun SplitRequest.toPageGroups(pageCount: Int): List<List<Int>> = when (this) {
        is SplitRequest.Pages -> {
            val safePages = pages.filter { it in 1..pageCount }.distinct().sorted()
            if (joinIntoSingleFile) listOf(safePages) else safePages.map { listOf(it) }
        }

        is SplitRequest.Range -> {
            val groups = ranges.map { range ->
                range.filter { page -> page in 1..pageCount }
            }.filter { it.isNotEmpty() }
            if (joinIntoSingleFile) listOf(groups.flatten().distinct().sorted()) else groups
        }

        is SplitRequest.Fixed -> (1..pageCount)
            .chunked(pagesPerFile.coerceAtLeast(1))
    }.filter { it.isNotEmpty() }

    private fun buildFileName(
        baseName: String,
        pages: List<Int>,
        groupIndex: Int,
        groupCount: Int,
    ): String {
        val pagePart = if (pages.size == 1) {
            "page_${pages.first()}"
        } else {
            "pages_${pages.first()}-${pages.last()}"
        }
        val fallbackPart = "part_${groupIndex + 1}_of_$groupCount"
        return "${baseName}_${pagePart.ifBlank { fallbackPart }}.pdf"
    }

    private fun ContentResolver.displayName(uri: Uri): String? =
        query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }

    private fun String.sanitizeFileName(): String =
        replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').ifBlank { "split_pdf" }
}
