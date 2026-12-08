package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.UnityAdsManager
import com.example.ads.UnityBannerAdSlot
import com.example.data.local.LocalDocumentDatabase
import com.example.data.local.LocalDocumentEntity
import com.example.data.local.PdfStorageManager
import com.example.data.remote.SslcRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.SplashScreenView
import com.example.ui.auth.signOutUser
import com.example.ui.components.CreatorCreditFooter
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AdminPaperPrefill
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExamLaunchConfig
import com.example.ui.screens.ExamSimulatorScreen
import com.example.ui.screens.ExamTipsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MathSpecialScreen
import com.example.ui.screens.PapersScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudyTimetableScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.theme.SslcMasterTheme
import com.example.ui.viewmodel.SslcViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )

        setContent {
            SslcMasterTheme {
                SslcMasterRoot(application = application)
            }
        }
    }
}

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    PAPERS("papers", R.string.nav_papers, Icons.Filled.Description, Icons.Outlined.Description, "nav_tab_papers"),
    PRACTICE("practice", R.string.nav_practice, Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_tab_practice"),
    DOWNLOADS("downloads", R.string.nav_downloads, Icons.Filled.DownloadDone, Icons.Outlined.DownloadDone, "nav_tab_downloads"),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile")
}

private sealed interface SubScreen {
    data object None : SubScreen
    data class SubjectDetail(val subjectId: String, val initialFilter: String) : SubScreen
    data object MathSpecial : SubScreen
    data class ExamSimulator(val config: ExamLaunchConfig) : SubScreen
    data class PdfViewer(val doc: LocalDocumentEntity) : SubScreen
    data object StudyTimetable : SubScreen
    data object ExamTips : SubScreen
    data class AdminPanel(val prefill: AdminPaperPrefill? = null) : SubScreen
}

