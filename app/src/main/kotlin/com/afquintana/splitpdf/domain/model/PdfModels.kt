package com.afquintana.splitpdf.domain.model

import android.graphics.Bitmap
import android.net.Uri
import java.io.File

data class SelectedPdf(
    val uri: Uri,
    val name: String,
    val pageCount: Int,
)

data class PdfPagePreview(
    val pageNumber: Int,
    val thumbnail: Bitmap,
    val selected: Boolean = false,
)

data class SplitOutput(
    val file: File,
    val displayName: String,
    val pageCount: Int,
)

enum class SplitMode {
    Pages,
    Range,
    Fixed,
}

sealed interface SplitRequest {
    data class Pages(
        val pages: List<Int>,
        val joinIntoSingleFile: Boolean,
    ) : SplitRequest

    data class Range(
        val ranges: List<IntRange>,
        val joinIntoSingleFile: Boolean,
    ) : SplitRequest

    data class Fixed(
        val pagesPerFile: Int,
    ) : SplitRequest
}
