package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.UnityAdsManager
import com.example.data.curriculum.KarnatakaSyllabusData
import com.example.data.curriculum.MathFormulaBank
import com.example.data.curriculum.PracticeMcq
import com.example.data.curriculum.StudyContentBank
import com.example.data.local.LocalDocumentDao
import com.example.data.local.LocalDocumentEntity
import com.example.data.local.PdfStorageManager
import com.example.data.model.AdminRecord
import com.example.data.model.BookmarkItem
import com.example.data.model.ChapterProgress
import com.example.data.model.LanguageConfig
import com.example.data.model.QuestionPaper
import com.example.data.model.StudentProfile
import com.example.data.model.StudyMaterial
import com.example.data.model.TestAttempt
import com.example.data.model.TimetableSlot
import com.example.data.model.UiState
import com.example.data.remote.SslcRepository
import com.example.data.remote.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import kotlin.math.roundToInt

class SslcViewModel(
    private val repository: SslcRepository?,
    private val localDocDao: LocalDocumentDao,
    val pdfStorage: PdfStorageManager,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String
) : ViewModel() {

    val isGuestMode: Boolean = repository == null || currentUserId.isBlank()

    private val guestProfile = MutableStateFlow(
        StudentProfile(
            userId = "",
            displayName = currentUserDisplayName.ifBlank { "Guest Student" }
        )
    )
    private val guestBookmarks = MutableStateFlow<List<BookmarkItem>>(emptyList())
    private val guestTestAttempts = MutableStateFlow<List<TestAttempt>>(emptyList())
    private val guestTimetable = MutableStateFlow<List<TimetableSlot>>(emptyList())
    private val guestChapterProgress = MutableStateFlow<List<ChapterProgress>>(emptyList())

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage: StateFlow<String?> = _userMessage.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Track study session start to enforce responsible interstitial placement
    private var studySessionStartMillis: Long = System.currentTimeMillis()

    // Two-tier Flow error unwrapping: unwraps CancellationException cause down to FirebaseFirestoreException
    private fun <T> Flow<T>.asSafeUiState(
        tag: String,
        fallbackError: String
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error [$tag]", firestoreError ?: error)
            emit(UiState.Error(friendlyFirestoreMessage(error, fallbackError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private fun <T> Flow<T>.asSafeValue(
        tag: String,
        initial: T
    ): StateFlow<T> = this
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Safe value error [$tag]", firestoreError ?: error)
            emit(initial)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val isAdmin: StateFlow<Boolean> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeIsAdmin(currentUserId).asSafeValue("isAdmin", false)
    } else {
        MutableStateFlow(false)
    }

    val admins: StateFlow<List<AdminRecord>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeAdmins(currentUserId).asSafeValue("admins", emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val languageConfig: StateFlow<LanguageConfig> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeLanguageConfig(currentUserId).asSafeValue("languageConfig", LanguageConfig())
    } else {
        MutableStateFlow(LanguageConfig())
    }

    val profileState: StateFlow<UiState<StudentProfile>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeStudentProfile(currentUserId)
            .asSafeUiState("profile", "Unable to load student profile.")
    } else {
        guestProfile.map<StudentProfile, UiState<StudentProfile>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestProfile.value))
    }

    val profile: StateFlow<StudentProfile> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeStudentProfile(currentUserId)
            .asSafeValue("profileVal", StudentProfile(userId = currentUserId, displayName = currentUserDisplayName))
    } else {
        guestProfile.asStateFlow()
    }

    val papersState: StateFlow<UiState<List<QuestionPaper>>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observePublishedPapers(currentUserId)
            .asSafeUiState("papers", "Unable to load question papers.")
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val papers: StateFlow<List<QuestionPaper>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observePublishedPapers(currentUserId).asSafeValue("papersVal", emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val studyMaterials: StateFlow<List<StudyMaterial>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observePublishedStudyMaterials(currentUserId).asSafeValue("studyMaterials", emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val bookmarks: StateFlow<List<BookmarkItem>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeBookmarks(currentUserId).asSafeValue("bookmarks", emptyList())
    } else {
        guestBookmarks.asStateFlow()
    }

    val testAttempts: StateFlow<List<TestAttempt>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeTestAttempts(currentUserId).asSafeValue("testAttempts", emptyList())
    } else {
        guestTestAttempts.asStateFlow()
    }

    val timetable: StateFlow<List<TimetableSlot>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeTimetable(currentUserId).asSafeValue("timetable", emptyList())
    } else {
        guestTimetable.asStateFlow()
    }

    val chapterProgress: StateFlow<List<ChapterProgress>> = if (repository != null && currentUserId.isNotBlank()) {
        repository.observeChapterProgress(currentUserId).asSafeValue("chapterProgress", emptyList())
    } else {
        guestChapterProgress.asStateFlow()
    }

    val localDocuments: StateFlow<List<LocalDocumentEntity>> = localDocDao.observeAllDocuments()
        .asSafeValue("localDocs", emptyList())

    val recentDocuments: StateFlow<List<LocalDocumentEntity>> = localDocDao.observeRecentDocuments()
        .asSafeValue("recentDocs", emptyList())

    init {
        if (repository != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.ensureStudentProfile(
                    userId = currentUserId,
                    defaultName = currentUserDisplayName.ifBlank { "SSLC Student" }
                )
            }
        }
    }

    fun clearMessage() {
        _userMessage.value = null
    }

    fun postMessage(msg: String) {
        _userMessage.value = msg
    }

    fun startStudySessionTimer() {
        studySessionStartMillis = System.currentTimeMillis()
    }

    fun isStudySessionEligibleForInterstitial(): Boolean {
        val elapsedMs = System.currentTimeMillis() - studySessionStartMillis
        return elapsedMs >= 60_000L // at least 1 minute of real reading before completing a study session
    }

    fun cloudMcqs(): List<PracticeMcq> {
        return studyMaterials.value
            .filter { it.materialType == "mcq" && !it.options.isNullOrEmpty() && (it.options.size >= 2) }
            .map { mat ->
                val opts = mat.options.orEmpty()
                val correct = (mat.correctOptionIndex ?: 0L).toInt().coerceIn(0, opts.lastIndex)
                PracticeMcq(
                    id = "cloud_${mat.id}",
                    subjectId = mat.subjectId,
                    chapterId = mat.chapterId,
                    question = mat.content,
                    options = opts,
                    correctIndex = correct,
                    explanation = mat.answer ?: "See chapter notes for full explanation.",
                    pool = "standard"
                )
            }
    }

    // --- BOOKMARKS ---

    fun isBookmarked(itemType: String, itemId: String): Boolean =
        bookmarks.value.any { it.itemType == itemType && it.itemId == itemId }

    fun toggleBookmark(
        itemType: String,
        itemId: String,
        subjectId: String,
        title: String,
        subtitle: String? = null
    ) {
        val current = isBookmarked(itemType, itemId)
        val repo = repository
        if (repo == null || isGuestMode) {
            if (current) {
                guestBookmarks.update { list -> list.filterNot { it.itemType == itemType && it.itemId == itemId } }
                _userMessage.value = "Removed from Bookmarks"
            } else {
                val entry = BookmarkItem(
                    id = "guest_${itemType}_${itemId}",
                    userId = "",
                    itemType = itemType,
                    itemId = itemId,
                    subjectId = subjectId,
                    title = title.trim().take(200).ifBlank { "Saved Item" },
                    subtitle = subtitle?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
                )
                guestBookmarks.update { list -> listOf(entry) + list }
                _userMessage.value = "Saved for this Guest session. Sign in to sync across devices."
            }
            return
        }
        viewModelScope.launch {
            val res = repo.toggleBookmark(
                userId = currentUserId,
                itemType = itemType,
                itemId = itemId,
                subjectId = subjectId,
                title = title,
                subtitle = subtitle,
                currentlyBookmarked = current
            )
            res.onSuccess { nowSaved ->
                _userMessage.value = if (nowSaved) "Saved to Bookmarks" else "Removed from Bookmarks"
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, "Failed to update bookmark.")
            }
        }
    }

    // --- CHAPTER PROGRESS ---

    fun toggleChapterCompleted(subjectId: String, chapterId: String) {
        val currentlyDone = chapterProgress.value.any { it.chapterId == chapterId && it.completed }
        val nextDone = !currentlyDone
        val currentTotal = chapterProgress.value.count { it.completed }
        val newTotal = if (nextDone) currentTotal + 1 else (currentTotal - 1).coerceAtLeast(0)
        val repo = repository
        if (repo == null || isGuestMode) {
            guestChapterProgress.update { list ->
                val remaining = list.filterNot { it.chapterId == chapterId }
                remaining + ChapterProgress(
                    id = chapterId,
                    userId = "",
                    subjectId = subjectId,
                    chapterId = chapterId,
                    completed = nextDone
                )
            }
            guestProfile.update { it.copy(completedChaptersCount = newTotal.toLong()) }
            _userMessage.value = if (nextDone) {
                "Chapter marked revised (Guest session)."
            } else {
                "Chapter marked in progress."
            }
            return
        }
        viewModelScope.launch {
            val res = repo.setChapterCompleted(
                userId = currentUserId,
                subjectId = subjectId,
                chapterId = chapterId,
                completed = nextDone,
                newCompletedTotal = newTotal
            )
            res.onSuccess {
                _userMessage.value = if (nextDone) "Chapter marked as revised!" else "Chapter marked in progress."
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, "Could not update chapter progress.")
            }
        }
    }

    // --- MOCK & PRACTICE TESTS ---

    fun recordCompletedTest(
        testMode: String,
        subjectId: String,
        subjectName: String,
        title: String,
        totalQuestions: Int,
        correctCount: Int,
        incorrectCount: Int,
        unansweredCount: Int,
        durationSeconds: Int
    ) {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val repo = repository
        if (repo == null || isGuestMode) {
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val scorePercent = ((correctCount.toDouble() / safeTotal.toDouble()) * 1000.0).roundToInt() / 10.0
            val attempt = TestAttempt(
                id = "guest_attempt_${System.currentTimeMillis()}",
                userId = "",
                testMode = testMode,
                subjectId = subjectId,
                subjectName = subjectName,
                title = title.trim().take(160),
                totalQuestions = safeTotal.toLong(),
                correctCount = correctCount.toLong(),
                incorrectCount = incorrectCount.toLong(),
                unansweredCount = unansweredCount.toLong(),
                scorePercent = scorePercent.coerceIn(0.0, 100.0),
                durationSeconds = durationSeconds.coerceIn(0, 18000).toLong(),
                status = "completed"
            )
            val updated = listOf(attempt) + guestTestAttempts.value
            guestTestAttempts.value = updated
            val avg = ((updated.sumOf { it.scorePercent } / updated.size) * 10.0).roundToInt() / 10.0
            guestProfile.update { current ->
                current.copy(
                    totalMockTests = updated.size.toLong(),
                    averageScorePercent = avg.coerceIn(0.0, 100.0),
                    dailyQuizLastDate = if (testMode == "daily_quiz") todayIso else current.dailyQuizLastDate,
                    studyStreakDays = if (testMode == "daily_quiz" && current.dailyQuizLastDate != todayIso) {
                        current.studyStreakDays + 1L
                    } else {
                        current.studyStreakDays
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            val res = repo.recordTestAttempt(
                userId = currentUserId,
                testMode = testMode,
                subjectId = subjectId,
                subjectName = subjectName,
                title = title,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                unansweredCount = unansweredCount,
                durationSeconds = durationSeconds,
                todayIsoDate = todayIso,
                existingAttempts = testAttempts.value
            )
            res.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, "Result displayed locally; cloud sync failed.")
            }
        }
    }

    /**
     * Called strictly inside UnityAdsShowCompletionState.COMPLETED callback.
     */
    fun grantVerifiedBonusPracticeReward() {
        val repo = repository
        if (repo == null || isGuestMode) {
            guestProfile.update { it.copy(bonusPracticeUnlockedCount = it.bonusPracticeUnlockedCount + 1L) }
            _userMessage.value = "Bonus Practice Set unlocked! Ready to start."
            return
        }
        viewModelScope.launch {
            val res = repo.incrementBonusPracticeUnlocked(currentUserId)
            res.onSuccess {
                _userMessage.value = "Bonus Practice Set unlocked! Ready to start."
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, "Reward earned, but failed to sync counter.")
            }
        }
    }

    // --- TIMETABLE ---

    fun addTimetableSlot(
        dayOfWeek: String,
        timeLabel: String,
        subjectId: String,
        topic: String,
        durationMinutes: Int
    ) {
        val repo = repository
        if (repo == null || isGuestMode) {
            val cleanTopic = topic.trim().take(140)
            val cleanTime = timeLabel.trim().take(40)
            if (cleanTopic.isEmpty()) {
                _userMessage.value = "Please enter a study topic."
                return
            }
            if (cleanTime.length < 3) {
                _userMessage.value = "Please enter a valid time slot."
                return
            }
            val slot = TimetableSlot(
                id = "guest_slot_${System.currentTimeMillis()}_${guestTimetable.value.size}",
                userId = "",
                dayOfWeek = dayOfWeek,
                timeLabel = cleanTime,
                subjectId = subjectId,
                topic = cleanTopic,
                durationMinutes = durationMinutes.coerceIn(5, 480).toLong(),
                completed = false
            )
            guestTimetable.update { list ->
                (list + slot).sortedWith(compareBy({ dayOrder(it.dayOfWeek) }, { it.timeLabel }))
            }
            _userMessage.value = "Study slot added for $dayOfWeek (Guest session)."
            return
        }
        viewModelScope.launch {
            val res = repo.addTimetableSlot(
                userId = currentUserId,
                dayOfWeek = dayOfWeek,
                timeLabel = timeLabel,
                subjectId = subjectId,
                topic = topic,
                durationMinutes = durationMinutes
            )
            res.onSuccess {
                _userMessage.value = "Study slot added for $dayOfWeek."
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, err.message ?: "Could not add slot.")
            }
        }
    }

    fun toggleTimetableSlot(slotId: String, completed: Boolean) {
        val repo = repository
        if (repo == null || isGuestMode) {
            guestTimetable.update { list ->
                list.map { if (it.id == slotId) it.copy(completed = completed) else it }
            }
            return
        }
        viewModelScope.launch {
            repo.toggleTimetableSlot(currentUserId, slotId, completed)
                .onFailure { err ->
                    _userMessage.value = friendlyFirestoreMessage(err, "Failed to update slot.")
                }
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        val repo = repository
        if (repo == null || isGuestMode) {
            guestTimetable.update { list -> list.filterNot { it.id == slotId } }
            _userMessage.value = "Study slot removed."
            return
        }
        viewModelScope.launch {
            repo.deleteTimetableSlot(currentUserId, slotId)
                .onSuccess { _userMessage.value = "Study slot removed." }
                .onFailure { err -> _userMessage.value = friendlyFirestoreMessage(err, "Failed to delete slot.") }
        }
    }

    fun createStarterTimetable() {
        val starter = listOf(
            Triple("Mon", "06:00 AM - 07:00 AM", "mathematics" to "Formula Revision & 5 Practice Problems"),
            Triple("Tue", "06:00 AM - 07:00 AM", "science" to "Physics Numericals & Diagrams"),
            Triple("Wed", "06:00 AM - 07:00 AM", "social_science" to "History Timeline & India Map Practice"),
            Triple("Thu", "06:00 AM - 07:00 AM", "first_lang_english" to "Grammar, Letter Writing & Poem Memorization"),
            Triple("Fri", "06:00 AM - 07:00 AM", "mathematics" to "Theorems (BPT, AA, Tangents) Step-by-Step"),
            Triple("Sat", "04:00 PM - 06:00 PM", "science" to "Timed Practice Test & Answer Review"),
            Triple("Sun", "09:30 AM - 12:30 PM", "mathematics" to "Weekly Revision & Mock Examination"),
        )
        val repo = repository
        if (repo == null || isGuestMode) {
            val now = System.currentTimeMillis()
            val generated = starter.mapIndexed { idx, (day, time, subTopic) ->
                TimetableSlot(
                    id = "guest_starter_${now}_$idx",
                    userId = "",
                    dayOfWeek = day,
                    timeLabel = time,
                    subjectId = subTopic.first,
                    topic = subTopic.second,
                    durationMinutes = if (day == "Sun") 180L else if (day == "Sat") 120L else 60L,
                    completed = false
                )
            }
            guestTimetable.update { existing ->
                (existing + generated).sortedWith(compareBy({ dayOrder(it.dayOfWeek) }, { it.timeLabel }))
            }
            _userMessage.value = "Created ${generated.size} weekly SSLC study slots (Guest session)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            var added = 0
            starter.forEach { (day, time, subTopic) ->
                val r = repo.addTimetableSlot(
                    userId = currentUserId,
                    dayOfWeek = day,
                    timeLabel = time,
                    subjectId = subTopic.first,
                    topic = subTopic.second,
                    durationMinutes = if (day == "Sun") 180 else if (day == "Sat") 120 else 60
                )
                if (r.isSuccess) added++
            }
            _isBusy.value = false
            _userMessage.value = if (added > 0) "Created $added weekly SSLC study slots." else "Could not create starter timetable."
        }
    }

    // --- STUDENT PROFILE & PRIVACY ---

    fun updateProfile(
        context: Context,
        displayName: String,
        schoolName: String?,
        firstLang: String,
        secondLang: String,
        thirdLang: String,
        targetPercent: Int,
        adNonBehavioral: Boolean
    ) {
        val repo = repository
        if (repo == null || isGuestMode) {
            UnityAdsManager.applyPrivacyMetadata(context, adNonBehavioral)
            val cleanName = displayName.trim().take(80).ifBlank { "Guest Student" }
            guestProfile.update { current ->
                current.copy(
                    displayName = cleanName,
                    schoolName = schoolName?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
                    selectedFirstLang = firstLang.trim().take(60).ifBlank { "First Language English" },
                    selectedSecondLang = secondLang.trim().take(60).ifBlank { "Kannada" },
                    selectedThirdLang = thirdLang.trim().take(60).ifBlank { "Hindi" },
                    targetPercent = targetPercent.coerceIn(35, 100).toLong(),
                    adNonBehavioral = adNonBehavioral
                )
            }
            _userMessage.value = "Preferences updated for this Guest session."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            UnityAdsManager.applyPrivacyMetadata(context, adNonBehavioral)
            val res = repo.updateStudentProfileSettings(
                userId = currentUserId,
                displayName = displayName,
                schoolName = schoolName,
                firstLang = firstLang,
                secondLang = secondLang,
                thirdLang = thirdLang,
                targetPercent = targetPercent,
                adNonBehavioral = adNonBehavioral
            )
            _isBusy.value = false
            res.onSuccess {
                _userMessage.value = "Student profile updated."
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, err.message ?: "Failed to update profile.")
            }
        }
    }

    private fun dayOrder(day: String): Int = when (day) {
        "Mon" -> 0; "Tue" -> 1; "Wed" -> 2; "Thu" -> 3; "Fri" -> 4; "Sat" -> 5; else -> 6
    }

    // --- PDF DOWNLOADS, IMPORT, EXPORT & READING PROGRESS ---

    fun downloadPaperPdf(paper: QuestionPaper, onReadyToOpen: ((LocalDocumentEntity) -> Unit)? = null) {
        val url = paper.pdfUrl
        if (url.isNullOrBlank()) {
            _userMessage.value = "No remote HTTPS PDF link attached to this paper."
            return
        }
        val docId = "paper_${paper.id}"
        val fileName = pdfStorage.sanitizeFileName("paper_${paper.subjectId}_${paper.examYear}_${paper.id}")
        viewModelScope.launch {
            _downloadProgress.update { it + (paper.id to 0.05f) }
            val result = pdfStorage.downloadHttpsPdf(
                url = url,
                targetFileName = fileName,
                onProgress = { p -> _downloadProgress.update { it + (paper.id to p) } }
            )
            _downloadProgress.update { it - paper.id }
            result.onSuccess { (file, pages) ->
                val existing = localDocDao.getById(docId)
                val entity = LocalDocumentEntity(
                    docId = docId,
                    title = paper.title,
                    category = paper.category,
                    subjectId = paper.subjectId,
                    examYear = paper.examYear.toInt(),
                    localFileName = file.name,
                    fileSizeBytes = file.length(),
                    pageCount = pages,
                    lastReadPage = existing?.lastReadPage ?: 0,
                    downloadedAtMillis = System.currentTimeMillis(),
                    lastOpenedAtMillis = existing?.lastOpenedAtMillis ?: 0L,
                    sourceLabel = paper.sourceLabel,
                    isOfflineDownloaded = true
                )
                localDocDao.upsert(entity)
                _userMessage.value = "Downloaded offline (${pages} pages)."
                onReadyToOpen?.invoke(entity)
            }.onFailure { err ->
                _userMessage.value = err.message ?: "Download failed. Verify HTTPS PDF link."
            }
        }
    }

    fun importLocalPdf(
        uri: Uri,
        title: String,
        category: String,
        subjectId: String,
        examYear: Int = 2027,
        onImported: ((LocalDocumentEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val docId = "local_${System.currentTimeMillis()}"
            val fileName = pdfStorage.sanitizeFileName("${subjectId}_${examYear}_${docId}")
            val res = pdfStorage.importFromSafUri(uri, fileName)
            _isBusy.value = false
            res.onSuccess { (file, pages) ->
                val entity = LocalDocumentEntity(
                    docId = docId,
                    title = title.trim().ifBlank { "Imported SSLC PDF ($examYear)" },
                    category = category,
                    subjectId = subjectId,
                    examYear = examYear,
                    localFileName = file.name,
                    fileSizeBytes = file.length(),
                    pageCount = pages,
                    lastReadPage = 0,
                    downloadedAtMillis = System.currentTimeMillis(),
                    lastOpenedAtMillis = System.currentTimeMillis(),
                    sourceLabel = "user_imported",
                    isOfflineDownloaded = true
                )
                localDocDao.upsert(entity)
                _userMessage.value = "PDF saved offline ($pages pages)."
                onImported?.invoke(entity)
            }.onFailure { err ->
                _userMessage.value = err.message ?: "Could not import selected PDF."
            }
        }
    }

    fun exportMathFormulaBookPdf(onExported: (LocalDocumentEntity) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val grouped = MathFormulaBank.formulas.groupBy { it.chapterTitle }
            val sections = grouped.map { (chapter, list) ->
                chapter to list.map { item ->
                    buildString {
                        append("• ${item.formula}")
                        if (item.notes.isNotBlank()) append("\n   Note: ${item.notes}")
                        if (!item.workedExample.isNullOrBlank()) append("\n   Example: ${item.workedExample}")
                    }
                }
            }
            val fileName = "sslc_2027_maths_formula_book.pdf"
            val res = pdfStorage.exportStudyReferencePdf(
                fileName = fileName,
                headerTitle = "SSLC 2027 Mathematics Formula Book",
                subtitle = "All 14 Karnataka State Board Chapters • English Medium Quick Reference",
                sections = sections
            )
            _isBusy.value = false
            res.onSuccess { (file, pages) ->
                val entity = LocalDocumentEntity(
                    docId = "export_math_formulas",
                    title = "Mathematics Complete Formula Book (Study Reference)",
                    category = "formula_export",
                    subjectId = "mathematics",
                    examYear = 2027,
                    localFileName = file.name,
                    fileSizeBytes = file.length(),
                    pageCount = pages,
                    lastReadPage = 0,
                    downloadedAtMillis = System.currentTimeMillis(),
                    lastOpenedAtMillis = System.currentTimeMillis(),
                    sourceLabel = "study_reference",
                    isOfflineDownloaded = true
                )
                localDocDao.upsert(entity)
                _userMessage.value = "Formula Book PDF saved offline ($pages pages)."
                onExported(entity)
            }.onFailure { err ->
                _userMessage.value = err.message ?: "Failed to export Formula Book PDF."
            }
        }
    }

    fun exportSubjectNotesPdf(subjectId: String, onExported: (LocalDocumentEntity) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val subject = KarnatakaSyllabusData.subjectById(subjectId)
            val cloudForSub = studyMaterials.value.filter { it.subjectId == subjectId }
            val curatedForSub = StudyContentBank.curatedItems.filter { it.subjectId == subjectId }
            val sections = subject.chapters.map { ch ->
                val lines = mutableListOf<String>()
                lines.add("Summary: ${ch.summary}")
                ch.keyPoints.forEach { kp -> lines.add("• $kp") }
                curatedForSub.filter { it.chapterId == ch.id }.forEach { q ->
                    lines.add("Q (${q.marks}M): ${q.content}\nAns: ${q.answer}")
                }
                cloudForSub.filter { it.chapterId == ch.id }.forEach { m ->
                    lines.add("${m.title}: ${m.content}" + (m.answer?.let { "\nAns: $it" } ?: ""))
                }
                "Ch ${ch.number}: ${ch.title} (${ch.weightageMarks} Marks)" to lines
            }
            val fileName = "sslc_2027_${subjectId}_revision_notes.pdf"
            val res = pdfStorage.exportStudyReferencePdf(
                fileName = fileName,
                headerTitle = "${subject.name} (${subject.code}) Revision Guide",
                subtitle = "Karnataka SSLC 2026–2027 • Chapter Summaries & Practice Notes",
                sections = sections
            )
            _isBusy.value = false
            res.onSuccess { (file, pages) ->
                val entity = LocalDocumentEntity(
                    docId = "export_notes_$subjectId",
                    title = "${subject.name} — Revision Notes PDF",
                    category = "note_export",
                    subjectId = subjectId,
                    examYear = 2027,
                    localFileName = file.name,
                    fileSizeBytes = file.length(),
                    pageCount = pages,
                    lastReadPage = 0,
                    downloadedAtMillis = System.currentTimeMillis(),
                    lastOpenedAtMillis = System.currentTimeMillis(),
                    sourceLabel = "study_reference",
                    isOfflineDownloaded = true
                )
                localDocDao.upsert(entity)
                _userMessage.value = "${subject.shortName} Notes PDF saved offline ($pages pages)."
                onExported(entity)
            }.onFailure { err ->
                _userMessage.value = err.message ?: "Failed to export notes PDF."
            }
        }
    }

    fun updateLastReadPage(docId: String, page: Int, totalPages: Int) {
        viewModelScope.launch {
            localDocDao.updateReadingProgress(
                docId = docId,
                page = page.coerceAtLeast(0),
                totalPages = totalPages,
                openedAt = System.currentTimeMillis()
            )
        }
    }

    fun deleteLocalDocument(doc: LocalDocumentEntity) {
        viewModelScope.launch {
            pdfStorage.deleteFile(doc.localFileName)
            localDocDao.deleteById(doc.docId)
            _userMessage.value = "Removed '${doc.title}' from offline storage."
        }
    }

    // --- ADMIN PANEL ACTIONS ---

    fun adminSavePaper(
        existingPaperId: String?,
        title: String,
        category: String,
        subjectId: String,
        chapterName: String?,
        examYear: Int,
        modelNumber: Int,
        sourceLabel: String,
        pdfUrl: String?,
        localFileUri: Uri?,
        existingLocalFileName: String?,
        answerKeyUrl: String?,
        answerKeyText: String?,
        solutionUrl: String?,
        solutionText: String?,
        onSaved: () -> Unit
    ) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator uploads require signing in with Google."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            var savedFileName = existingLocalFileName
            var pages = 0
            var sizeKb = 0

            if (localFileUri != null) {
                val targetName = pdfStorage.sanitizeFileName("admin_${category}_${subjectId}_${examYear}_${System.currentTimeMillis()}")
                val imported = pdfStorage.importFromSafUri(localFileUri, targetName)
                if (imported.isFailure) {
                    _isBusy.value = false
                    _userMessage.value = imported.exceptionOrNull()?.message ?: "Failed to read selected PDF."
                    return@launch
                }
                val (file, count) = imported.getOrThrow()
                savedFileName = file.name
                pages = count
                sizeKb = (file.length() / 1024L).toInt().coerceAtLeast(1)
            }

            if (!pdfUrl.isNullOrBlank()) {
                val urlCheck = pdfStorage.validateSafeHttpsUrl(pdfUrl)
                if (urlCheck.isFailure) {
                    _isBusy.value = false
                    _userMessage.value = urlCheck.exceptionOrNull()?.message ?: "Invalid PDF URL."
                    return@launch
                }
            }

            val res = repo.saveQuestionPaper(
                existingPaperId = existingPaperId,
                title = title,
                category = category,
                subjectId = subjectId,
                chapterName = chapterName,
                examYear = examYear,
                modelNumber = if (category == "model") modelNumber else 0,
                sourceLabel = sourceLabel,
                status = "published",
                pdfUrl = pdfUrl,
                localFileName = savedFileName,
                answerKeyUrl = answerKeyUrl,
                answerKeyText = answerKeyText,
                solutionUrl = solutionUrl,
                solutionText = solutionText,
                pageCount = pages,
                fileSizeKb = sizeKb
            )

            res.onSuccess { docId ->
                if (!savedFileName.isNullOrBlank() && pdfStorage.fileExists(savedFileName)) {
                    val f = pdfStorage.resolveConfinedFile(savedFileName)
                    localDocDao.upsert(
                        LocalDocumentEntity(
                            docId = "paper_$docId",
                            title = title.trim(),
                            category = category,
                            subjectId = subjectId,
                            examYear = examYear,
                            localFileName = f.name,
                            fileSizeBytes = f.length(),
                            pageCount = pages.takeIf { it > 0 } ?: pdfStorage.countPdfPages(f),
                            lastReadPage = 0,
                            downloadedAtMillis = System.currentTimeMillis(),
                            lastOpenedAtMillis = 0L,
                            sourceLabel = sourceLabel,
                            isOfflineDownloaded = true
                        )
                    )
                }
                _isBusy.value = false
                _userMessage.value = if (existingPaperId == null) "Question paper published!" else "Question paper updated!"
                onSaved()
            }.onFailure { err ->
                _isBusy.value = false
                _userMessage.value = friendlyFirestoreMessage(err, err.message ?: "Failed to save question paper.")
            }
        }
    }

    fun adminDeletePaper(paperId: String) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            repo.deleteQuestionPaper(paperId)
                .onSuccess { _userMessage.value = "Question paper deleted." }
                .onFailure { err -> _userMessage.value = friendlyFirestoreMessage(err, "Failed to delete paper.") }
        }
    }

    fun adminSaveStudyMaterial(
        existingId: String?,
        subjectId: String,
        chapterId: String,
        chapterName: String,
        materialType: String,
        title: String,
        content: String,
        answer: String?,
        options: List<String>?,
        correctOptionIndex: Int?,
        marks: Int,
        onSaved: () -> Unit
    ) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.saveStudyMaterial(
                existingId = existingId,
                subjectId = subjectId,
                chapterId = chapterId,
                chapterName = chapterName,
                materialType = materialType,
                title = title,
                content = content,
                answer = answer,
                options = options,
                correctOptionIndex = correctOptionIndex,
                marks = marks,
                status = "published"
            )
            _isBusy.value = false
            res.onSuccess {
                _userMessage.value = if (existingId == null) "Study material published!" else "Study material updated!"
                onSaved()
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, err.message ?: "Failed to save study material.")
            }
        }
    }

    fun adminDeleteStudyMaterial(materialId: String) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            repo.deleteStudyMaterial(materialId)
                .onSuccess { _userMessage.value = "Study material deleted." }
                .onFailure { err -> _userMessage.value = friendlyFirestoreMessage(err, "Failed to delete material.") }
        }
    }

    fun adminSaveLanguageConfig(
        enabledSubjectIds: List<String>,
        firstLangLabel: String,
        secondLangLabel: String,
        thirdLangLabel: String,
        examDateEpochMillis: Long
    ) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.saveLanguageConfig(
                enabledSubjectIds, firstLangLabel, secondLangLabel, thirdLangLabel, examDateEpochMillis
            )
            _isBusy.value = false
            res.onSuccess { _userMessage.value = "Language & exam settings saved." }
                .onFailure { err -> _userMessage.value = friendlyFirestoreMessage(err, "Failed to save configuration.") }
        }
    }

    fun adminAddDelegatedAdmin(uid: String, email: String, label: String, onDone: () -> Unit) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.addAdmin(uid, email, label)
            _isBusy.value = false
            res.onSuccess {
                _userMessage.value = "Administrator added."
                onDone()
            }.onFailure { err ->
                _userMessage.value = friendlyFirestoreMessage(err, err.message ?: "Could not add admin.")
            }
        }
    }

    fun adminRemoveDelegatedAdmin(uid: String) {
        val repo = repository
        if (repo == null || isGuestMode) {
            _userMessage.value = "Administrator actions require signing in with Google."
            return
        }
        viewModelScope.launch {
            repo.removeAdmin(uid)
                .onSuccess { _userMessage.value = "Administrator access revoked." }
                .onFailure { err -> _userMessage.value = friendlyFirestoreMessage(err, "Could not revoke admin.") }
        }
    }

    companion object {
        private const val TAG = "SslcViewModel"
    }
}