@Composable
private fun SslcMasterRoot(application: Application) {
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(950L)
        showSplash = false
    }

    val firebaseReady = remember { FirebaseApp.getApps(application).isNotEmpty() }
    val authUserFlow = remember(firebaseReady) {
        callbackFlow<FirebaseUser?> {
            if (!firebaseReady) {
                trySend(null)
                awaitClose { }
                return@callbackFlow
            }
            val auth = Firebase.auth
            trySend(auth.currentUser)
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }
    val initialUser = remember(firebaseReady) {
        if (firebaseReady) Firebase.auth.currentUser else null
    }
    val currentUser by authUserFlow.collectAsStateWithLifecycle(initialValue = initialUser)
    var isGuestMode by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isGuestMode = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when {
            showSplash -> SplashScreenView()
            currentUser == null && !isGuestMode -> AuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onContinueAsGuest = { isGuestMode = true }
            )
            currentUser == null && isGuestMode -> {
                key("guest_session") {
                    val guestFactory = remember {
                        viewModelFactory {
                            initializer {
                                SslcViewModel(
                                    repository = null,
                                    localDocDao = LocalDocumentDatabase.getInstance(application).documentDao(),
                                    pdfStorage = PdfStorageManager(application),
                                    currentUserId = "",
                                    currentUserDisplayName = "Guest Student",
                                    currentUserEmail = ""
                                )
                            }
                        }
                    }
                    val guestViewModel: SslcViewModel = viewModel(
                        key = "sslc_vm_guest",
                        factory = guestFactory
                    )
                    AuthenticatedAppShell(
                        viewModel = guestViewModel,
                        onRequestSignIn = { isGuestMode = false }
                    )
                }
            }
            else -> {
                val user = currentUser!!
                key(user.uid) {
                    val factory = remember(user.uid) {
                        viewModelFactory {
                            initializer {
                                SslcViewModel(
                                    repository = SslcRepository(application),
                                    localDocDao = LocalDocumentDatabase.getInstance(application).documentDao(),
                                    pdfStorage = PdfStorageManager(application),
                                    currentUserId = user.uid,
                                    currentUserDisplayName = user.displayName.orEmpty().ifBlank { "SSLC Student" },
                                    currentUserEmail = user.email.orEmpty()
                                )
                            }
                        }
                    }
                    val sslcViewModel: SslcViewModel = viewModel(
                        key = "sslc_vm_${user.uid}",
                        factory = factory
                    )
                    AuthenticatedAppShell(
                        viewModel = sslcViewModel,
                        onRequestSignIn = { isGuestMode = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: SslcViewModel,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        UnityAdsManager.initialize(
            context = context.applicationContext,
            nonBehavioral = profile.adNonBehavioral
        )
    }

    LaunchedEffect(profile.adNonBehavioral) {
        UnityAdsManager.applyPrivacyMetadata(context, profile.adNonBehavioral)
    }

    LaunchedEffect(userMessage) {
        val msg = userMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        viewModel.clearMessage()
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var papersInitialSubTab by remember { mutableIntStateOf(0) }
    var practiceInitialSection by remember { mutableIntStateOf(0) }
    var activeSubScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }

    val openDailyQuiz: () -> Unit = {
        activeSubScreen = SubScreen.ExamSimulator(
            ExamLaunchConfig(
                mode = "daily_quiz",
                subjectId = "all",
                title = "Daily SSLC 2027 Quick Quiz",
                durationMinutes = 10
            )
        )
    }

    val openSubjectPractice: (String) -> Unit = { subjectId ->
        activeSubScreen = SubScreen.ExamSimulator(
            ExamLaunchConfig(
                mode = "practice",
                subjectId = subjectId,
                title = "Chapter Practice Test",
                durationMinutes = 20
            )
        )
    }

    val openLbaPractice: (String) -> Unit = { subjectId ->
        activeSubScreen = SubScreen.ExamSimulator(
            ExamLaunchConfig(
                mode = "lba",
                subjectId = subjectId,
                title = "LBA Practice Assessment",
                durationMinutes = 20
            )
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val sub = activeSubScreen) {
            is SubScreen.SubjectDetail -> {
                SubjectDetailScreen(
                    subjectId = sub.subjectId,
                    initialFilter = sub.initialFilter,
                    viewModel = viewModel,
                    onBack = { activeSubScreen = SubScreen.None },
                    onOpenPdf = { doc -> activeSubScreen = SubScreen.PdfViewer(doc) },
                    onStartSubjectPractice = openSubjectPractice
                )
            }

            SubScreen.MathSpecial -> {
                MathSpecialScreen(
                    viewModel = viewModel,
                    onBack = { activeSubScreen = SubScreen.None },
                    onOpenPdf = { doc -> activeSubScreen = SubScreen.PdfViewer(doc) },
                    onStartMathMock = {
                        activeSubScreen = SubScreen.ExamSimulator(
                            ExamLaunchConfig(
                                mode = "mock",
                                subjectId = "mathematics",
                                title = "Mathematics SSLC Mock Exam",
                                durationMinutes = 30
                            )
                        )
                    }
                )
            }

            is SubScreen.ExamSimulator -> {
                // Zero banner ads during active timed examinations
                ExamSimulatorScreen(
                    config = sub.config,
                    viewModel = viewModel,
                    onExit = { activeSubScreen = SubScreen.None }
                )
            }

            is SubScreen.PdfViewer -> {
                PdfViewerScreen(
                    doc = sub.doc,
                    viewModel = viewModel,
                    onBack = { activeSubScreen = SubScreen.None }
                )
            }

            SubScreen.StudyTimetable -> {
                StudyTimetableScreen(
                    viewModel = viewModel,
                    onBack = { activeSubScreen = SubScreen.None }
                )
            }

            SubScreen.ExamTips -> {
                ExamTipsScreen(onBack = { activeSubScreen = SubScreen.None })
            }

            is SubScreen.AdminPanel -> {
                AdminPanelScreen(
                    viewModel = viewModel,
                    prefill = sub.prefill,
                    onBack = { activeSubScreen = SubScreen.None }
                )
            }

            SubScreen.None -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 640.dp

                    val tabContent: @Composable (Modifier) -> Unit = { contentModifier ->
                        when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                viewModel = viewModel,
                                onOpenPapersTab = { subTab ->
                                    papersInitialSubTab = subTab
                                    currentTab = MainTab.PAPERS
                                },
                                onOpenSubject = { subjectId, filter ->
                                    activeSubScreen = SubScreen.SubjectDetail(subjectId, filter)
                                },
                                onOpenMathSpecial = {
                                    activeSubScreen = SubScreen.MathSpecial
                                },
                                onOpenMockTests = { section ->
                                    practiceInitialSection = section
                                    currentTab = MainTab.PRACTICE
                                },
                                onStartDailyQuiz = openDailyQuiz,
                                onOpenTips = { activeSubScreen = SubScreen.ExamTips },
                                onOpenTimetable = { activeSubScreen = SubScreen.StudyTimetable },
                                onOpenAdminPanel = { activeSubScreen = SubScreen.AdminPanel() },
                                onResumePdf = { doc -> activeSubScreen = SubScreen.PdfViewer(doc) },
                                onRequestSignIn = onRequestSignIn,
                                modifier = contentModifier
                            )

                            MainTab.PAPERS -> PapersScreen(
                                viewModel = viewModel,
                                initialSubTab = papersInitialSubTab,
                                onOpenPdfViewer = { doc -> activeSubScreen = SubScreen.PdfViewer(doc) },
                                onStartLbaPracticeTest = openLbaPractice,
                                onAdminUploadPrefill = { category, subjectId, year, modelNum ->
                                    activeSubScreen = SubScreen.AdminPanel(
                                        AdminPaperPrefill(category, subjectId, year, modelNum)
                                    )
                                },
                                modifier = contentModifier
                            )

                            MainTab.PRACTICE -> PracticeHubScreen(
                                viewModel = viewModel,
                                initialSection = practiceInitialSection,
                                onLaunchExam = { cfg -> activeSubScreen = SubScreen.ExamSimulator(cfg) },
                                modifier = contentModifier
                            )

                            MainTab.DOWNLOADS -> DownloadsScreen(
                                viewModel = viewModel,
                                onOpenPdf = { doc -> activeSubScreen = SubScreen.PdfViewer(doc) },
                                onOpenSubject = { subjectId ->
                                    activeSubScreen = SubScreen.SubjectDetail(subjectId, "all")
                                },
                                modifier = contentModifier
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                viewModel = viewModel,
                                onOpenAdminPanel = { activeSubScreen = SubScreen.AdminPanel() },
                                onOpenHistory = {
                                    practiceInitialSection = 2
                                    currentTab = MainTab.PRACTICE
                                },
                                onOpenDownloads = { currentTab = MainTab.DOWNLOADS },
                                onSignOut = {
                                    signOutUser(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                },
                                onExitGuestToSignIn = onRequestSignIn,
                                modifier = contentModifier
                            )
                        }
                    }

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "SSLC\n2027",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(20.dp))
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val label = stringResource(tab.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    tabContent(
                                        Modifier
                                            .fillMaxHeight()
                                            .widthIn(max = 980.dp)
                                            .fillMaxWidth()
                                    )
                                }
                                // Non-overlapping bottom banner slot (collapses to 0dp if not loaded)
                                UnityBannerAdSlot(modifier = Modifier.fillMaxWidth())
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                CreatorCreditFooter(compact = true)
                            }
                        }
                    } else {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    // Non-overlapping banner placed cleanly above bottom bar (0dp when unavailable)
                                    UnityBannerAdSlot(modifier = Modifier.fillMaxWidth())
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets(0, 0, 0, 0)
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            val label = stringResource(tab.labelRes)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag(tab.testTag)
                                            )
                                        }
                                    }
                                    CreatorCreditFooter(
                                        compact = true,
                                        modifier = Modifier.navigationBarsPadding()
                                    )
                                }
                            }
                        ) { innerPadding ->
                            tabContent(Modifier.padding(innerPadding))
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (activeSubScreen == SubScreen.None) 88.dp else 16.dp, start = 16.dp, end = 16.dp)
        )
    }
}
