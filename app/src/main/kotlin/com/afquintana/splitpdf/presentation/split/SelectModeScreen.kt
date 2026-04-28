package com.afquintana.splitpdf.presentation.split

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afquintana.splitpdf.R
import com.afquintana.splitpdf.core.ui.SplitBlue
import com.afquintana.splitpdf.domain.model.PdfPagePreview
import com.afquintana.splitpdf.domain.model.SplitMode

@Composable
fun SelectModeScreen(
    state: SplitUiState,
    onBack: () -> Unit,
    onModeChange: (SplitMode) -> Unit,
    onPageClick: (Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onJoinChange: (Boolean) -> Unit,
    onRangeTextChange: (String) -> Unit,
    onFixedPageSizeChange: (String) -> Unit,
    onSplit: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.content_description_back),
                    )
                }
                Text(
                    text = stringResource(R.string.screen_select_mode_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Spacer(Modifier.height(2.dp))
            PdfHeader(state)
            Spacer(Modifier.height(14.dp))
            ModeTabs(
                selectedMode = state.mode,
                onModeChange = onModeChange,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            Spacer(Modifier.height(12.dp))
            when (state.mode) {
                SplitMode.Pages -> PagesMode(
                    state = state,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 18.dp),
                    onPageClick = onPageClick,
                    onSelectAll = onSelectAll,
                )

                SplitMode.Range -> RangeMode(
                    rangeText = state.rangeText,
                    pageCount = state.selectedPdf?.pageCount ?: 0,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 18.dp),
                    onRangeTextChange = onRangeTextChange,
                )

                SplitMode.Fixed -> FixedMode(
                    fixedPageSize = state.fixedPageSize,
                    pageCount = state.selectedPdf?.pageCount ?: 0,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 18.dp),
                    onFixedPageSizeChange = onFixedPageSizeChange,
                )
            }
            if (state.mode != SplitMode.Fixed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.join_pdf_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                        )
                        Text(
                            text = stringResource(R.string.join_pdf_description),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                        )
                    }
                    Switch(
                        checked = state.joinSelectedPages,
                        onCheckedChange = onJoinChange,
                    )
                }
            }
            Button(
                onClick = onSplit,
                enabled = !state.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 8.dp, end = 18.dp, bottom = 10.dp)
                    .height(45.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SplitBlue),
                shape = RoundedCornerShape(28.dp),
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.split_pdf_button),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
            state.error?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun PdfHeader(state: SplitUiState) {
    val pdf = state.selectedPdf ?: return
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
            )
            Column(Modifier.padding(start = 16.dp)) {
                Text(
                    text = pdf.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                )
                Text(
                    text = stringResource(R.string.pdf_pages_count, pdf.pageCount),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun ModeTabs(
    selectedMode: SplitMode,
    onModeChange: (SplitMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SplitMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Button(
                onClick = { onModeChange(mode) },
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) SplitBlue else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Text(
                    text = mode.localizedName(),
                    fontSize = 16.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PagesMode(
    state: SplitUiState,
    modifier: Modifier = Modifier,
    onPageClick: (Int) -> Unit,
    onSelectAll: (Boolean) -> Unit,
) {
    Column(modifier = modifier) {
        val allSelected = state.previews.isNotEmpty() && state.previews.all { it.selected }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.select_all_pages), fontSize = 15.sp)
            Checkbox(
                checked = allSelected,
                onCheckedChange = { onSelectAll(it) },
            )
        }
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.previews, key = { it.pageNumber }) { preview ->
                PageThumbnail(
                    preview = preview,
                    onClick = { onPageClick(preview.pageNumber) },
                )
            }
        }
    }
}

@Composable
private fun PageThumbnail(
    preview: PdfPagePreview,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clickable(onClick = onClick)
                .border(
                    width = if (preview.selected) 3.dp else 1.dp,
                    color = if (preview.selected) SplitBlue else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(4.dp),
                ),
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Image(
                bitmap = preview.thumbnail.asImageBitmap(),
                contentDescription = stringResource(
                    R.string.content_description_page,
                    preview.pageNumber,
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            )
        }
        Text(
            text = preview.pageNumber.toString(),
            modifier = Modifier.padding(top = 4.dp),
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun RangeMode(
    rangeText: String,
    pageCount: Int,
    modifier: Modifier = Modifier,
    onRangeTextChange: (String) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.range_mode_help, pageCount),
            fontSize = 18.sp,
            lineHeight = 23.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = rangeText,
            onValueChange = onRangeTextChange,
            label = { Text(stringResource(R.string.range_label)) },
            placeholder = { Text(stringResource(R.string.range_placeholder)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun FixedMode(
    fixedPageSize: String,
    pageCount: Int,
    modifier: Modifier = Modifier,
    onFixedPageSizeChange: (String) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.fixed_mode_help, pageCount),
            fontSize = 18.sp,
            lineHeight = 23.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = fixedPageSize,
            onValueChange = onFixedPageSizeChange,
            label = { Text(stringResource(R.string.fixed_pages_per_file_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun SplitMode.localizedName(): String = when (this) {
    SplitMode.Pages -> stringResource(R.string.mode_pages)
    SplitMode.Range -> stringResource(R.string.mode_range)
    SplitMode.Fixed -> stringResource(R.string.mode_fixed)
}
