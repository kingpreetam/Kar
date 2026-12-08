package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.local.LocalDocumentEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfflineReadyPill
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedSourcePill
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatShortDate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SslcViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    viewModel: SslcViewModel,
    onOpenPdf: (LocalDocumentEntity) -> Unit,
    onOpenSubject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Offline PDFs, 1=Recent, 2=Bookmarks
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var importTitle by remember { mutableStateOf("") }
    var docToDelete by remember { mutableStateOf<LocalDocumentEntity?>(null) }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            importTitle = "SSLC Study PDF ${formatShortDate(System.currentTimeMillis())}"
        }
    }

    val localDocs by viewModel.localDocuments.collectAsStateWithLifecycle()
    val recentDocs by viewModel.recentDocuments.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library & Offline", style = MaterialTheme.typography.headlineMedium)
                OutlinedButton(
                    onClick = { safLauncher.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("downloads_import_pdf_btn")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Import PDF")
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "PDFs (${localDocs.size})",
                    "Recent (${recentDocs.size})",
                    "Saved (${bookmarks.size})"
                ).forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        modifier = Modifier.testTag("downloads_tab_$idx")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (localDocs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.DownloadDone,
                                title = "No Offline PDFs Yet",
                                message = "Download uploaded papers, import your own official KSEAB PDF, or export the Mathematics Formula Book PDF for instant offline reading.",
                                action = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(onClick = { safLauncher.launch(arrayOf("application/pdf")) }) {
                                            Text("Import PDF")
                                        }
                                        Button(onClick = { viewModel.exportMathFormulaBookPdf(onOpenPdf) }) {
                                            Text("Export Formulas")
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        items(localDocs, key = { it.docId }) { doc ->
                            OfflineDocCard(
                                doc = doc,
                                showResumeBadge = doc.lastReadPage > 0,
                                onOpen = { onOpenPdf(doc) },
                                onPrint = {
                                    val f = viewModel.pdfStorage.resolveConfinedFile(doc.localFileName)
                                    viewModel.pdfStorage.printPdf(context, f, doc.title)
                                        .onFailure { viewModel.postMessage(it.message ?: "Print error.") }
                                },
                                onShare = {
                                    val f = viewModel.pdfStorage.resolveConfinedFile(doc.localFileName)
                                    viewModel.pdfStorage.sharePdf(context, f, doc.title)
                                        .onFailure { viewModel.postMessage(it.message ?: "Share error.") }
                                },
                                onDelete = { docToDelete = doc }
                            )
                        }
                    }
                }

                1 -> {
                    if (recentDocs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.History,
                                title = "No Recently Opened Documents",
                                message = "Any PDF you open automatically saves your last read page so you can resume right where you left off."
                            )
                        }
                    } else {
                        items(recentDocs, key = { "rec_${it.docId}" }) { doc ->
                            OfflineDocCard(
                                doc = doc,
                                showResumeBadge = true,
                                onOpen = { onOpenPdf(doc) },
                                onPrint = {
                                    viewModel.pdfStorage.printPdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title)
                                },
                                onShare = {
                                    viewModel.pdfStorage.sharePdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title)
                                },
                                onDelete = { docToDelete = doc }
                            )
                        }
                    }
                }

                2 -> {
                    if (bookmarks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Bookmarks,
                                title = "No Bookmarks Saved",
                                message = "Tap the bookmark icon on any important question, formula, chapter note, or question paper to keep it handy for last-minute revision."
                            )
                        }
                    } else {
                        items(bookmarks, key = { it.id }) { bm ->
                            val sub = KarnatakaSyllabusData.subjectById(bm.subjectId)
                            Card(
                                onClick = { onOpenSubject(bm.subjectId) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(bm.itemType.replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                            StatusPill(sub.shortName, sub.accentColor.copy(alpha = 0.12f), sub.accentColor)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = bm.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!bm.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = bm.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        viewModel.toggleBookmark(bm.itemType, bm.itemId, bm.subjectId, bm.title, bm.subtitle)
                                    }) {
                                        Icon(
                                            imageVector = Icons.Filled.BookmarkRemove,
                                            contentDescription = "Remove bookmark",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Import PDF Offline") },
            text = {
                OutlinedTextField(
                    value = importTitle,
                    onValueChange = { importTitle = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importLocalPdf(uri, importTitle, "imported", "mathematics", 2027, onOpenPdf)
                    pendingImportUri = null
                }) { Text("Save & Read") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    docToDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { docToDelete = null },
            title = { Text("Delete Offline PDF?") },
            text = { Text("Remove '${doc.title}' from this device's offline storage?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteLocalDocument(doc)
                    docToDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { docToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun OfflineDocCard(
    doc: LocalDocumentEntity,
    showResumeBadge: Boolean,
    onOpen: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val sub = KarnatakaSyllabusData.subjectById(doc.subjectId)
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_doc_${doc.docId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerifiedSourcePill(doc.sourceLabel)
                OfflineReadyPill()
                StatusPill(sub.shortName, sub.accentColor.copy(alpha = 0.12f), sub.accentColor)
            }
            Spacer(Modifier.height(8.dp))
            Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = "${doc.pageCount.coerceAtLeast(1)} pages • ${formatFileSize(doc.fileSizeBytes)} • ${if (showResumeBadge) "Resume p.${doc.lastReadPage + 1}" else formatShortDate(doc.downloadedAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (showResumeBadge && doc.lastReadPage > 0) "Continue p.${doc.lastReadPage + 1}" else "Read PDF")
                }
                Row {
                    IconButton(onClick = onPrint) { Icon(Icons.Filled.Print, contentDescription = "Print PDF") }
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share PDF") }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete PDF", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/**
 * Built-in Native Android PdfRenderer Viewer with pinch-to-zoom, page scrubber, night-read contrast,
 * PrintManager integration, FileProvider sharing, and automatic last-page persistence.
 * Never shows interstitial ads between PDF pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    doc: LocalDocumentEntity,
    viewModel: SslcViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val density = LocalDensity.current
    val file = remember(doc.localFileName) { viewModel.pdfStorage.resolveConfinedFile(doc.localFileName) }

    var pageCount by remember { mutableIntStateOf(doc.pageCount.coerceAtLeast(0)) }
    var currentPage by remember { mutableIntStateOf(doc.lastReadPage.coerceAtLeast(0)) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var nightInvert by remember { mutableStateOf(false) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 3f)
        scale = nextScale
        offset = if (nextScale <= 1.02f) Offset.Zero else offset + panChange
    }

    // Invert color filter for eye-friendly night reading
    val invertFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedBitmap?.recycle()
            renderedBitmap = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (pageCount > 0) "Page ${currentPage + 1} of $pageCount" else "Opening PDF…",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_viewer_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                actions = {
                    IconButton(onClick = { nightInvert = !nightInvert }) {
                        Icon(
                            imageVector = if (nightInvert) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "Toggle reading contrast"
                        )
                    }
                    IconButton(onClick = {
                        viewModel.pdfStorage.printPdf(context, file, doc.title)
                            .onFailure { viewModel.postMessage(it.message ?: "Print failed.") }
                    }) {
                        Icon(Icons.Filled.Print, contentDescription = "Print PDF")
                    }
                    IconButton(onClick = {
                        viewModel.pdfStorage.sharePdf(context, file, doc.title)
                            .onFailure { viewModel.postMessage(it.message ?: "Share failed.") }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share PDF")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    if (pageCount > 1) {
                        Slider(
                            value = currentPage.toFloat(),
                            onValueChange = {
                                currentPage = it.toInt().coerceIn(0, pageCount - 1)
                                scale = 1f
                                offset = Offset.Zero
                            },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                            steps = (pageCount - 2).coerceAtLeast(0)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            IconButton(
                                onClick = {
                                    if (currentPage > 0) {
                                        currentPage--
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                                },
                                enabled = currentPage > 0
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page")
                            }
                            IconButton(
                                onClick = {
                                    if (currentPage < pageCount - 1) {
                                        currentPage++
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                                },
                                enabled = currentPage < pageCount - 1
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page")
                            }
                        }
                        Text(
                            text = "${(scale * 100).toInt()}%",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row {
                            IconButton(onClick = {
                                scale = (scale - 0.35f).coerceAtLeast(1f)
                                if (scale <= 1.02f) offset = Offset.Zero
                            }) {
                                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
                            }
                            IconButton(onClick = { scale = (scale + 0.35f).coerceAtMost(3f) }) {
                                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (nightInvert) Color(0xFF0E1117) else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val targetPxWidth = with(density) { maxWidth.toPx().toInt().coerceIn(720, 2048) }

            LaunchedEffect(file, currentPage, targetPxWidth) {
                isRendering = true
                errorText = null
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        require(file.exists() && file.length() > 0L) { "PDF file was removed from device storage." }
                        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                val total = renderer.pageCount
                                require(total > 0) { "PDF contains no pages." }
                                val safeIdx = currentPage.coerceIn(0, total - 1)
                                renderer.openPage(safeIdx).use { page ->
                                    val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                                    val w = targetPxWidth
                                    val h = (w * ratio).toInt().coerceIn(200, 3200)
                                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                    Canvas(bmp).drawColor(AndroidColor.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    Triple(bmp, total, safeIdx)
                                }
                            }
                        }
                    }
                }
                isRendering = false
                res.onSuccess { (bmp, total, safeIdx) ->
                    val old = renderedBitmap
                    renderedBitmap = bmp
                    old?.recycle()
                    pageCount = total
                    if (currentPage != safeIdx) currentPage = safeIdx
                    viewModel.updateLastReadPage(doc.docId, safeIdx, total)
                }.onFailure { err ->
                    errorText = err.message ?: "Unable to render PDF page."
                }
            }

            when {
                errorText != null -> {
                    EmptyStateCard(
                        icon = Icons.Filled.PictureAsPdf,
                        title = "Unable to Open PDF",
                        message = errorText ?: "",
                        modifier = Modifier.padding(24.dp),
                        action = { Button(onClick = onBack) { Text("Go Back") } }
                    )
                }
                isRendering && renderedBitmap == null -> {
                    CircularProgressIndicator()
                }
                renderedBitmap != null -> {
                    Image(
                        bitmap = renderedBitmap!!.asImageBitmap(),
                        contentDescription = "PDF page ${currentPage + 1} of $pageCount",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (nightInvert) invertFilter else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                            .transformable(state = transformState)
                    )
                }
            }
        }
    }
}
