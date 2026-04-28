package com.afquintana.splitpdf.presentation.split

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afquintana.splitpdf.R
import com.afquintana.splitpdf.core.analytics.AppAnalytics
import com.afquintana.splitpdf.core.file.OutputFolderStore
import com.afquintana.splitpdf.core.ui.StringProvider
import com.afquintana.splitpdf.domain.model.PdfPagePreview
import com.afquintana.splitpdf.domain.model.SelectedPdf
import com.afquintana.splitpdf.domain.model.SplitMode
import com.afquintana.splitpdf.domain.model.SplitOutput
import com.afquintana.splitpdf.domain.model.SplitRequest
import com.afquintana.splitpdf.domain.usecase.ReadPdfUseCase
import com.afquintana.splitpdf.domain.usecase.RenderPdfPreviewsUseCase
import com.afquintana.splitpdf.domain.usecase.SavePdfUseCase
import com.afquintana.splitpdf.domain.usecase.SplitPdfUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SplitPdfViewModel @Inject constructor(
    private val readPdf: ReadPdfUseCase,
    private val renderPreviews: RenderPdfPreviewsUseCase,
    private val splitPdf: SplitPdfUseCase,
    private val savePdf: SavePdfUseCase,
    private val analytics: AppAnalytics,
    private val strings: StringProvider,
    private val outputFolderStore: OutputFolderStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SplitUiState())
    val uiState: StateFlow<SplitUiState> = _uiState

    private var pendingSplit: PendingSplit? = null

    fun onPdfPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching {
                _uiState.update { it.copy(isBusy = true, error = null) }
                val pdf = readPdf(uri)
                val previews = renderPreviews(pdf)
                analytics.logEvent("pdf_selected", mapOf("pages" to pdf.pageCount.toString()))
                _uiState.update {
                    it.copy(
                        screen = SplitScreen.SelectMode,
                        selectedPdf = pdf,
                        previews = previews,
                        isBusy = false,
                    )
                }
            }.onFailure(::showError)
        }
    }

    fun goHome() {
        _uiState.value = SplitUiState()
    }

    fun goToModeSelection() {
        _uiState.update { it.copy(screen = SplitScreen.SelectMode) }
    }

    fun setMode(mode: SplitMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun togglePage(pageNumber: Int) {
        _uiState.update { state ->
            state.copy(
                previews = state.previews.map { preview ->
                    if (preview.pageNumber == pageNumber) {
                        preview.copy(selected = !preview.selected)
                    } else {
                        preview
                    }
                },
            )
        }
    }

    fun setAllPagesSelected(selected: Boolean) {
        _uiState.update { state ->
            state.copy(previews = state.previews.map { it.copy(selected = selected) })
        }
    }

    fun setJoinSelectedPages(join: Boolean) {
        _uiState.update { it.copy(joinSelectedPages = join) }
    }

    fun setRangeText(value: String) {
        _uiState.update { it.copy(rangeText = value) }
    }

    fun setFixedPageSize(value: String) {
        _uiState.update { it.copy(fixedPageSize = value.filter(Char::isDigit)) }
    }

    fun requestOutputFolder() {
        val state = _uiState.value
        val pdf = state.selectedPdf ?: return
        val request = state.toSplitRequest() ?: run {
            _uiState.update { it.copy(error = strings.get(R.string.error_invalid_split_selection)) }
            return
        }
        pendingSplit = PendingSplit(pdf, request)
        _uiState.update {
            it.copy(
                outputFolderPickerRequest = it.outputFolderPickerRequest + 1,
                initialOutputFolder = outputFolderStore.getLastFolder(),
                error = null,
            )
        }
    }

    fun onOutputFolderPicked(folderUri: Uri?) {
        val pending = pendingSplit ?: return
        if (folderUri == null) {
            pendingSplit = null
            return
        }
        outputFolderStore.saveLastFolder(folderUri)
        pendingSplit = null
        viewModelScope.launch {
            runCatching {
                _uiState.update { it.copy(isBusy = true, error = null) }
                val outputs = splitPdf(pending.pdf, pending.request, folderUri)
                check(outputs.isNotEmpty()) { strings.get(R.string.error_empty_split_output) }
                analytics.logEvent(
                    "pdf_split",
                    mapOf(
                        "mode" to _uiState.value.mode.name,
                        "files" to outputs.size.toString(),
                    ),
                )
                _uiState.update {
                    it.copy(
                        screen = SplitScreen.Result,
                        outputs = outputs,
                        selectedOutputIndex = 0,
                        isBusy = false,
                    )
                }
            }.onFailure(::showError)
        }
    }

    fun selectOutput(index: Int) {
        _uiState.update { state ->
            state.copy(selectedOutputIndex = index.coerceIn(0, state.outputs.lastIndex))
        }
    }

    fun saveOutput(output: SplitOutput) {
        viewModelScope.launch {
            runCatching {
                _uiState.update { it.copy(isBusy = true, message = null) }
                savePdf(output)
                analytics.logEvent("pdf_saved")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = strings.get(R.string.message_pdf_saved, output.displayName),
                    )
                }
            }.onFailure(::showError)
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    private fun showError(throwable: Throwable) {
        analytics.recordException(throwable)
        _uiState.update {
            it.copy(
                isBusy = false,
                error = strings.get(R.string.error_generic_pdf_processing),
            )
        }
    }
}

data class SplitUiState(
    val screen: SplitScreen = SplitScreen.Home,
    val selectedPdf: SelectedPdf? = null,
    val previews: List<PdfPagePreview> = emptyList(),
    val mode: SplitMode = SplitMode.Pages,
    val joinSelectedPages: Boolean = false,
    val rangeText: String = "",
    val fixedPageSize: String = "1",
    val outputs: List<SplitOutput> = emptyList(),
    val selectedOutputIndex: Int = 0,
    val outputFolderPickerRequest: Long = 0L,
    val initialOutputFolder: Uri? = null,
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

private data class PendingSplit(
    val pdf: SelectedPdf,
    val request: SplitRequest,
)

enum class SplitScreen {
    Home,
    SelectMode,
    Result,
}

private fun SplitUiState.toSplitRequest(): SplitRequest? = when (mode) {
    SplitMode.Pages -> {
        val pages = previews.filter { it.selected }.map { it.pageNumber }
        if (pages.isEmpty()) null else SplitRequest.Pages(pages, joinSelectedPages)
    }

    SplitMode.Range -> {
        val ranges = rangeText.parseRanges()
        if (ranges.isEmpty()) null else SplitRequest.Range(ranges, joinSelectedPages)
    }

    SplitMode.Fixed -> {
        val pagesPerFile = fixedPageSize.toIntOrNull() ?: return null
        SplitRequest.Fixed(pagesPerFile.coerceAtLeast(1))
    }
}

private fun String.parseRanges(): List<IntRange> =
    split(',')
        .mapNotNull { part ->
            val value = part.trim()
            when {
                value.isBlank() -> null
                "-" in value -> {
                    val start = value.substringBefore('-').trim().toIntOrNull()
                    val end = value.substringAfter('-').trim().toIntOrNull()
                    if (start != null && end != null && start <= end) start..end else null
                }

                else -> value.toIntOrNull()?.let { it..it }
            }
        }
