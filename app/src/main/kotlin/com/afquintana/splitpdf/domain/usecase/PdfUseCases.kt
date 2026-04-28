package com.afquintana.splitpdf.domain.usecase

import android.net.Uri
import com.afquintana.splitpdf.domain.model.SelectedPdf
import com.afquintana.splitpdf.domain.model.SplitOutput
import com.afquintana.splitpdf.domain.model.SplitRequest
import com.afquintana.splitpdf.domain.repository.PdfRepository
import javax.inject.Inject

class ReadPdfUseCase @Inject constructor(
    private val repository: PdfRepository,
) {
    suspend operator fun invoke(uri: Uri) = repository.readPdf(uri)
}

class RenderPdfPreviewsUseCase @Inject constructor(
    private val repository: PdfRepository,
) {
    suspend operator fun invoke(pdf: SelectedPdf) = repository.renderPreviews(pdf)
}

class SplitPdfUseCase @Inject constructor(
    private val repository: PdfRepository,
) {
    suspend operator fun invoke(
        pdf: SelectedPdf,
        request: SplitRequest,
        outputFolder: Uri,
    ): List<SplitOutput> = repository.split(pdf, request, outputFolder)
}

class SavePdfUseCase @Inject constructor(
    private val repository: PdfRepository,
) {
    suspend operator fun invoke(output: SplitOutput): Uri = repository.saveToDocuments(output)
}
