package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.UnityAdsManager
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.curriculum.PracticeMcq
import com.example.data.curriculum.StudyContentBank
import com.example.data.model.TestAttempt
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.components.formatShortDate
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.SslcViewModel
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

data class ExamLaunchConfig(
    val mode: String, // "mock" | "practice" | "lba" | "daily_quiz" | "bonus_practice"
    val subjectId: String,
    val title: String,
    val durationMinutes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeHubScreen(
    viewModel: SslcViewModel,
    initialSection: Int = 0, // 0=Mock Tests, 1=Practice & Bonus, 2=History & Analytics
    onLaunchExam: (ExamLaunchConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var selectedSection by remember { mutableIntStateOf(initialSection.coerceIn(0, 2)) }
    LaunchedEffect(initialSection) {
        selectedSection = initialSection.coerceIn(0, 2)
    }

    var selectedSubjectId by remember { mutableStateOf("all") }
    var showRewardConfirmDialog by remember { mutableStateOf(false) }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val attempts by viewModel.testAttempts.collectAsStateWithLifecycle()
    val langConfig by viewModel.languageConfig.collectAsStateWithLifecycle()
    val rewardedReady by UnityAdsManager.rewardedReady.collectAsStateWithLifecycle()

    val enabledSubjects = remember(langConfig) {
        val allowed = langConfig.enabledSubjectIds.toSet()
        KarnatakaSyllabusData.allSubjects.filter { it.id in allowed }
            .ifEmpty { KarnatakaSyllabusData.allSubjects }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Exams & Practice", style = MaterialTheme.typography.headlineMedium)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Mock Exam", "Practice", "Results").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        modifier = Modifier.testTag("practice_tab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    item {
                        HonestNoticeBanner(text = "Timed SSLC examination simulator with question palette, review flags, automatic scoring, and detailed explanations. Ads never interrupt an active examination.")
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                StatusPill("FULL BOARD SIMULATOR", WarmGold, DeepNavy)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Combined SSLC 2027 Mock Test",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "All active subjects • Timed MCQ examination • Auto-evaluation & answer review",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onLaunchExam(
                                            ExamLaunchConfig(
                                                mode = "mock",
                                                subjectId = "all",
                                                title = "Combined SSLC 2027 Mock Examination",
                                                durationMinutes = 35
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RoyalBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("start_full_mock_btn")
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Begin Timed Mock (35 min)")
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Subject-Wise Mock Tests",
                            subtitle = "Select a subject to start a timed board-style simulator"
                        )
                    }

                    items(enabledSubjects, key = { it.id }) { sub ->
                        val qCount = StudyContentBank.questionsForMode("mock", sub.id, viewModel.cloudMcqs()).size
                        Card(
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
                                    StatusPill("Code ${sub.code}", sub.accentColor.copy(alpha = 0.12f), sub.accentColor)
                                    Spacer(Modifier.height(4.dp))
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "$qCount MCQs • ${(qCount * 1.5).toInt().coerceAtLeast(8)} min • Instant review",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        onLaunchExam(
                                            ExamLaunchConfig(
                                                mode = "mock",
                                                subjectId = sub.id,
                                                title = "${sub.shortName} Mock Examination",
                                                durationMinutes = (qCount * 1.5).toInt().coerceAtLeast(8)
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("start_mock_${sub.id}")
                                ) {
                                    Text("Start")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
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
                    }

                    // Daily Quiz Card
                    item {
                        PracticeModeCard(
                            badge = "DAILY QUIZ",
                            title = "Today's Quick 6-MCQ Challenge",
                            description = "Fresh daily rotation of English Medium questions. Complete to build your study streak.",
                            buttonLabel = "Start Daily Quiz",
                            icon = Icons.Filled.Today,
                            testTag = "practice_daily_quiz_btn",
                            onClick = {
                                onLaunchExam(
                                    ExamLaunchConfig("daily_quiz", "all", "Daily SSLC Quiz", 8)
                                )
                            }
                        )
                    }

                    // Practice Test Card
                    item {
                        val subName = if (selectedSubjectId == "all") "Mixed Subjects" else KarnatakaSyllabusData.subjectById(selectedSubjectId).shortName
                        PracticeModeCard(
                            badge = "PRACTICE TEST",
                            title = "$subName Practice Set",
                            description = "Focused revision quiz drawn from official SSLC syllabus concepts and admin-added MCQs.",
                            buttonLabel = "Start Practice",
                            icon = Icons.Filled.PlayArrow,
                            testTag = "practice_subject_btn",
                            onClick = {
                                onLaunchExam(
                                    ExamLaunchConfig("practice", selectedSubjectId, "$subName Practice Test", 15)
                                )
                            }
                        )
                    }

                    // LBA Practice Card
                    item {
                        val subName = if (selectedSubjectId == "all") "All Subjects" else KarnatakaSyllabusData.subjectById(selectedSubjectId).shortName
                        PracticeModeCard(
                            badge = "LBA CHECKPOINT",
                            title = "Lesson-Based Assessment Test ($subName)",
                            description = "Check chapter mastery with targeted Lesson-Based Assessment MCQs.",
                            buttonLabel = "Start LBA Test",
                            icon = Icons.Filled.CheckCircle,
                            testTag = "practice_lba_btn",
                            onClick = {
                                onLaunchExam(
                                    ExamLaunchConfig("lba", selectedSubjectId, "LBA Practice Test ($subName)", 12)
                                )
                            }
                        )
                    }

                    // Optional Voluntary Unity Rewarded Ad Bonus Set
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rewarded_bonus_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(
                                        text = "OPTIONAL BONUS • VOLUNTARY AD",
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = Color.White
                                    )
                                    Text(
                                        text = if (profile.bonusPracticeUnlockedCount > 0) "Unlocked: ${profile.bonusPracticeUnlockedCount}" else "Locked",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.bonus_practice_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.bonus_practice_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (profile.bonusPracticeUnlockedCount > 0) {
                                        Button(
                                            onClick = {
                                                onLaunchExam(
                                                    ExamLaunchConfig("bonus_practice", "all", "Bonus SSLC Mixed Practice Set", 15)
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("start_bonus_practice_btn")
                                        ) {
                                            Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Bonus Set")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showRewardConfirmDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("watch_rewarded_ad_btn")
                                    ) {
                                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (rewardedReady) "Watch Ad to Unlock" else "Watch Ad & Unlock")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // RESULTS & PERFORMANCE ANALYTICS
                    if (attempts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Assessment,
                                title = "No Completed Tests Yet",
                                message = "Finish a Mock Test, Practice Test, LBA Test, or Daily Quiz to track accuracy trends and subject-wise performance here.",
                                action = {
                                    Button(onClick = { selectedSection = 0 }) {
                                        Text("Explore Mock Tests")
                                    }
                                }
                            )
                        }
                    } else {
                        val avg = attempts.map { it.scorePercent }.average()
                        val best = attempts.maxOf { it.scorePercent }
                        val totalCorrect = attempts.sumOf { it.correctCount }
                        val totalQs = attempts.sumOf { it.totalQuestions }.coerceAtLeast(1L)

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatSummaryBox("Average", String.format(Locale.US, "%.1f%%", avg), Modifier.weight(1f))
                                StatSummaryBox("Best Score", String.format(Locale.US, "%.0f%%", best), Modifier.weight(1f))
                                StatSummaryBox("Accuracy", "$totalCorrect/$totalQs", Modifier.weight(1f))
                            }
                        }

                        if (attempts.size >= 2) {
                            item {
                                ScoreTrendChartCard(attempts = attempts.take(10).reversed())
                            }
                        }

                        item {
                            SectionHeader(
                                title = "Previous Test History",
                                subtitle = "${attempts.size} completed attempt(s) synced to your profile"
                            )
                        }

                        items(attempts, key = { it.id }) { att ->
                            Card(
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
                                        StatusPill(
                                            text = att.testMode.replace("_", " ").uppercase(Locale.US),
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Text(att.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${att.correctCount}✓  ${att.incorrectCount}✗  ${att.unansweredCount} skipped • ${formatDuration(att.durationSeconds)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        att.createdAt?.toDate()?.time?.let { millis ->
                                            Text(
                                                text = formatShortDate(millis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    val scoreColor = when {
                                        att.scorePercent >= 75.0 -> EmeraldSuccess
                                        att.scorePercent >= 50.0 -> AmberPending
                                        else -> CrimsonError
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%.0f%%", att.scorePercent),
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }

    // Clear voluntary explanation BEFORE showing Unity Rewarded Ad
    if (showRewardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRewardConfirmDialog = false },
            title = { Text("Watch Voluntary Rewarded Ad?") },
            text = {
                Text(
                    "You are choosing to watch one optional Unity Ads video (Placement: Rewarded_Android).\n\n" +
                        "Reward: Unlocks access to the 10-question SSLC Bonus Mixed Practice Set.\n\n" +
                        "The reward is granted strictly after the advertisement finishes completely. Skipping or closing early grants no reward."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRewardConfirmDialog = false
                    UnityAdsManager.showRewardedAdForBonusSet(
                        activity = activity,
                        onRewardGranted = {
                            viewModel.grantVerifiedBonusPracticeReward()
                        },
                        onNotCompleted = { reason ->
                            viewModel.postMessage(reason)
                        }
                    )
                }) {
                    Text(stringResource(R.string.watch_ad_unlock))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRewardConfirmDialog = false }) {
                    Text("No Thanks")
                }
            }
        )
    }
}

@Composable
private fun PracticeModeCard(
    badge: String,
    title: String,
    description: String,
    buttonLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatusPill(badge, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onClick, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag(testTag)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun StatSummaryBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(3.dp))
            Text(value, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ScoreTrendChartCard(attempts: List<TestAttempt>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Recent Score Trend (%)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val w = size.width
                val h = size.height
                val pad = 12f
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = pad + (h - pad * 2) * frac
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
                }
                val step = if (attempts.size <= 1) 0f else (w - pad * 2) / (attempts.size - 1)
                val path = Path()
                attempts.forEachIndexed { idx, att ->
                    val x = pad + step * idx
                    val norm = (att.scorePercent.toFloat() / 100f).coerceIn(0f, 1f)
                    val y = (h - pad) - norm * (h - pad * 2)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                attempts.forEachIndexed { idx, att ->
                    val x = pad + step * idx
                    val norm = (att.scorePercent.toFloat() / 100f).coerceIn(0f, 1f)
                    val y = (h - pad) - norm * (h - pad * 2)
                    drawCircle(color = Color.White, radius = 8f, center = Offset(x, y))
                    drawCircle(color = lineColor, radius = 5.5f, center = Offset(x, y))
                }
            }
        }
    }
}

/**
 * Full-screen timed examination simulator.
 * Zero banner ads or interruptions while exam is active.
 * Interstitial ad is invoked ONLY after submission (with strict frequency cap) before showing results.
 */
@Composable
fun ExamSimulatorScreen(
    config: ExamLaunchConfig,
    viewModel: SslcViewModel,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val daySeed = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val questions: List<PracticeMcq> = remember(config) {
        StudyContentBank.questionsForMode(
            mode = config.mode,
            subjectId = config.subjectId,
            extraCloudMcqs = viewModel.cloudMcqs(),
            daySeed = daySeed
        )
    }

    val totalSeconds = remember(config) { (config.durationMinutes.coerceAtLeast(3)) * 60 }
    var remainingSeconds by remember { mutableIntStateOf(totalSeconds) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    val markedForReview = remember { mutableStateMapOf<Int, Boolean>() }

    var showPalette by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var isSubmitted by remember { mutableStateOf(false) }

    fun finalizeExam() {
        if (isSubmitted) return
        isSubmitted = true
        var correct = 0
        var incorrect = 0
        var unanswered = 0
        questions.forEachIndexed { idx, q ->
            val ans = selectedAnswers[idx]
            when {
                ans == null -> unanswered++
                ans == q.correctIndex -> correct++
                else -> incorrect++
            }
        }
        val elapsed = (totalSeconds - remainingSeconds).coerceAtLeast(1)
        val subName = if (config.subjectId == "all") "All Subjects"
        else KarnatakaSyllabusData.subjectById(config.subjectId).name

        viewModel.recordCompletedTest(
            testMode = config.mode,
            subjectId = config.subjectId,
            subjectName = subName,
            title = config.title,
            totalQuestions = questions.size.coerceAtLeast(1),
            correctCount = correct,
            incorrectCount = incorrect,
            unansweredCount = unanswered,
            durationSeconds = elapsed
        )

        // Show frequency-capped interstitial ONLY after completing a full mock / practice / LBA test
        if (config.mode in listOf("mock", "practice", "lba")) {
            UnityAdsManager.showInterstitialAfterCompletion(activity) { }
        }
    }

    LaunchedEffect(config.mode) {
        if (config.mode in listOf("mock", "practice", "lba")) {
            UnityAdsManager.preloadInterstitial()
        }
    }

    LaunchedEffect(isSubmitted, questions.size) {
        if (questions.isEmpty()) return@LaunchedEffect
        while (!isSubmitted && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (!isSubmitted && remainingSeconds == 0) {
            finalizeExam()
        }
    }

    BackHandler {
        if (isSubmitted) onExit() else showExitConfirm = true
    }

    if (questions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Filled.Assessment,
                title = "No Questions Available",
                message = "No MCQs found for this subject yet. Administrators can add MCQs in the Admin Panel.",
                modifier = Modifier.padding(24.dp),
                action = { Button(onClick = onExit) { Text("Back") } }
            )
        }
        return
    }

    if (isSubmitted) {
        ExamResultReviewScreen(
            config = config,
            questions = questions,
            selectedAnswers = selectedAnswers,
            elapsedSeconds = (totalSeconds - remainingSeconds).coerceAtLeast(1),
            onDone = onExit
        )
        return
    }

    val currentQ = questions[currentIndex]
    val isMarked = markedForReview[currentIndex] == true
    val lowTime = remainingSeconds < 60

    Scaffold(
        topBar = {
            Surface(color = RoyalBlue, contentColor = Color.White) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = { showExitConfirm = true }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit exam", tint = Color.White)
                            }
                            Column {
                                Text(config.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "Q ${currentIndex + 1} of ${questions.size} • ${selectedAnswers.size} answered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Surface(
                            color = if (lowTime) CrimsonError else Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = WarmGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formatDuration(remainingSeconds.toLong()),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        IconButton(onClick = { showPalette = true }, modifier = Modifier.testTag("exam_palette_btn")) {
                            Icon(Icons.Filled.GridView, contentDescription = "Question palette", tint = Color.White)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                        color = WarmGold,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (currentIndex > 0) currentIndex-- },
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Prev") }

                    if (currentIndex < questions.lastIndex) {
                        Button(
                            onClick = { currentIndex++ },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("exam_next_btn")
                        ) { Text("Save & Next") }
                    } else {
                        Button(
                            onClick = { showSubmitConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("exam_submit_btn")
                        ) { Text("Submit Exam") }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val sub = KarnatakaSyllabusData.subjectById(currentQ.subjectId)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("${sub.shortName} • 1 Mark", sub.accentColor.copy(alpha = 0.14f), sub.accentColor)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selectedAnswers.containsKey(currentIndex)) {
                            TextButton(onClick = { selectedAnswers.remove(currentIndex) }) {
                                Text("Clear")
                            }
                        }
                        TextButton(onClick = { markedForReview[currentIndex] = !isMarked }) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = if (isMarked) AmberPending else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isMarked) "Marked" else "Review")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Q${currentIndex + 1}. ${currentQ.question}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            itemsIndexed(currentQ.options) { optIdx, optText ->
                val isSelected = selectedAnswers[currentIndex] == optIdx
                Card(
                    onClick = { selectedAnswers[currentIndex] = optIdx },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_option_$optIdx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${'A' + optIdx}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(optText, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showSubmitConfirm = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Finish & Submit Early (${selectedAnswers.size}/${questions.size} answered)")
                }
            }
        }
    }

    if (showPalette) {
        AlertDialog(
            onDismissRequest = { showPalette = false },
            title = { Text("Question Palette") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Green: Answered  •  Amber: Marked  •  Grey: Unanswered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(220.dp)
                    ) {
                        items(questions.size) { idx ->
                            val bg = when {
                                markedForReview[idx] == true -> AmberContainer
                                selectedAnswers.containsKey(idx) -> EmeraldContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val fg = when {
                                markedForReview[idx] == true -> AmberPending
                                selectedAnswers.containsKey(idx) -> EmeraldSuccess
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable {
                                        currentIndex = idx
                                        showPalette = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPalette = false }) { Text("Close") } }
        )
    }

    if (showSubmitConfirm) {
        val unanswered = questions.size - selectedAnswers.size
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Examination?") },
            text = {
                Text(
                    "Answered: ${selectedAnswers.size} / ${questions.size}\n" +
                        "Unanswered: $unanswered\n" +
                        "Marked for Review: ${markedForReview.count { it.value }}\n\n" +
                        "Once submitted, your answers will be automatically evaluated and saved to your test history."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showSubmitConfirm = false
                    finalizeExam()
                }) { Text("Submit Now") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Keep Reviewing") }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Exit Active Examination?") },
            text = { Text("Your current answers will be discarded if you leave without submitting.") },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    onExit()
                }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Resume Exam") }
            }
        )
    }
}

@Composable
private fun ExamResultReviewScreen(
    config: ExamLaunchConfig,
    questions: List<PracticeMcq>,
    selectedAnswers: Map<Int, Int>,
    elapsedSeconds: Int,
    onDone: () -> Unit
) {
    val correct = questions.indices.count { selectedAnswers[it] == questions[it].correctIndex }
    val unanswered = questions.indices.count { selectedAnswers[it] == null }
    val incorrect = questions.size - correct - unanswered
    val pct = if (questions.isNotEmpty()) (correct * 100.0) / questions.size else 0.0

    Scaffold(
        bottomBar = {
            Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(50.dp)
                        .testTag("exam_result_done_btn")
                ) {
                    Text("Done & Back to Practice")
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StatusPill("EVALUATION COMPLETE", WarmGold, DeepNavy)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%", pct),
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White
                        )
                        Text(
                            text = config.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Time taken: ${formatDuration(elapsedSeconds.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmGold
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultPillCount("$correct", "Correct", EmeraldContainer, EmeraldSuccess)
                            ResultPillCount("$incorrect", "Incorrect", CrimsonContainer, CrimsonError)
                            ResultPillCount("$unanswered", "Skipped", AmberContainer, AmberPending)
                        }
                    }
                }
            }

            item {
                SectionHeader("Detailed Answer Review", "Check explanations for every question")
            }

            itemsIndexed(questions) { idx, q ->
                val userAns = selectedAnswers[idx]
                val isCorrect = userAns == q.correctIndex
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        when {
                            userAns == null -> AmberPending.copy(alpha = 0.4f)
                            isCorrect -> EmeraldSuccess.copy(alpha = 0.5f)
                            else -> CrimsonError.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                contentDescription = null,
                                tint = when {
                                    userAns == null -> AmberPending
                                    isCorrect -> EmeraldSuccess
                                    else -> CrimsonError
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    userAns == null -> "Q${idx + 1} • Unanswered"
                                    isCorrect -> "Q${idx + 1} • Correct"
                                    else -> "Q${idx + 1} • Incorrect"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Text(q.question, style = MaterialTheme.typography.bodyMedium)
                        if (userAns != null && !isCorrect) {
                            Text(
                                text = "Your answer: ${'A' + userAns}) ${q.options[userAns]}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonError
                            )
                        }
                        Text(
                            text = "Correct answer: ${'A' + q.correctIndex}) ${q.options[q.correctIndex]}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldSuccess
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Explanation: ${q.explanation}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultPillCount(count: String, label: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(12.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = fg, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}
