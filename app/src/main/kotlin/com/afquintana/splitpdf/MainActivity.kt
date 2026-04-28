package com.afquintana.splitpdf

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.afquintana.splitpdf.core.ui.SplitPdfTheme
import com.afquintana.splitpdf.domain.model.SplitOutput
import com.afquintana.splitpdf.presentation.home.HomeScreen
import com.afquintana.splitpdf.presentation.result.ResultScreen
import com.afquintana.splitpdf.presentation.split.SelectModeScreen
import com.afquintana.splitpdf.presentation.split.SplitPdfViewModel
import com.afquintana.splitpdf.presentation.split.SplitScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: SplitPdfViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SplitPdfTheme {
                SplitPdfApp(
                    viewModel = viewModel,
                    onShare = ::sharePdfs,
                    onView = ::viewPdf,
                )
            }
        }
    }

    private fun sharePdfs(outputs: List<SplitOutput>) {
        val uris = outputs.map { it.toContentUri() }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "application/pdf"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(intent, getString(R.string.share_pdf_chooser_title)))
    }

    private fun viewPdf(output: SplitOutput) {
        val uri = output.toContentUri()
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.view_pdf_chooser_title)))
    }

    private fun SplitOutput.toContentUri(): Uri =
        FileProvider.getUriForFile(
            this@MainActivity,
            "$packageName.fileprovider",
            file,
        )
}

@Composable
private fun SplitPdfApp(
    viewModel: SplitPdfViewModel,
    onShare: (List<SplitOutput>) -> Unit,
    onView: (SplitOutput) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        viewModel.onPdfPicked(uri)
    }
    val outputFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri?.let {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, flags)
            }
        }
        viewModel.onOutputFolderPicked(uri)
    }

    LaunchedEffect(state.outputFolderPickerRequest) {
        if (state.outputFolderPickerRequest > 0) {
            outputFolderPicker.launch(state.initialOutputFolder)
        }
    }

    LaunchedEffect(state.message, state.error) {
        if (state.message != null || state.error != null) {
            kotlinx.coroutines.delay(3200)
            viewModel.clearMessage()
        }
    }

    when (state.screen) {
        SplitScreen.Home -> HomeScreen(
            isBusy = state.isBusy,
            message = state.message,
            error = state.error,
            onPickPdf = { picker.launch(arrayOf("application/pdf")) },
        )

        SplitScreen.SelectMode -> SelectModeScreen(
            state = state,
            onBack = viewModel::goHome,
            onModeChange = viewModel::setMode,
            onPageClick = viewModel::togglePage,
            onSelectAll = viewModel::setAllPagesSelected,
            onJoinChange = viewModel::setJoinSelectedPages,
            onRangeTextChange = viewModel::setRangeText,
            onFixedPageSizeChange = viewModel::setFixedPageSize,
            onSplit = viewModel::requestOutputFolder,
        )

        SplitScreen.Result -> ResultScreen(
            state = state,
            onBack = viewModel::goToModeSelection,
            onHome = viewModel::goHome,
            onShare = onShare,
            onView = onView,
        )
    }
}
