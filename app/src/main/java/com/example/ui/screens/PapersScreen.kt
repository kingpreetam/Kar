package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.curriculum.ModelPaperSlot
import com.example.data.curriculum.StudyContentBank
import com.example.data.local.LocalDocumentEntity
import com.example.data.model.QuestionPaper
import com.example.data.model.UiState
import com.example.ui.components.AwaitingUploadPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.OfflineReadyPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedSourcePill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SslcViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PapersScreen(
    viewModel: SslcViewModel,
    initialSubTab: Int = 0,
    onOpenPdfViewer: (LocalDocumentEntity) -> Unit,
    onStartLbaPracticeTest: (subjectId: String) -> Unit,
    onAdminUploadPrefill: (category: String, subjectId: String, year: Int, modelNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(initialSubTab.coerceIn(0, 2)) }
    LaunchedEffect(initialSubTab) {
        selectedSubTab = initialSubTab.coerceIn(0, 2)
    }

    var selectedSubjectId by remember { mutableStateOf("all") }
    var selectedYear by remember { mutableIntStateOf(0) } // 0 = All years
    var detailSheetContent by remember { mutableStateOf<Pair<String, String>?>(null) }

    // SAF PDF import dialog state (zero storage permissions!)
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var importTitle by remember { mutableStateOf("") }
    var importYear by remember { mutableIntStateOf(2027) }
    var importCategory by remember { mutableStateOf("model") }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            importCategory = when (selectedSubTab) {
                0 -> "model"
                1 -> "previous_year"
                else -> "lba"
            }
            importYear = if (selectedYear in 2017..2027) selectedYear else if (selectedSubTab == 1) 2026 else 2027
            val subLabel = if (selectedSubjectId == "all") "SSLC" else KarnatakaSyllabusData.subjectById(selectedSubjectId).shortName
            importTitle = "$subLabel ${if (selectedSubTab == 0) "Model Paper" else if (selectedSubTab == 1) "Question Paper" else "LBA Paper"} $importYear"
        }
    }

    val papersState by viewModel.papersState.collectAsStateWithLifecycle()
    val papers by viewModel.papers.collectAsStateWithLifecycle()
    val studyMaterials by viewModel.studyMaterials.collectAsStateWithLifecycle()
    val localDocs by viewModel.localDocuments.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val langConfig by viewModel.languageConfig.collectAsStateWithLifecycle()

    val enabledSubjects = remember(langConfig) {
        val allowed = langConfig.enabledSubjectIds.toSet()
        KarnatakaSyllabusData.allSubjects.filter { it.id in allowed }
            .ifEmpty { KarnatakaSyllabusData.allSubjects }
    }

    val tabLabels = listOf("24 Model", "Previous Year", "LBA Papers")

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
                Text(
                    text = "Question Papers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = { safLauncher.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("import_local_pdf_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import PDF", style = MaterialTheme.typography.labelLarge)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSubTab == idx,
                        onClick = { selectedSubTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabLabels.size),
                        modifier = Modifier.testTag("papers_tab_$idx")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Subject Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSubjectId == "all",
                        onClick = { selectedSubjectId = "all" },
                        label = { Text("All Subjects") }
                    )
                }
                items(enabledSubjects, key = { it.id }) { sub ->
                    FilterChip(
                        selected = selectedSubjectId == sub.id,
                        onClick = { selectedSubjectId = sub.id },
                        label = { Text(sub.shortName) }
                    )
                }
            }

            // Year Filter Chips for Previous Year Papers (2026 down to 2017)
            if (selectedSubTab == 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedYear == 0,
                            onClick = { selectedYear = 0 },
                            label = { Text("All Years") }
                        )
                    }
                    items(KarnatakaSyllabusData.previousExamYears) { yr ->
                        FilterChip(
                            selected = selectedYear == yr,
                            onClick = { selectedYear = yr },
                            label = { Text(yr.toString()) }
                        )
                    }
                }
            }
        }

        if (papersState is UiState.Loading && papers.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HonestNoticeBanner(text = stringResource(R.string.official_paper_notice))
            }

            when (selectedSubTab) {
                0 -> {
                    // ALL 24 MODEL QUESTION PAPERS
                    val modelPapers = papers.filter { it.category == "model" }
                    val slots = KarnatakaSyllabusData.all24ModelPaperSlots.filter {
                        selectedSubjectId == "all" || it.subjectId == selectedSubjectId
                    }
                    item {
                        SectionHeader(
                            title = "All 24 Official Model Paper Slots",
                            subtitle = "${modelPapers.size} of 24 uploaded for SSLC 2027"
                        )
                    }
                    items(slots, key = { it.slotNumber }) { slot ->
                        val matched = modelPapers.firstOrNull {
                            it.modelNumber.toInt() == slot.slotNumber ||
                                (it.subjectId == slot.subjectId && it.modelNumber.toInt() == slot.paperIndexInSubject)
                        }
                        if (matched != null) {
                            UploadedPaperCard(
                                paper = matched,
                                badgePrefix = "Model #${slot.slotNumber}",
                                localDoc = localDocs.firstOrNull { it.docId == "paper_${matched.id}" },
                                progress = downloadProgress[matched.id],
                                bookmarked = bookmarks.any { it.itemType == "paper" && it.itemId == matched.id },
                                onToggleBookmark = {
                                    viewModel.toggleBookmark("paper", matched.id, matched.subjectId, matched.title, "Model Paper ${matched.examYear}")
                                },
                                onDownload = { viewModel.downloadPaperPdf(matched) },
                                onOpenLocal = onOpenPdfViewer,
                                onPrint = { doc ->
                                    val file = viewModel.pdfStorage.resolveConfinedFile(doc.localFileName)
                                    viewModel.pdfStorage.printPdf(context, file, doc.title)
                                        .onFailure { viewModel.postMessage(it.message ?: "Print failed.") }
                                },
                                onShare = { doc ->
                                    val file = viewModel.pdfStorage.resolveConfinedFile(doc.localFileName)
                                    viewModel.pdfStorage.sharePdf(context, file, doc.title)
                                        .onFailure { viewModel.postMessage(it.message ?: "Share failed.") }
                                },
                                onShowAnswerKey = {
                                    if (!matched.answerKeyText.isNullOrBlank()) {
                                        detailSheetContent = "Answer Key — ${matched.title}" to matched.answerKeyText
                                    } else if (!matched.answerKeyUrl.isNullOrBlank() && matched.answerKeyUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(matched.answerKeyUrl)))
                                    }
                                },
                                onShowSolution = {
                                    if (!matched.solutionText.isNullOrBlank()) {
                                        detailSheetContent = "Detailed Solutions — ${matched.title}" to matched.solutionText
                                    } else if (!matched.solutionUrl.isNullOrBlank() && matched.solutionUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(matched.solutionUrl)))
                                    }
                                }
                            )
                        } else {
                            EmptyModelSlotCard(
                                slot = slot,
                                isAdmin = isAdmin,
                                onAdminUpload = {
                                    onAdminUploadPrefill("model", slot.subjectId, 2027, slot.slotNumber)
                                }
                            )
                        }
                    }

                    // Show any extra uploaded model papers outside slots 1..24
                    val matchedIds = slots.mapNotNull { slot ->
                        modelPapers.firstOrNull {
                            it.modelNumber.toInt() == slot.slotNumber ||
                                (it.subjectId == slot.subjectId && it.modelNumber.toInt() == slot.paperIndexInSubject)
                        }?.id
                    }.toSet()
                    val extraModels = modelPapers.filter {
                        it.id !in matchedIds && (selectedSubjectId == "all" || it.subjectId == selectedSubjectId)
                    }
                    items(extraModels, key = { it.id }) { extra ->
                        UploadedPaperCard(
                            paper = extra,
                            badgePrefix = "Model ${extra.examYear}",
                            localDoc = localDocs.firstOrNull { it.docId == "paper_${extra.id}" },
                            progress = downloadProgress[extra.id],
                            bookmarked = bookmarks.any { it.itemType == "paper" && it.itemId == extra.id },
                            onToggleBookmark = { viewModel.toggleBookmark("paper", extra.id, extra.subjectId, extra.title, "Model Paper") },
                            onDownload = { viewModel.downloadPaperPdf(extra) },
                            onOpenLocal = onOpenPdfViewer,
                            onPrint = { doc -> viewModel.pdfStorage.printPdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                            onShare = { doc -> viewModel.pdfStorage.sharePdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                            onShowAnswerKey = {
                                extra.answerKeyText?.let { detailSheetContent = "Answer Key — ${extra.title}" to it }
                            },
                            onShowSolution = {
                                extra.solutionText?.let { detailSheetContent = "Solutions — ${extra.title}" to it }
                            }
                        )
                    }
                }

                1 -> {
                    // PREVIOUS YEAR QUESTION PAPERS (2017 - 2026)
                    val pyqs = papers.filter {
                        it.category == "previous_year" &&
                            (selectedSubjectId == "all" || it.subjectId == selectedSubjectId) &&
                            (selectedYear == 0 || it.examYear.toInt() == selectedYear)
                    }
                    val importedPyqs = localDocs.filter {
                        it.category == "previous_year" && it.sourceLabel == "user_imported" &&
                            (selectedSubjectId == "all" || it.subjectId == selectedSubjectId) &&
                            (selectedYear == 0 || it.examYear == selectedYear)
                    }
                    item {
                        SectionHeader(
                            title = if (selectedYear == 0) "Previous Year Papers (2017–2026)" else "SSLC $selectedYear Papers",
                            subtitle = "${pyqs.size} cloud uploaded • ${importedPyqs.size} imported offline"
                        )
                    }
                    if (pyqs.isEmpty() && importedPyqs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.PictureAsPdf,
                                title = "No Uploaded Papers for This Filter Yet",
                                message = "Authentic Karnataka SSLC board papers (2017–2026) appear once uploaded via the Admin Panel or imported from your device. No fake papers or empty download buttons are displayed.",
                                action = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(onClick = { safLauncher.launch(arrayOf("application/pdf")) }) {
                                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Import PDF")
                                        }
                                        if (isAdmin) {
                                            Button(onClick = {
                                                onAdminUploadPrefill(
                                                    "previous_year",
                                                    if (selectedSubjectId == "all") "mathematics" else selectedSubjectId,
                                                    if (selectedYear in 2017..2026) selectedYear else 2026,
                                                    0
                                                )
                                            }) {
                                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Upload Paper")
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        items(pyqs, key = { it.id }) { paper ->
                            UploadedPaperCard(
                                paper = paper,
                                badgePrefix = "${paper.examYear} PYQ",
                                localDoc = localDocs.firstOrNull { it.docId == "paper_${paper.id}" },
                                progress = downloadProgress[paper.id],
                                bookmarked = bookmarks.any { it.itemType == "paper" && it.itemId == paper.id },
                                onToggleBookmark = { viewModel.toggleBookmark("paper", paper.id, paper.subjectId, paper.title, "${paper.examYear} Previous Year") },
                                onDownload = { viewModel.downloadPaperPdf(paper) },
                                onOpenLocal = onOpenPdfViewer,
                                onPrint = { doc -> viewModel.pdfStorage.printPdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                                onShare = { doc -> viewModel.pdfStorage.sharePdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                                onShowAnswerKey = {
                                    if (!paper.answerKeyText.isNullOrBlank()) {
                                        detailSheetContent = "Answer Key — ${paper.title}" to paper.answerKeyText
                                    } else if (!paper.answerKeyUrl.isNullOrBlank() && paper.answerKeyUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paper.answerKeyUrl)))
                                    }
                                },
                                onShowSolution = {
                                    if (!paper.solutionText.isNullOrBlank()) {
                                        detailSheetContent = "Detailed Solutions — ${paper.title}" to paper.solutionText
                                    } else if (!paper.solutionUrl.isNullOrBlank() && paper.solutionUrl.startsWith("https://")) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paper.solutionUrl)))
                                    }
                                }
                            )
                        }
                        items(importedPyqs, key = { it.docId }) { doc ->
                            ImportedDocQuickCard(
                                doc = doc,
                                onOpen = { onOpenPdfViewer(doc) },
                                onPrint = { viewModel.pdfStorage.printPdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                                onShare = { viewModel.pdfStorage.sharePdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) }
                            )
                        }
                    }
                }

                2 -> {
                    // LBA (LESSON-BASED ASSESSMENT) PAPERS & PRACTICE
                    val lbaPapers = papers.filter {
                        it.category == "lba" && (selectedSubjectId == "all" || it.subjectId == selectedSubjectId)
                    }
                    val cloudLbaQs = studyMaterials.filter {
                        it.materialType == "lba_question" && (selectedSubjectId == "all" || it.subjectId == selectedSubjectId)
                    }
                    val curatedLbaQs = StudyContentBank.curatedItems.filter {
                        it.materialType == "lba_question" && (selectedSubjectId == "all" || it.subjectId == selectedSubjectId)
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Practice LBA Test Simulator",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Timed lesson-based checkpoint quiz with instant evaluation & explanations.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = { onStartLbaPracticeTest(selectedSubjectId) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("start_lba_test_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Uploaded LBA Question Papers",
                            subtitle = "${lbaPapers.size} PDF paper(s) available",
                            trailing = if (isAdmin) {
                                {
                                    TextButton(onClick = {
                                        onAdminUploadPrefill(
                                            "lba",
                                            if (selectedSubjectId == "all") "mathematics" else selectedSubjectId,
                                            2027,
                                            0
                                        )
                                    }) {
                                        Text("+ Upload LBA")
                                    }
                                }
                            } else null
                        )
                    }

                    if (lbaPapers.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.PictureAsPdf,
                                title = "No LBA PDFs Uploaded Yet",
                                message = "Use 'Import PDF' to read your school/board LBA PDF offline, or upload official LBA papers from the Admin Panel."
                            )
                        }
                    } else {
                        items(lbaPapers, key = { it.id }) { paper ->
                            UploadedPaperCard(
                                paper = paper,
                                badgePrefix = paper.chapterName ?: "LBA ${paper.examYear}",
                                localDoc = localDocs.firstOrNull { it.docId == "paper_${paper.id}" },
                                progress = downloadProgress[paper.id],
                                bookmarked = bookmarks.any { it.itemType == "paper" && it.itemId == paper.id },
                                onToggleBookmark = { viewModel.toggleBookmark("paper", paper.id, paper.subjectId, paper.title, "LBA Paper") },
                                onDownload = { viewModel.downloadPaperPdf(paper) },
                                onOpenLocal = onOpenPdfViewer,
                                onPrint = { doc -> viewModel.pdfStorage.printPdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                                onShare = { doc -> viewModel.pdfStorage.sharePdf(context, viewModel.pdfStorage.resolveConfinedFile(doc.localFileName), doc.title) },
                                onShowAnswerKey = {
                                    paper.answerKeyText?.let { detailSheetContent = "LBA Answer Key — ${paper.title}" to it }
                                },
                                onShowSolution = {
                                    paper.solutionText?.let { detailSheetContent = "LBA Solutions — ${paper.title}" to it }
                                }
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Chapter-wise LBA Practice Questions",
                            subtitle = stringResource(R.string.practice_disclaimer)
                        )
                    }

                    items(cloudLbaQs, key = { "clba_${it.id}" }) { mat ->
                        LbaQuestionCard(
                            id = mat.id,
                            subjectId = mat.subjectId,
                            title = mat.title,
                            question = mat.content,
                            answer = mat.answer ?: "Refer to textbook notes.",
                            marks = mat.marks.toInt(),
                            bookmarked = bookmarks.any { it.itemType == "question" && it.itemId == mat.id },
                            onToggleBookmark = { viewModel.toggleBookmark("question", mat.id, mat.subjectId, mat.title, mat.chapterName) }
                        )
                    }

                    items(curatedLbaQs, key = { it.id }) { q ->
                        LbaQuestionCard(
                            id = q.id,
                            subjectId = q.subjectId,
                            title = q.title,
                            question = q.content,
                            answer = q.answer,
                            marks = q.marks,
                            bookmarked = bookmarks.any { it.itemType == "question" && it.itemId == q.id },
                            onToggleBookmark = { viewModel.toggleBookmark("question", q.id, q.subjectId, q.title, "LBA • ${q.marks}M") }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    // Answer Key / Detailed Solutions Dialog
    detailSheetContent?.let { (heading, body) ->
        AlertDialog(
            onDismissRequest = { detailSheetContent = null },
            title = { Text(heading, style = MaterialTheme.typography.titleLarge) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    item { Text(body, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailSheetContent = null }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    // Import Local PDF Confirmation Dialog
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Save PDF for Offline Reading") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "The selected PDF will be securely copied into app storage for offline viewing, printing, sharing, and page-resume.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importTitle,
                        onValueChange = { importTitle = it },
                        label = { Text("Document Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val chosenSubject = if (selectedSubjectId == "all") "mathematics" else selectedSubjectId
                    viewModel.importLocalPdf(
                        uri = uri,
                        title = importTitle,
                        category = importCategory,
                        subjectId = chosenSubject,
                        examYear = importYear,
                        onImported = { doc -> onOpenPdfViewer(doc) }
                    )
                    pendingImportUri = null
                }) {
                    Text("Save & Open")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun EmptyModelSlotCard(
    slot: ModelPaperSlot,
    isAdmin: Boolean,
    onAdminUpload: () -> Unit
) {
    val subject = KarnatakaSyllabusData.subjectById(slot.subjectId)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "Slot #${slot.slotNumber} / 24 • ${subject.shortName}",
                    containerColor = subject.accentColor.copy(alpha = 0.12f),
                    contentColor = subject.accentColor
                )
                AwaitingUploadPill()
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${subject.name} — Model Paper ${slot.paperIndexInSubject}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Exam Year: ${slot.examYear} • Code ${subject.code} • Official KSEAB paper not uploaded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isAdmin) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAdminUpload,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("admin_upload_slot_${slot.slotNumber}")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Official PDF")
                }
            }
        }
    }
}

@Composable
private fun UploadedPaperCard(
    paper: QuestionPaper,
    badgePrefix: String,
    localDoc: LocalDocumentEntity?,
    progress: Float?,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onDownload: () -> Unit,
    onOpenLocal: (LocalDocumentEntity) -> Unit,
    onPrint: (LocalDocumentEntity) -> Unit,
    onShare: (LocalDocumentEntity) -> Unit,
    onShowAnswerKey: () -> Unit,
    onShowSolution: () -> Unit
) {
    val subject = KarnatakaSyllabusData.subjectById(paper.subjectId)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paper_card_${paper.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(badgePrefix, subject.accentColor.copy(alpha = 0.12f), subject.accentColor)
                    VerifiedSourcePill(paper.sourceLabel)
                    if (localDoc != null) OfflineReadyPill()
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = stringResource(R.string.bookmark_cd),
                        tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = paper.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${subject.name} • Year ${paper.examYear}" +
                    (if (paper.pageCount > 0) " • ${paper.pageCount} pages" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (progress != null) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Downloading PDF… ${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (localDoc != null) {
                    Button(
                        onClick = { onOpenLocal(localDoc) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open PDF")
                    }
                    IconButton(onClick = { onPrint(localDoc) }) {
                        Icon(Icons.Filled.Print, contentDescription = "Print PDF")
                    }
                    IconButton(onClick = { onShare(localDoc) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share PDF")
                    }
                } else if (paper.hasRemotePdf()) {
                    Button(
                        onClick = onDownload,
                        enabled = progress == null,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download PDF")
                    }
                }
            }

            if (paper.hasAnswerKey() || paper.hasSolution()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (paper.hasAnswerKey()) {
                        OutlinedButton(
                            onClick = onShowAnswerKey,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Answer Key", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (paper.hasSolution()) {
                        OutlinedButton(
                            onClick = onShowSolution,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Solutions", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportedDocQuickCard(
    doc: LocalDocumentEntity,
    onOpen: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        onClick = onOpen,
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
                    VerifiedSourcePill(doc.sourceLabel)
                    OfflineReadyPill()
                }
                Spacer(Modifier.height(6.dp))
                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Year ${doc.examYear} • ${doc.pageCount} pages • Resume p.${doc.lastReadPage + 1}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPrint) { Icon(Icons.Filled.Print, contentDescription = "Print PDF") }
            IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share PDF") }
        }
    }
}

@Composable
private fun LbaQuestionCard(
    id: String,
    subjectId: String,
    title: String,
    question: String,
    answer: String,
    marks: Int,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val sub = KarnatakaSyllabusData.subjectById(subjectId)
    Card(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lba_q_$id")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(sub.shortName, sub.accentColor.copy(alpha = 0.12f), sub.accentColor)
                    if (marks > 0) {
                        StatusPill("${marks}M", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = stringResource(R.string.bookmark_cd),
                        tint = if (bookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(question, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (expanded) "Hide Answer ▲" else "Show Answer ▼",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.primary
            )
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = answer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
