package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.curriculum.SslcSubject
import com.example.data.local.LocalDocumentEntity
import com.example.ui.components.CreatorCreditFooter
import com.example.ui.components.InstagramFollowCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortDate
import com.example.ui.components.subjectIconFor
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.ScholarTeal
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.SslcViewModel
import kotlinx.coroutines.delay
import java.util.Locale

private data class DashboardTile(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    viewModel: SslcViewModel,
    onOpenPapersTab: (initialSubTab: Int) -> Unit,
    onOpenSubject: (subjectId: String, initialFilter: String) -> Unit,
    onOpenMathSpecial: () -> Unit,
    onOpenMockTests: (initialSection: Int) -> Unit,
    onStartDailyQuiz: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onResumePdf: (LocalDocumentEntity) -> Unit,
    onRequestSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val langConfig by viewModel.languageConfig.collectAsStateWithLifecycle()
    val papers by viewModel.papers.collectAsStateWithLifecycle()
    val attempts by viewModel.testAttempts.collectAsStateWithLifecycle()
    val chapterProgress by viewModel.chapterProgress.collectAsStateWithLifecycle()
    val recentDocs by viewModel.recentDocuments.collectAsStateWithLifecycle()

    val enabledSubjects = remember(langConfig) {
        val allowed = langConfig.enabledSubjectIds.toSet()
        KarnatakaSyllabusData.allSubjects.filter { it.id in allowed }
            .ifEmpty { KarnatakaSyllabusData.allSubjects }
    }

    val totalChapters = remember(enabledSubjects) { enabledSubjects.sumOf { it.chapters.size } }
    val completedChapters = remember(chapterProgress, enabledSubjects) {
        val validIds = enabledSubjects.flatMap { it.chapters }.map { it.id }.toSet()
        chapterProgress.count { it.completed && it.chapterId in validIds }
    }
    val modelUploadedCount = remember(papers) { papers.count { it.category == "model" } }
    val pyqCount = remember(papers) { papers.count { it.category == "previous_year" } }
    val lbaCount = remember(papers) { papers.count { it.category == "lba" } }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val tiles = remember(modelUploadedCount, pyqCount, lbaCount, isAdmin, attempts.size, primaryColor, tertiaryColor, secondaryColor) {
        buildList {
            add(DashboardTile("tile_model_papers", "24 Model Papers", "$modelUploadedCount/24 uploaded", Icons.Filled.Description, "2027", primaryColor) { onOpenPapersTab(0) })
            add(DashboardTile("tile_pyq", "Previous Year Papers", if (pyqCount > 0) "$pyqCount uploaded" else "2017–2026", Icons.Filled.HistoryEdu, null, Color(0xFF2855A8)) { onOpenPapersTab(1) })
            add(DashboardTile("tile_lba", "LBA Question Papers", if (lbaCount > 0) "$lbaCount PDFs + Qs" else "Lesson-based", Icons.AutoMirrored.Filled.Assignment, "LBA", tertiaryColor) { onOpenPapersTab(2) })
            add(DashboardTile("tile_important_q", "Important Questions", "1, 2, 3 & 4 marks", Icons.Filled.Star, null, secondaryColor) { onOpenSubject("mathematics", "important_q") })
            add(DashboardTile("tile_notes", "Chapter-wise Notes", "All SSLC subjects", Icons.AutoMirrored.Filled.MenuBook, null, Color(0xFF3949AB)) { onOpenSubject("science", "note") })
            add(DashboardTile("tile_solutions", "Textbook Solutions", "Exercise concepts", Icons.Filled.AutoStories, null, Color(0xFF0E7490)) { onOpenSubject("mathematics", "textbook_solution") })
            add(DashboardTile("tile_mock_tests", "Online Mock Tests", "Timed exam hall", Icons.Filled.Timer, "EXAM", Color(0xFF1A5FD1)) { onOpenMockTests(0) })
            add(DashboardTile("tile_practice_tests", "Practice Tests", "Chapter & subject", Icons.Filled.Quiz, null, Color(0xFF6D28D9)) { onOpenMockTests(1) })
            add(DashboardTile("tile_formula_book", "Formula Book", "Maths special hub", Icons.Filled.Functions, "PDF", primaryColor) { onOpenMathSpecial() })
            add(DashboardTile("tile_tips", "Exam Prep Tips", "Board strategies", Icons.Filled.Lightbulb, null, Color(0xFFC2410C)) { onOpenTips() })
            add(DashboardTile("tile_timetable", "Study Timetable", "Weekly planner", Icons.Filled.CalendarMonth, null, tertiaryColor) { onOpenTimetable() })
            add(DashboardTile("tile_results", "Results & Analytics", "${attempts.size} tests logged", Icons.Filled.Assessment, null, Color(0xFF15803D)) { onOpenMockTests(2) })
            add(DashboardTile("tile_daily_quiz", "Daily Quiz", "6 quick MCQs", Icons.Filled.Today, "TODAY", secondaryColor) { onStartDailyQuiz() })
            if (isAdmin) {
                add(DashboardTile("tile_admin", "Admin Panel", "Upload & manage", Icons.Filled.AdminPanelSettings, "ADMIN", DeepNavy) { onOpenAdminPanel() })
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, ${profile.displayName.substringBefore(" ").ifBlank { "Student" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "SSLC English Medium • 2026–2027",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenAdminPanel)
                            .testTag("home_admin_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Open Admin Panel",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Goal ${profile.targetPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_guest_mode_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.guest_mode_home_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(R.string.guest_mode_home_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onRequestSignIn,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("home_guest_sign_in_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.guest_sign_in_action),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Hero SSLC 2027 Exam Countdown Banner
        item {
            ExamCountdownHeroCard(
                examEpochMillis = langConfig.examDateEpochMillis,
                onStartMock = { onOpenMockTests(0) }
            )
        }

        // Compact Student Metrics Snapshot
        item {
            val syllabusPct = if (totalChapters > 0) (completedChapters * 100) / totalChapters else 0
            val avgText = if (attempts.isEmpty()) "—" else String.format(Locale.US, "%.0f%%", attempts.map { it.scorePercent }.average())
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard("Syllabus", "$syllabusPct%", "$completedChapters/$totalChapters ch", Modifier.weight(1f))
                MetricMiniCard("Mock Avg", avgText, "${attempts.size} tests", Modifier.weight(1f))
                MetricMiniCard("Streak", "${profile.studyStreakDays}d", "Daily quiz", Modifier.weight(1f))
            }
        }

        // Continue Reading Banner (if user has recently opened a PDF)
        val lastDoc = recentDocs.firstOrNull()
        if (lastDoc != null) {
            item {
                Card(
                    onClick = { onResumePdf(lastDoc) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_reading_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONTINUE READING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = lastDoc.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Resume from page ${lastDoc.lastReadPage + 1} of ${lastDoc.pageCount.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Resume reading",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Complete Study Hub Grid (All 13+ requested features)
        item {
            SectionHeader(
                title = "Study Dashboard",
                subtitle = stringResource(R.string.app_tagline)
            )
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 720.dp -> 4
                    maxWidth >= 500.dp -> 3
                    else -> 2
                }
                val rows = tiles.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                DashboardTileCard(
                                    tile = tile,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Daily Quiz Spotlight
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = WarmGold,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "DAILY CHALLENGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Today's 6-Question SSLC Quiz",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Mixed English Medium MCQs with instant explanations to sharpen recall.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onStartDailyQuiz,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = RoyalBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("start_daily_quiz_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start")
                    }
                }
            }
        }

        // Subjects Progress Carousel
        item {
            SectionHeader(
                title = "Your SSLC Subjects",
                subtitle = "${enabledSubjects.size} active subjects • Tap for chapter-wise notes & Qs"
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(enabledSubjects, key = { it.id }) { subject ->
                    val done = chapterProgress.count { it.subjectId == subject.id && it.completed }
                    SubjectProgressCard(
                        subject = subject,
                        completedCount = done,
                        onClick = { onOpenSubject(subject.id, "all") }
                    )
                }
            }
        }

        // Instagram Follow Section
        item {
            InstagramFollowCard(testTagPrefix = "home_instagram")
        }

        // Bottom Creator Credit
        item {
            CreatorCreditFooter()
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ExamCountdownHeroCard(
    examEpochMillis: Long,
    onStartMock: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val diff = (examEpochMillis - nowMillis).coerceAtLeast(0L)
    val days = diff / (24L * 3600L * 1000L)
    val hours = (diff / (3600L * 1000L)) % 24L
    val minutes = (diff / (60L * 1000L)) % 60L
    val seconds = (diff / 1000L) % 60L

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_countdown_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_study_banner_1796741494712),
                contentDescription = "SSLC 2027 study hero banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DeepNavy.copy(alpha = 0.92f),
                                RoyalBlue.copy(alpha = 0.78f),
                                RoyalBlue.copy(alpha = 0.42f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Surface(
                    color = WarmGold.copy(alpha = 0.22f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = stringResource(R.string.exam_countdown_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountdownBox(String.format(Locale.US, "%02d", days), stringResource(R.string.days_label))
                    CountdownBox(String.format(Locale.US, "%02d", hours), stringResource(R.string.hours_label))
                    CountdownBox(String.format(Locale.US, "%02d", minutes), stringResource(R.string.minutes_label))
                    CountdownBox(String.format(Locale.US, "%02d", seconds), stringResource(R.string.seconds_label))
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Target: ${formatShortDate(examEpochMillis)} • KSEAB",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onStartMock)
                            .testTag("hero_mock_cta")
                    ) {
                        Text(
                            text = "Take Mock →",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalBlue,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownBox(value: String, label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .width(62.dp)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmGold,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun MetricMiniCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = MonoFontFamily,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardTileCard(
    tile: DashboardTile,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = tile.onClick,
        modifier = modifier
            .height(106.dp)
            .testTag(tile.id),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tile.tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = tile.tint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (tile.badge != null) {
                    Surface(
                        color = tile.tint.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = tile.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = tile.tint,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SubjectProgressCard(
    subject: SslcSubject,
    completedCount: Int,
    onClick: () -> Unit
) {
    val total = subject.chapters.size.coerceAtLeast(1)
    val progress = (completedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(178.dp)
            .testTag("subject_card_${subject.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(subject.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = subjectIconFor(subject.id),
                        contentDescription = null,
                        tint = subject.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${subject.maxMarks}M",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = MonoFontFamily,
                    color = subject.accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = subject.shortName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Code ${subject.code} • $total chapters",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = subject.accentColor,
                trackColor = subject.accentColor.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$completedCount / $total revised",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
