package com.nunziotech.koradest.feature.noipa.pdf

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.noipa.PdfPages
import com.nunziotech.koradest.feature.noipa.R
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val MinZoom = 1f
private const val MaxZoom = 5f
private const val ZoomStep = 0.5f
private const val DoubleTapZoom = 2.5f
private const val MaxRenderWidth = 2800
private const val PageRatio = 0.707f

internal data class PdfDocumentView(
    val pages: PdfPages,
    val bytes: ByteArray,
    val fileName: String,
)

@Composable
internal fun PdfViewerScreen(
    title: String,
    document: PdfDocumentView,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var zoom by rememberSaveable { mutableFloatStateOf(MinZoom) }
    val saved = stringResource(R.string.noipa_pdf_saved)
    val failed = stringResource(R.string.noipa_pdf_failed)
    val share = stringResource(R.string.noipa_pdf_share)
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { target ->
        if (target != null) {
            scope.launch {
                snackbar.showSnackbar(if (PdfActions.save(context, target, document.bytes)) saved else failed)
            }
        }
    }
    ScreenScaffold(
        title = title,
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
        actions = {
            ExpressiveIconButton(
                onClick = {
                    if (!PdfActions.print(context, document.fileName, document.bytes, document.pages.pageCount)) {
                        scope.launch { snackbar.showSnackbar(failed) }
                    }
                },
            ) { Icon(Icons.Filled.Print, contentDescription = stringResource(R.string.noipa_pdf_print)) }
            ExpressiveIconButton(onClick = { saver.launch(document.fileName) }) {
                Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.noipa_pdf_save))
            }
            ExpressiveIconButton(
                onClick = {
                    if (!PdfActions.share(context, document.fileName, document.bytes, share)) {
                        scope.launch { snackbar.showSnackbar(failed) }
                    }
                },
            ) { Icon(Icons.Filled.Share, contentDescription = share) }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            ZoomablePages(document.pages, zoom) { zoom = it.coerceIn(MinZoom, MaxZoom) }
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(Spacing.M),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shadowElevation = Spacing.Xxs,
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.Xs),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(onClick = { zoom = (zoom - ZoomStep).coerceAtLeast(MinZoom) }) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = stringResource(R.string.noipa_pdf_zoom_out))
                    }
                    Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.titleMedium)
                    FilledTonalIconButton(onClick = { zoom = (zoom + ZoomStep).coerceAtMost(MaxZoom) }) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = stringResource(R.string.noipa_pdf_zoom_in))
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomablePages(pages: PdfPages, zoom: Float, onZoom: (Float) -> Unit) {
    val horizontal = rememberScrollState()
    val vertical = rememberLazyListState()
    val current = rememberUpdatedState(zoom)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } > 1) {
                            val before = current.value
                            val after = (before * event.calculateZoom()).coerceIn(MinZoom, MaxZoom)
                            val centre = event.calculateCentroid()
                            val pan = event.calculatePan()
                            val growth = after / before - 1f
                            onZoom(after)
                            horizontal.dispatchRawDelta((horizontal.value + centre.x) * growth - pan.x)
                            vertical.dispatchRawDelta((vertical.firstVisibleItemScrollOffset + centre.y) * growth - pan.y)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onZoom(if (current.value > MinZoom) MinZoom else DoubleTapZoom) })
            },
    ) {
        val pageWidth = maxWidth * zoom
        val density = LocalDensity.current
        val renderWidth = with(density) { (maxWidth * ceil(zoom)).roundToPx() }.coerceIn(1, MaxRenderWidth)
        Box(modifier = Modifier.fillMaxSize().horizontalScroll(horizontal)) {
            LazyColumn(
                state = vertical,
                modifier = Modifier.width(pageWidth).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                items(pages.pageCount, key = { "page-$it" }) { index -> PdfPageImage(pages, index, renderWidth) }
                item(key = "footer") { Box(Modifier.fillMaxWidth().heightIn(min = Spacing.Xxl * 2)) }
            }
        }
    }
}

@Composable
private fun PdfPageImage(pages: PdfPages, index: Int, widthPx: Int) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, pages, index, widthPx) {
        value = pages.render(index, widthPx).asImageBitmap()
    }
    val description = stringResource(R.string.noipa_pdf_page, index + 1, pages.pageCount)
    val page = bitmap
    if (page == null) {
        Box(Modifier.fillMaxWidth().aspectRatio(PageRatio), contentAlignment = Alignment.Center) {
            ExpressiveLoading()
        }
    } else {
        Image(
            bitmap = page,
            contentDescription = description,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
