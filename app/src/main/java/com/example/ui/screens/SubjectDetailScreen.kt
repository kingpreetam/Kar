package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.UnityAdsManager
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.curriculum.StudyContentBank
import com.example.data.local.LocalDocumentEntity
import com.example.data.model.MaterialType
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.SslcViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subjectId: String,
    initialFilter: String,
    viewModel: SslcViewModel,
    onBack: () -> Unit,
    onOpenPdf: (LocalDocumentEntity) -> Unit,
    onStartSubjectPractice: (subjectId: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val activity = context as? Activity
    var currentSubjectId by remember(subjectId) { mutableStateOf(subjectId) }
    var selectedType by remember(initialFilter) { mutableStateOf(initialFilter) }
    var selectedChapterId by remember(subjectId) { mutableStateOf("all") }

    val subject = remember(currentSubjectId) { KarnatakaSyllabusData.subjectById(currentSubjectId) }
    val cloudMaterials by viewModel.studyMaterials.collectAsStateWithLifecycle()
    val chapterProgress by viewModel.chapterProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val langConfig by viewModel.languageConfig.collectAsStateWithLifecycle()

    val enabledSubjects = remember(langConfig) {
        val allowed = langConfig.enabledSubjectIds.toSet()
        KarnatakaSyllabusData.allSubjects.filter { it.id in allowed }
            .ifEmpty { KarnatakaSyllabusData.allSubjects }
    }

    DisposableEffect(Unit) {
        viewModel.startStudySessionTimer()
        onDispose { }
    }

    val typeFilters = remember {
        listOf("all" to "All") + MaterialType.entries.map { it.wireValue to it.label }
    }

    val curated = remember(currentSubjectId, selectedType, selectedChapterId) {
        StudyContentBank.curatedItems.filter { item ->
            item.subjectId == currentSubjectId &&
                (selectedChapterId == "all" || item.chapterId == selectedChapterId) &&
                (selectedType == "all" || item.materialType == selectedType)
        }
    }
    val cloud = remember(cloudMaterials, currentSubjectId, selectedType, selectedChapterId) {
        cloudMaterials.filter { mat ->
            mat.subjectId == currentSubjectId &&
                (selectedChapterId == "all" || mat.chapterId == selectedChapterId) &&
                (selectedType == "all" || mat.materialType == selectedType)
        }
    }
    val visibleChapters = remember(subject, selectedChapterId) {
        if (selectedChapterId == "all") subject.chapters
        else subject.chapters.filter { it.id == selectedChapterId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(subject.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Code ${subject.code} • ${subject.maxMarks} Marks • English Medium",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subject_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.exportSubjectNotesPdf(currentSubjectId, onOpenPdf) },
                        modifier = Modifier.testTag("export_subject_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export revision notes PDF")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Switch Subject Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(enabledSubjects, key = { it.id }) { sub ->
                        FilterChip(
                            selected = sub.id == currentSubjectId,
                            onClick = {
                                currentSubjectId = sub.id
                                selectedChapterId = "all"
                            },
                            label = { Text(sub.shortName) }
                        )
                    }
                }
            }

            // Material Type Filters (Notes, 1/2/3/4-Mark, MCQ, Fill Blanks, True/False, Textbook Solutions, Important)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(typeFilters, key = { it.first }) { (wire, label) ->
                        FilterChip(
                            selected = selectedType == wire,
                            onClick = { selectedType = wire },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Chapter Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedChapterId == "all",
                            onClick = { selectedChapterId = "all" },
                            label = { Text("All ${subject.chapters.size} Chapters") }
                        )
                    }
                    items(subject.chapters, key = { it.id }) { ch ->
                        FilterChip(
                            selected = selectedChapterId == ch.id,
                            onClick = { selectedChapterId = ch.id },
                            label = { Text("Ch ${ch.number}: ${ch.title.take(18)}") }
                        )
                    }
                }
            }

            item {
                HonestNoticeBanner(text = "${stringResource(R.string.practice_disclaimer)}. Tap PDF icon above to save a printable offline revision guide.")
            }

            // Action Strip: Practice Test + Complete Study Session (responsible interstitial trigger)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onStartSubjectPractice(currentSubjectId) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Practice MCQs")
                    }
                    OutlinedButton(
                        onClick = {
                            if (viewModel.isStudySessionEligibleForInterstitial()) {
                                UnityAdsManager.showInterstitialAfterCompletion(activity) {
                                    viewModel.postMessage("Great job completing your ${subject.shortName} study session!")
                                    onBack()
                                }
                            } else {
                                viewModel.postMessage("Study session saved. Keep revising!")
                                onBack()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finish_study_session_button")
                    ) {
                        Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Finish Session")
                    }
                }
            }

            // Syllabus Chapter Summary Cards (shown on "all" or "note")
            if (selectedType == "all" || selectedType == "note") {
                items(visibleChapters, key = { it.id }) { ch ->
                    val isDone = chapterProgress.any { it.chapterId == ch.id && it.completed }
                    var expanded by remember(ch.id) { mutableStateOf(selectedChapterId == ch.id) }
                    Card(
                        onClick = { expanded = !expanded },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (isDone) EmeraldSuccess.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chapter_card_${ch.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleChapterCompleted(subject.id, ch.id) },
                                    modifier = Modifier.testTag("toggle_chapter_${ch.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = "Mark chapter revised",
                                        tint = if (isDone) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ch ${ch.number} • ${ch.unit} • ~${ch.weightageMarks} Marks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subject.accentColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = ch.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                            Text(
                                text = ch.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                            )
                            if (expanded) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Key Revision Points",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        ch.keyPoints.forEach { pt ->
                                            Text(
                                                text = "• $pt",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Admin-Uploaded Cloud Study Materials
            if (cloud.isNotEmpty()) {
                item {
                    Text(
                        text = "Administrator Uploaded Materials (${cloud.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(cloud, key = { "cloud_${it.id}" }) { mat ->
                    StudyQuestionCard(
                        itemId = mat.id,
                        itemType = if (mat.materialType == "note") "note" else "question",
                        subjectId = mat.subjectId,
                        typeLabel = MaterialType.fromWire(mat.materialType).label,
                        chapterLabel = mat.chapterName,
                        title = mat.title,
                        content = mat.content,
                        answer = mat.answer,
                        marks = mat.marks.toInt(),
                        bookmarked = bookmarks.any { it.itemId == mat.id },
                        onToggleBookmark = {
                            viewModel.toggleBookmark(
                                if (mat.materialType == "note") "note" else "question",
                                mat.id,
                                mat.subjectId,
                                mat.title,
                                mat.chapterName
                            )
                        }
                    )
                }
            }

            // Built-in Curated Study Questions / Notes
            if (curated.isNotEmpty()) {
                item {
                    Text(
                        text = "Study Questions & Practice (${curated.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(curated, key = { it.id }) { q ->
                    val chTitle = KarnatakaSyllabusData.chapterById(q.chapterId)?.title ?: subject.shortName
                    StudyQuestionCard(
                        itemId = q.id,
                        itemType = if (q.materialType == "note") "note" else "question",
                        subjectId = q.subjectId,
                        typeLabel = MaterialType.fromWire(q.materialType).label,
                        chapterLabel = chTitle,
                        title = q.title,
                        content = q.content,
                        answer = q.answer,
                        marks = q.marks,
                        bookmarked = bookmarks.any { it.itemId == q.id },
                        onToggleBookmark = {
                            viewModel.toggleBookmark(
                                if (q.materialType == "note") "note" else "question",
                                q.id,
                                q.subjectId,
                                q.title,
                                "$chTitle • ${q.marks}M"
                            )
                        }
                    )
                }
            }

            // MCQs directly visible when filtering by MCQ
            if (selectedType == "mcq") {
                val mcqs = StudyContentBank.mcqBank.filter {
                    it.subjectId == currentSubjectId &&
                        it.pool != "bonus" &&
                        (selectedChapterId == "all" || it.chapterId == selectedChapterId)
                }
                items(mcqs, key = { it.id }) { mcq ->
                    val chTitle = KarnatakaSyllabusData.chapterById(mcq.chapterId)?.title ?: subject.shortName
                    val optsText = mcq.options.mapIndexed { i, o -> "${'A' + i}) $o" }.joinToString("\n")
                    StudyQuestionCard(
                        itemId = mcq.id,
                        itemType = "question",
                        subjectId = mcq.subjectId,
                        typeLabel = "MCQ",
                        chapterLabel = chTitle,
                        title = "Multiple Choice Question",
                        content = "${mcq.question}\n\n$optsText",
                        answer = "Correct: ${'A' + mcq.correctIndex}) ${mcq.options[mcq.correctIndex]}\n${mcq.explanation}",
                        marks = 1,
                        bookmarked = bookmarks.any { it.itemId == mcq.id },
                        onToggleBookmark = {
                            viewModel.toggleBookmark("question", mcq.id, mcq.subjectId, mcq.question.take(80), "MCQ • $chTitle")
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StudyQuestionCard(
    itemId: String,
    itemType: String,
    subjectId: String,
    typeLabel: String,
    chapterLabel: String,
    title: String,
    content: String,
    answer: String?,
    marks: Int,
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit
) {
    var showAnswer by remember { mutableStateOf(itemType == "note") }
    Card(
        onClick = { if (!answer.isNullOrBlank()) showAnswer = !showAnswer },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("study_item_$itemId")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(typeLabel, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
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
            Text(
                text = "$chapterLabel • $title",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(text = content, style = MaterialTheme.typography.bodyMedium)
            if (!answer.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (showAnswer) "Hide Solution ▲" else "Reveal Solution ▼",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (showAnswer) {
                    Spacer(Modifier.height(6.dp))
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
}
