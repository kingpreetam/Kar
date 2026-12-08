package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.model.AdminRecord
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.DEFAULT_EXAM_DATE_EPOCH_MILLIS
import com.example.data.model.MaterialType
import com.example.data.model.PaperCategory
import com.example.data.model.QuestionPaper
import com.example.data.model.StudyMaterial
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.VerifiedSourcePill
import com.example.ui.components.formatShortDate
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SslcViewModel

data class AdminPaperPrefill(
    val category: String,
    val subjectId: String,
    val year: Int,
    val modelNumber: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: SslcViewModel,
    prefill: AdminPaperPrefill? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val papers by viewModel.papers.collectAsStateWithLifecycle()
    val materials by viewModel.studyMaterials.collectAsStateWithLifecycle()
    val langConfig by viewModel.languageConfig.collectAsStateWithLifecycle()
    val admins by viewModel.admins.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Papers, 1=Materials, 2=Languages, 3=Admins
    var paperFilter by remember { mutableStateOf("all") }
    var materialSubjectFilter by remember { mutableStateOf("all") }

    var showPaperDialog by remember { mutableStateOf(false) }
    var editingPaper by remember { mutableStateOf<QuestionPaper?>(null) }
    var activePrefill by remember { mutableStateOf<AdminPaperPrefill?>(null) }
    var paperToDelete by remember { mutableStateOf<QuestionPaper?>(null) }

    var showMaterialDialog by remember { mutableStateOf(false) }
    var editingMaterial by remember { mutableStateOf<StudyMaterial?>(null) }
    var materialToDelete by remember { mutableStateOf<StudyMaterial?>(null) }

    var showAddAdminDialog by remember { mutableStateOf(false) }
    var adminToRevoke by remember { mutableStateOf<AdminRecord?>(null) }

    LaunchedEffect(prefill, isAdmin) {
        if (prefill != null && isAdmin) {
            selectedTab = 0
            editingPaper = null
            activePrefill = prefill
            showPaperDialog = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Admin Content Panel", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (isAdmin) "Verified Administrator • KSEAB 2027" else "Restricted Console",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (isAdmin && selectedTab in listOf(0, 1, 3)) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            0 -> {
                                editingPaper = null
                                activePrefill = null
                                showPaperDialog = true
                            }
                            1 -> {
                                editingMaterial = null
                                showMaterialDialog = true
                            }
                            3 -> showAddAdminDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("admin_fab_add")
                ) {
                    Icon(
                        imageVector = when (selectedTab) {
                            0 -> Icons.Filled.UploadFile
                            1 -> Icons.Filled.Add
                            else -> Icons.Filled.PersonAdd
                        },
                        contentDescription = when (selectedTab) {
                            0 -> "Upload question paper"
                            1 -> "Add study material"
                            else -> "Add delegated administrator"
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        if (!isAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.Lock,
                    title = "Administrator Access Restricted",
                    message = "Only verified administrators listed in the server-side security rules can publish, edit, or delete official question papers and study materials.",
                    action = {
                        Button(onClick = onBack, modifier = Modifier.height(48.dp)) {
                            Text("Return to Dashboard")
                        }
                    }
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            val tabItems = listOf(
                "Papers (${papers.size})" to Icons.Filled.Description,
                "Materials (${materials.size})" to Icons.Filled.MenuBook,
                "Languages" to Icons.Filled.Translate,
                "Admins" to Icons.Filled.AdminPanelSettings
            )
            SecondaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp
            ) {
                tabItems.forEachIndexed { index, (label, icon) ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(label) },
                        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("admin_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminPapersTab(
                    papers = papers,
                    filter = paperFilter,
                    onFilterChange = { paperFilter = it },
                    onAddClick = {
                        editingPaper = null
                        activePrefill = null
                        showPaperDialog = true
                    },
                    onEditClick = { paper ->
                        editingPaper = paper
                        activePrefill = null
                        showPaperDialog = true
                    },
                    onDeleteClick = { paperToDelete = it }
                )
                1 -> AdminMaterialsTab(
                    materials = materials,
                    subjectFilter = materialSubjectFilter,
                    onFilterChange = { materialSubjectFilter = it },
                    onAddClick = {
                        editingMaterial = null
                        showMaterialDialog = true
                    },
                    onEditClick = { mat ->
                        editingMaterial = mat
                        showMaterialDialog = true
                    },
                    onDeleteClick = { materialToDelete = it }
                )
                2 -> AdminLanguagesTab(
                    initialEnabled = langConfig.enabledSubjectIds,
                    initialFirst = langConfig.firstLanguageLabel,
                    initialSecond = langConfig.secondLanguageLabel,
                    initialThird = langConfig.thirdLanguageLabel,
                    initialExamEpoch = langConfig.examDateEpochMillis,
                    isBusy = isBusy,
                    onSave = { enabled, first, second, third, epoch ->
                        viewModel.adminSaveLanguageConfig(enabled, first, second, third, epoch)
                    }
                )
                3 -> AdminRolesTab(
                    admins = admins,
                    currentUserEmail = viewModel.currentUserEmail,
                    onAddClick = { showAddAdminDialog = true },
                    onRevokeClick = { adminToRevoke = it }
                )
            }
        }
    }

    if (showPaperDialog) {
        PaperEditorDialog(
            existing = editingPaper,
            prefill = activePrefill,
            isBusy = isBusy,
            onDismiss = { showPaperDialog = false },
            onSave = { title, category, subjectId, chapterName, year, modelNum, sourceLabel, pdfUrl, localUri, ansUrl, ansText, solUrl, solText ->
                viewModel.adminSavePaper(
                    existingPaperId = editingPaper?.id,
                    title = title,
                    category = category,
                    subjectId = subjectId,
                    chapterName = chapterName.ifBlank { null },
                    examYear = year,
                    modelNumber = modelNum,
                    sourceLabel = sourceLabel,
                    pdfUrl = pdfUrl.ifBlank { null },
                    localFileUri = localUri,
                    existingLocalFileName = editingPaper?.localFileName,
                    answerKeyUrl = ansUrl.ifBlank { null },
                    answerKeyText = ansText.ifBlank { null },
                    solutionUrl = solUrl.ifBlank { null },
                    solutionText = solText.ifBlank { null },
                    onSaved = { showPaperDialog = false }
                )
            }
        )
    }

    paperToDelete?.let { paper ->
        AlertDialog(
            onDismissRequest = { paperToDelete = null },
            title = { Text("Delete Question Paper?") },
            text = { Text("Remove '${paper.title}' from the cloud catalogue? Empty slots will show 'Awaiting Official Upload'.") },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.adminDeletePaper(paper.id)
                        paperToDelete = null
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { paperToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showMaterialDialog) {
        StudyMaterialEditorDialog(
            existing = editingMaterial,
            isBusy = isBusy,
            onDismiss = { showMaterialDialog = false },
            onSave = { subjectId, chapterId, chapterName, type, title, content, answer, options, correctIdx, marks ->
                viewModel.adminSaveStudyMaterial(
                    existingId = editingMaterial?.id,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    chapterName = chapterName,
                    materialType = type,
                    title = title,
                    content = content,
                    answer = answer.ifBlank { null },
                    options = options,
                    correctOptionIndex = correctIdx,
                    marks = marks,
                    onSaved = { showMaterialDialog = false }
                )
            }
        )
    }

    materialToDelete?.let { mat ->
        AlertDialog(
            onDismissRequest = { materialToDelete = null },
            title = { Text("Delete Study Material?") },
            text = { Text("Permanently remove '${mat.title}' from ${KarnatakaSyllabusData.subjectById(mat.subjectId).shortName}?") },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.adminDeleteStudyMaterial(mat.id)
                        materialToDelete = null
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { materialToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showAddAdminDialog) {
        AddAdminDialog(
            isBusy = isBusy,
            onDismiss = { showAddAdminDialog = false },
            onAdd = { uid, email, label ->
                viewModel.adminAddDelegatedAdmin(uid, email, label) {
                    showAddAdminDialog = false
                }
            }
        )
    }

    adminToRevoke?.let { record ->
        AlertDialog(
            onDismissRequest = { adminToRevoke = null },
            title = { Text("Revoke Administrator?") },
            text = { Text("Remove admin permissions for ${record.email} (${record.label})?") },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.adminRemoveDelegatedAdmin(record.uid.ifBlank { record.id })
                        adminToRevoke = null
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Revoke")
                }
            },
            dismissButton = {
                TextButton(onClick = { adminToRevoke = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun AdminPapersTab(
    papers: List<QuestionPaper>,
    filter: String,
    onFilterChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (QuestionPaper) -> Unit,
    onDeleteClick: (QuestionPaper) -> Unit
) {
    val filtered = remember(papers, filter) {
        if (filter == "all") papers else papers.filter { it.category == filter }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestNoticeBanner(
                text = "Paste a verified https:// PDF link to sync question papers to all student devices via Firestore. For large binary hosting across devices, you may also enable Firebase Storage in your Firebase Console. Picking a local PDF attaches it offline on this device."
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to "All (${papers.size})",
                    "model" to "24 Model (${papers.count { it.category == "model" }})",
                    "previous_year" to "PYQ (${papers.count { it.category == "previous_year" }})",
                    "lba" to "LBA (${papers.count { it.category == "lba" }})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { onFilterChange(key) },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.UploadFile,
                    title = "No Papers Uploaded Yet",
                    message = "Upload authentic KSEAB Model Question Papers (#1–24), Previous Year Papers (2017–2026), or LBA Papers with answer keys and solutions.",
                    action = {
                        Button(
                            onClick = onAddClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_empty_upload_paper_btn")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Publish Question Paper")
                        }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { paper ->
                val subject = KarnatakaSyllabusData.subjectById(paper.subjectId)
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
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = paper.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append(subject.shortName)
                                        append(" • ")
                                        append(PaperCategory.fromWire(paper.category).label)
                                        if (paper.category == "model" && paper.modelNumber > 0) {
                                            append(" #${paper.modelNumber}")
                                        }
                                        append(" • ${paper.examYear}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditClick(paper) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit paper")
                                }
                                IconButton(
                                    onClick = { onDeleteClick(paper) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete paper",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            VerifiedSourcePill(paper.sourceLabel)
                            if (paper.hasRemotePdf()) {
                                StatusPill("HTTPS PDF", EmeraldContainer, EmeraldSuccess)
                            }
                            if (paper.hasLocalFile()) {
                                StatusPill(
                                    "Local PDF",
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (paper.hasAnswerKey()) {
                                StatusPill(
                                    "Answer Key",
                                    MaterialTheme.colorScheme.tertiaryContainer,
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            if (paper.hasSolution()) {
                                StatusPill(
                                    "Solution",
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMaterialsTab(
    materials: List<StudyMaterial>,
    subjectFilter: String,
    onFilterChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (StudyMaterial) -> Unit,
    onDeleteClick: (StudyMaterial) -> Unit
) {
    val filtered = remember(materials, subjectFilter) {
        if (subjectFilter == "all") materials else materials.filter { it.subjectId == subjectFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestNoticeBanner(
                text = "Published notes, 1–4 mark questions, fill-in-the-blanks, true/false items, textbook solutions, and MCQs sync live to every student's chapter view and Mock Test pool."
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = subjectFilter == "all",
                    onClick = { onFilterChange("all") },
                    label = { Text("All (${materials.size})") }
                )
                KarnatakaSyllabusData.allSubjects.forEach { subject ->
                    FilterChip(
                        selected = subjectFilter == subject.id,
                        onClick = { onFilterChange(subject.id) },
                        label = { Text(subject.shortName) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.MenuBook,
                    title = "No Cloud Study Materials",
                    message = "Built-in starter study references are already visible to students. Add custom chapter notes, extra MCQs, or solutions here.",
                    action = {
                        Button(
                            onClick = onAddClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_empty_add_material_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Study Material")
                        }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { mat ->
                val subject = KarnatakaSyllabusData.subjectById(mat.subjectId)
                val type = MaterialType.fromWire(mat.materialType)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mat.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${subject.shortName} • ${mat.chapterName} • ${type.label}" +
                                        if (mat.marks > 0) " (${mat.marks}M)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onEditClick(mat) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit material")
                            }
                            IconButton(
                                onClick = { onDeleteClick(mat) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete material",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = mat.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLanguagesTab(
    initialEnabled: List<String>,
    initialFirst: String,
    initialSecond: String,
    initialThird: String,
    initialExamEpoch: Long,
    isBusy: Boolean,
    onSave: (List<String>, String, String, String, Long) -> Unit
) {
    val enabledList = remember(initialEnabled) {
        mutableStateListOf<String>().apply { addAll(initialEnabled) }
    }
    var firstLabel by remember(initialFirst) { mutableStateOf(initialFirst) }
    var secondLabel by remember(initialSecond) { mutableStateOf(initialSecond) }
    var thirdLabel by remember(initialThird) { mutableStateOf(initialThird) }
    var examEpoch by remember(initialExamEpoch) { mutableLongStateOf(initialExamEpoch) }

    val datePresets = remember {
        listOf(
            "20 Mar 2027 (Default)" to DEFAULT_EXAM_DATE_EPOCH_MILLIS,
            "25 Mar 2027" to 1805949900000L,
            "01 Apr 2027" to 1806554700000L,
            "15 Mar 2027" to 1805085900000L
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Applicable SSLC Subjects",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Toggle which Karnataka State Board language and core subjects appear across the app. At least 1 subject must stay enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    KarnatakaSyllabusData.allSubjects.forEach { subject ->
                        val checked = subject.id in enabledList
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Code ${subject.code} • ${subject.chapters.size} chapters",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = { want ->
                                    if (want && !checked) {
                                        enabledList.add(subject.id)
                                    } else if (!want && checked && enabledList.size > 1) {
                                        enabledList.remove(subject.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Language Track Labels",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = firstLabel,
                        onValueChange = { if (it.length <= 80) firstLabel = it },
                        label = { Text("First Language Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = secondLabel,
                        onValueChange = { if (it.length <= 80) secondLabel = it },
                        label = { Text("Second Language Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = thirdLabel,
                        onValueChange = { if (it.length <= 80) thirdLabel = it },
                        label = { Text("Third Language Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SSLC 2027 Countdown Target",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Current target: ${formatShortDate(examEpoch)} (10:15 AM IST)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        datePresets.forEach { (label, epoch) ->
                            FilterChip(
                                selected = examEpoch == epoch,
                                onClick = { examEpoch = epoch },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                enabled = !isBusy && enabledList.isNotEmpty(),
                onClick = {
                    onSave(
                        enabledList.toList(),
                        firstLabel.trim().ifBlank { "First Language English" },
                        secondLabel.trim().ifBlank { "Kannada / Second Language English" },
                        thirdLabel.trim().ifBlank { "Hindi" },
                        examEpoch
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_lang_config_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Save Language & Exam Config")
            }
        }
    }
}

@Composable
private fun AdminRolesTab(
    admins: List<AdminRecord>,
    currentUserEmail: String,
    onAddClick: () -> Unit,
    onRevokeClick: (AdminRecord) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Primary Bootstrapped Admin",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = BOOTSTRAP_ADMIN_EMAIL,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = MonoFontFamily
                        )
                    }
                    StatusPill("Protected", EmeraldContainer, EmeraldSuccess)
                }
            }
        }

        if (admins.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.PersonAdd,
                    title = "No Delegated Admins Yet",
                    message = "Ask another teacher or moderator to copy their Account UID from the Profile screen, then add them here.",
                    action = {
                        Button(onClick = onAddClick, modifier = Modifier.height(48.dp)) {
                            Text("Add Delegated Admin")
                        }
                    }
                )
            }
        } else {
            items(admins, key = { it.id }) { admin ->
                val isPrimary = admin.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                val isSelf = admin.email.equals(currentUserEmail, ignoreCase = true)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = admin.label.ifBlank { "Delegated Admin" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = admin.email,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "UID: ${admin.uid.ifBlank { admin.id }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isPrimary && !isSelf) {
                            IconButton(
                                onClick = { onRevokeClick(admin) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Revoke admin access",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperEditorDialog(
    existing: QuestionPaper?,
    prefill: AdminPaperPrefill?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        subjectId: String,
        chapterName: String,
        year: Int,
        modelNumber: Int,
        sourceLabel: String,
        pdfUrl: String,
        localUri: Uri?,
        answerKeyUrl: String,
        answerKeyText: String,
        solutionUrl: String,
        solutionText: String
    ) -> Unit
) {
    var category by remember(existing, prefill) {
        mutableStateOf(existing?.category ?: prefill?.category ?: "model")
    }
    var subjectId by remember(existing, prefill) {
        mutableStateOf(existing?.subjectId ?: prefill?.subjectId ?: "mathematics")
    }
    var examYearText by remember(existing, prefill) {
        mutableStateOf((existing?.examYear?.toInt() ?: prefill?.year ?: 2027).toString())
    }
    var modelNumberText by remember(existing, prefill) {
        val m = existing?.modelNumber?.toInt()?.takeIf { it > 0 } ?: prefill?.modelNumber?.takeIf { it > 0 } ?: 1
        mutableStateOf(m.toString())
    }
    var title by remember(existing, prefill) {
        val defaultTitle = existing?.title ?: if (prefill != null) {
            val subName = KarnatakaSyllabusData.subjectById(prefill.subjectId).shortName
            when (prefill.category) {
                "model" -> "KSEAB $subName Model Paper #${prefill.modelNumber} (${prefill.year})"
                "previous_year" -> "SSLC $subName Previous Year Paper ${prefill.year}"
                else -> "SSLC $subName LBA Question Paper (${prefill.year})"
            }
        } else ""
        mutableStateOf(defaultTitle)
    }
    var chapterName by remember(existing) { mutableStateOf(existing?.chapterName.orEmpty()) }
    var sourceLabel by remember(existing) { mutableStateOf(existing?.sourceLabel ?: "official_kseab") }
    var pdfUrl by remember(existing) { mutableStateOf(existing?.pdfUrl.orEmpty()) }
    var pickedLocalUri by remember { mutableStateOf<Uri?>(null) }
    var answerKeyUrl by remember(existing) { mutableStateOf(existing?.answerKeyUrl.orEmpty()) }
    var answerKeyText by remember(existing) { mutableStateOf(existing?.answerKeyText.orEmpty()) }
    var solutionUrl by remember(existing) { mutableStateOf(existing?.solutionUrl.orEmpty()) }
    var solutionText by remember(existing) { mutableStateOf(existing?.solutionText.orEmpty()) }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pickedLocalUri = uri
    }

    val parsedYear = examYearText.toIntOrNull()
    val parsedModel = modelNumberText.toIntOrNull()
    val yearValid = parsedYear != null && parsedYear in 2015..2027
    val modelValid = category != "model" || (parsedModel != null && parsedModel in 1..24)
    val urlsValid = listOf(pdfUrl, answerKeyUrl, solutionUrl).all {
        it.isBlank() || it.trim().startsWith("https://")
    }
    val hasSomeContent = pdfUrl.isNotBlank() || pickedLocalUri != null || !existing?.localFileName.isNullOrBlank() ||
        answerKeyText.isNotBlank() || solutionText.isNotBlank()
    val canSave = !isBusy && title.trim().length in 1..160 && yearValid && modelValid && urlsValid && hasSomeContent

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Publish Question Paper" else "Edit Question Paper") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaperCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat.wireValue,
                            onClick = { category = cat.wireValue },
                            label = { Text(cat.label) }
                        )
                    }
                }

                Text("Subject", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KarnatakaSyllabusData.allSubjects.forEach { sub ->
                        FilterChip(
                            selected = subjectId == sub.id,
                            onClick = { subjectId = sub.id },
                            label = { Text(sub.shortName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 160) title = it },
                    label = { Text("Paper Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_paper_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = examYearText,
                        onValueChange = { examYearText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Year (2015–2027) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = examYearText.isNotEmpty() && !yearValid,
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (category == "model") {
                        OutlinedTextField(
                            value = modelNumberText,
                            onValueChange = { modelNumberText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Slot #1–24 *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = modelNumberText.isNotEmpty() && !modelValid,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (category == "lba") {
                    OutlinedTextField(
                        value = chapterName,
                        onValueChange = { if (it.length <= 100) chapterName = it },
                        label = { Text("Chapter / Unit Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Source Classification", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "official_kseab" to "Official KSEAB",
                        "school_lba" to "School / Board LBA",
                        "study_reference" to "Study Reference"
                    ).forEach { (wire, label) ->
                        FilterChip(
                            selected = sourceLabel == wire,
                            onClick = { sourceLabel = wire },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = pdfUrl,
                    onValueChange = { if (it.length <= 600) pdfUrl = it },
                    label = { Text("Verified PDF URL (https://...)") },
                    isError = pdfUrl.isNotBlank() && !pdfUrl.trim().startsWith("https://"),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_pick_local_pdf_btn")
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            pickedLocalUri != null -> "PDF Selected (Ready to Import)"
                            !existing?.localFileName.isNullOrBlank() -> "Replace Local PDF"
                            else -> "Attach Local PDF (Device Offline)"
                        }
                    )
                }

                OutlinedTextField(
                    value = answerKeyUrl,
                    onValueChange = { if (it.length <= 600) answerKeyUrl = it },
                    label = { Text("Answer Key URL (optional https://)") },
                    isError = answerKeyUrl.isNotBlank() && !answerKeyUrl.trim().startsWith("https://"),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = answerKeyText,
                    onValueChange = { if (it.length <= 4000) answerKeyText = it },
                    label = { Text("Inline Answer Key (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = solutionUrl,
                    onValueChange = { if (it.length <= 600) solutionUrl = it },
                    label = { Text("Solutions URL (optional https://)") },
                    isError = solutionUrl.isNotBlank() && !solutionUrl.trim().startsWith("https://"),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = solutionText,
                    onValueChange = { if (it.length <= 6000) solutionText = it },
                    label = { Text("Inline Solutions / Notes (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!hasSomeContent) {
                    Text(
                        text = "Attach an HTTPS PDF URL, pick a local PDF, or enter answer key/solution notes to publish.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        title.trim(),
                        category,
                        subjectId,
                        chapterName.trim(),
                        parsedYear ?: 2027,
                        if (category == "model") (parsedModel ?: 1) else 0,
                        sourceLabel,
                        pdfUrl.trim(),
                        pickedLocalUri,
                        answerKeyUrl.trim(),
                        answerKeyText.trim(),
                        solutionUrl.trim(),
                        solutionText.trim()
                    )
                },
                modifier = Modifier.testTag("admin_save_paper_btn")
            ) {
                Text(if (isBusy) "Saving…" else stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun StudyMaterialEditorDialog(
    existing: StudyMaterial?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        subjectId: String,
        chapterId: String,
        chapterName: String,
        materialType: String,
        title: String,
        content: String,
        answer: String,
        options: List<String>?,
        correctOptionIndex: Int?,
        marks: Int
    ) -> Unit
) {
    var subjectId by remember(existing) { mutableStateOf(existing?.subjectId ?: "mathematics") }
    val chapters = remember(subjectId) { KarnatakaSyllabusData.subjectById(subjectId).chapters }
    var chapterId by remember(existing, subjectId) {
        val initial = existing?.takeIf { it.subjectId == subjectId }?.chapterId
        mutableStateOf(initial ?: chapters.first().id)
    }
    var materialType by remember(existing) { mutableStateOf(existing?.materialType ?: MaterialType.NOTE.wireValue) }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember(existing) { mutableStateOf(existing?.content.orEmpty()) }
    var answer by remember(existing) { mutableStateOf(existing?.answer.orEmpty()) }
    var marksText by remember(existing) {
        mutableStateOf((existing?.marks?.toInt() ?: MaterialType.fromWire(materialType).defaultMarks).toString())
    }
    var optA by remember(existing) { mutableStateOf(existing?.options?.getOrNull(0).orEmpty()) }
    var optB by remember(existing) { mutableStateOf(existing?.options?.getOrNull(1).orEmpty()) }
    var optC by remember(existing) { mutableStateOf(existing?.options?.getOrNull(2).orEmpty()) }
    var optD by remember(existing) { mutableStateOf(existing?.options?.getOrNull(3).orEmpty()) }
    var correctIdx by remember(existing) { mutableIntStateOf((existing?.correctOptionIndex ?: 0L).toInt().coerceIn(0, 3)) }

    val isMcq = materialType == MaterialType.MCQ.wireValue
    val parsedMarks = marksText.toIntOrNull()?.coerceIn(0, 10) ?: 0
    val mcqValid = !isMcq || listOf(optA, optB, optC, optD).all { it.trim().isNotEmpty() }
    val canSave = !isBusy && title.trim().length in 1..160 && content.trim().length in 1..8000 && mcqValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Study Material" else "Edit Study Material") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Subject", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KarnatakaSyllabusData.allSubjects.forEach { sub ->
                        FilterChip(
                            selected = subjectId == sub.id,
                            onClick = {
                                subjectId = sub.id
                                chapterId = sub.chapters.first().id
                            },
                            label = { Text(sub.shortName) }
                        )
                    }
                }

                Text("Chapter", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chapters.forEach { ch ->
                        FilterChip(
                            selected = chapterId == ch.id,
                            onClick = { chapterId = ch.id },
                            label = { Text("Ch ${ch.number}: ${ch.title.take(18)}") }
                        )
                    }
                }

                Text("Material Type", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MaterialType.entries.forEach { mt ->
                        FilterChip(
                            selected = materialType == mt.wireValue,
                            onClick = {
                                materialType = mt.wireValue
                                marksText = mt.defaultMarks.toString()
                            },
                            label = { Text(mt.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 160) title = it },
                    label = { Text("Title / Topic *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_material_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 8000) content = it },
                    label = { Text(if (isMcq) "MCQ Question *" else "Notes / Question Content *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isMcq) {
                    Text("Options (select correct answer)", style = MaterialTheme.typography.labelMedium)
                    val fields = listOf(
                        Triple(0, "Option A", optA),
                        Triple(1, "Option B", optB),
                        Triple(2, "Option C", optC),
                        Triple(3, "Option D", optD)
                    )
                    fields.forEach { (idx, label, value) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = correctIdx == idx,
                                onClick = { correctIdx = idx }
                            )
                            OutlinedTextField(
                                value = value,
                                onValueChange = { next ->
                                    when (idx) {
                                        0 -> optA = next.take(240)
                                        1 -> optB = next.take(240)
                                        2 -> optC = next.take(240)
                                        else -> optD = next.take(240)
                                    }
                                },
                                label = { Text(label) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = answer,
                    onValueChange = { if (it.length <= 4000) answer = it },
                    label = { Text(if (isMcq) "Explanation (optional)" else "Answer / Solution (optional)") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = marksText,
                    onValueChange = { marksText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Marks Weightage (0–10)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val chosenChapter = chapters.firstOrNull { it.id == chapterId } ?: chapters.first()
                    onSave(
                        subjectId,
                        chosenChapter.id,
                        chosenChapter.title,
                        materialType,
                        title.trim(),
                        content.trim(),
                        answer.trim(),
                        if (isMcq) listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim()) else null,
                        if (isMcq) correctIdx else null,
                        parsedMarks
                    )
                },
                modifier = Modifier.testTag("admin_save_material_btn")
            ) {
                Text(if (isBusy) "Saving…" else stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AddAdminDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAdd: (uid: String, email: String, label: String) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    val valid = !isBusy && uid.trim().length in 10..128 && email.contains("@") && label.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Delegated Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only grant admin access to trusted teachers or content editors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it.trim().take(128) },
                    label = { Text("Firebase Account UID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim().take(120) },
                    label = { Text("Verified Google Email *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(80) },
                    label = { Text("Role Label (e.g. Maths Teacher) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = valid,
                onClick = { onAdd(uid.trim(), email.trim(), label.trim()) }
            ) {
                Text("Grant Access")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
