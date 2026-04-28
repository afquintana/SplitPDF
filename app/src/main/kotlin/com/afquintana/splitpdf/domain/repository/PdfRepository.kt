package com.afquintana.splitpdf.domain.repository

import android.net.Uri
import com.afquintana.splitpdf.domain.model.PdfPagePreview
import com.afquintana.splitpdf.domain.model.SelectedPdf
import com.afquintana.splitpdf.domain.model.SplitOutput
import com.afquintana.splitpdf.domain.model.SplitRequest

interface PdfRepository {
    suspend fun readPdf(uri: Uri): SelectedPdf
    suspend fun renderPreviews(pdf: SelectedPdf): List<PdfPagePreview>
    suspend fun split(pdf: SelectedPdf, request: SplitRequest, outputFolder: Uri): List<SplitOutput>
    suspend fun saveToDocuments(output: SplitOutput): Uri
}
