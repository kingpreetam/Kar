package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminRecord
import com.example.data.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.model.BookmarkItem
import com.example.data.model.ChapterProgress
import com.example.data.model.DEFAULT_EXAM_DATE_EPOCH_MILLIS
import com.example.data.model.LanguageConfig
import com.example.data.model.QuestionPaper
import com.example.data.model.StudentProfile
import com.example.data.model.StudyMaterial
import com.example.data.model.TestAttempt
import com.example.data.model.TimetableSlot
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class SslcRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Always initialize with the named enterprise database ID from firebase_applet_config.xml
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun sanitizeDocId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)
            .ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- ADMIN ROLE CHECK ---

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        if (userId.isBlank()) {
            emit(false)
            return@flow
        }
        if (isBootstrappedAdmin()) {
            emit(true)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() || isBootstrappedAdmin() }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    emit(isBootstrappedAdmin())
                }
        )
    }

    fun observeAdmins(userId: String): Flow<List<AdminRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "admins"
        val query = if (isBootstrappedAdmin()) {
            db.collection("admins")
        } else {
            db.collection("admins").whereEqualTo("uid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addAdmin(targetUid: String, email: String, label: String): Result<Unit> {
        val safeUid = sanitizeDocId(targetUid.trim())
        val path = "admins/$safeUid"
        return try {
            requireUserId()
            val cleanEmail = email.trim().take(200)
            val cleanLabel = label.trim().take(80).ifBlank { "Administrator" }
            require(safeUid.isNotBlank()) { "Valid Firebase UID is required." }
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) { "Valid email is required." }
            val payload = mapOf(
                "uid" to safeUid,
                "email" to cleanEmail,
                "label" to cleanLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("admins").document(safeUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(targetUid: String): Result<Unit> {
        val safeUid = sanitizeDocId(targetUid)
        val path = "admins/$safeUid"
        return try {
            requireUserId()
            db.collection("admins").document(safeUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- GLOBAL LANGUAGE CONFIG ---

    fun observeLanguageConfig(userId: String): Flow<LanguageConfig> = flow {
        if (userId.isBlank()) {
            emit(LanguageConfig())
            return@flow
        }
        val path = "app_config/languages"
        emitAll(
            db.collection("app_config").document("languages")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(LanguageConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: LanguageConfig()
                    } else {
                        LanguageConfig()
                    }
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun saveLanguageConfig(
        enabledSubjectIds: List<String>,
        firstLangLabel: String,
        secondLangLabel: String,
        thirdLangLabel: String,
        examDateEpochMillis: Long
    ): Result<Unit> {
        val path = "app_config/languages"
        return try {
            val uid = requireUserId()
            val bounded = enabledSubjectIds.distinct().take(10)
            require(bounded.isNotEmpty()) { "At least one subject must remain enabled." }
            val safeExamDate = examDateEpochMillis.coerceIn(1767225600000L, 1893456000000L)
            val docRef = db.collection("app_config").document("languages")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "enabledSubjectIds" to bounded,
                        "firstLanguageLabel" to firstLangLabel.trim().take(80).ifBlank { "First Language English" },
                        "secondLanguageLabel" to secondLangLabel.trim().take(80).ifBlank { "Kannada" },
                        "thirdLanguageLabel" to thirdLangLabel.trim().take(80).ifBlank { "Hindi" },
                        "examDateEpochMillis" to safeExamDate,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "enabledSubjectIds" to bounded,
                        "firstLanguageLabel" to firstLangLabel.trim().take(80).ifBlank { "First Language English" },
                        "secondLanguageLabel" to secondLangLabel.trim().take(80).ifBlank { "Kannada" },
                        "thirdLanguageLabel" to thirdLangLabel.trim().take(80).ifBlank { "Hindi" },
                        "examDateEpochMillis" to safeExamDate,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- QUESTION PAPERS CATALOG ---

    fun observePublishedPapers(userId: String): Flow<List<QuestionPaper>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "papers"
        // Client query strictly matches firestore.rules allow list predicate (status == 'published')
        emitAll(
            db.collection("papers")
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snap ->
                    snap.toObjects(QuestionPaper::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<QuestionPaper> { it.examYear }
                                .thenBy { it.modelNumber }
                                .thenBy { it.title }
                        )
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveQuestionPaper(
        existingPaperId: String?,
        title: String,
        category: String,
        subjectId: String,
        chapterName: String?,
        examYear: Int,
        modelNumber: Int,
        sourceLabel: String,
        status: String,
        pdfUrl: String?,
        localFileName: String?,
        answerKeyUrl: String?,
        answerKeyText: String?,
        solutionUrl: String?,
        solutionText: String?,
        pageCount: Int,
        fileSizeKb: Int
    ): Result<String> {
        val docRef = if (existingPaperId.isNullOrBlank()) {
            db.collection("papers").document()
        } else {
            db.collection("papers").document(sanitizeDocId(existingPaperId))
        }
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(180)
            require(cleanTitle.length >= 2) { "Paper title must be at least 2 characters." }
            val cleanPdfUrl = pdfUrl?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }
            if (cleanPdfUrl != null) {
                require(cleanPdfUrl.startsWith("https://")) { "PDF URL must start with https://" }
            }
            val cleanKeyUrl = answerKeyUrl?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }
            if (cleanKeyUrl != null) {
                require(cleanKeyUrl.startsWith("https://")) { "Answer key URL must start with https://" }
            }
            val cleanSolUrl = solutionUrl?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }
            if (cleanSolUrl != null) {
                require(cleanSolUrl.startsWith("https://")) { "Solution URL must start with https://" }
            }

            val baseFields = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "category" to category,
                "subjectId" to subjectId,
                "chapterName" to chapterName?.trim()?.take(140)?.takeIf { it.isNotEmpty() },
                "examYear" to examYear.coerceIn(2017, 2027).toLong(),
                "modelNumber" to modelNumber.coerceIn(0, 24).toLong(),
                "sourceLabel" to sourceLabel,
                "status" to status,
                "pdfUrl" to cleanPdfUrl,
                "localFileName" to localFileName?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "answerKeyUrl" to cleanKeyUrl,
                "answerKeyText" to answerKeyText?.trim()?.take(12000)?.takeIf { it.isNotEmpty() },
                "solutionUrl" to cleanSolUrl,
                "solutionText" to solutionText?.trim()?.take(15000)?.takeIf { it.isNotEmpty() },
                "pageCount" to pageCount.coerceIn(0, 500).toLong(),
                "fileSizeKb" to fileSizeKb.coerceIn(0, 102400).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (existingPaperId.isNullOrBlank()) {
                baseFields["uploadedBy"] = uid
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                val cleanPayload = baseFields.filterValues { it != null } as Map<String, Any>
                docRef.set(cleanPayload).await()
            } else {
                // Partial update preserves createdAt and uploadedBy
                val updatePayload = mutableMapOf<String, Any?>()
                baseFields.forEach { (k, v) ->
                    updatePayload[k] = v ?: FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingPaperId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteQuestionPaper(paperId: String): Result<Unit> {
        val safeId = sanitizeDocId(paperId)
        val path = "papers/$safeId"
        return try {
            requireUserId()
            db.collection("papers").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN-MANAGED STUDY MATERIALS ---

    fun observePublishedStudyMaterials(userId: String): Flow<List<StudyMaterial>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "study_materials"
        emitAll(
            db.collection("study_materials")
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyMaterial::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveStudyMaterial(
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
        status: String = "published"
    ): Result<String> {
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("study_materials").document()
        } else {
            db.collection("study_materials").document(sanitizeDocId(existingId))
        }
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(200)
            val cleanContent = content.trim().take(15000)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanContent.length >= 2) { "Content must be at least 2 characters." }

            val cleanOptions = options?.map { it.trim() }?.filter { it.isNotEmpty() }?.take(6)
            val fields = mutableMapOf<String, Any?>(
                "subjectId" to subjectId,
                "chapterId" to chapterId.trim().take(100),
                "chapterName" to chapterName.trim().take(140),
                "materialType" to materialType,
                "title" to cleanTitle,
                "content" to cleanContent,
                "answer" to answer?.trim()?.take(10000)?.takeIf { it.isNotEmpty() },
                "options" to cleanOptions?.takeIf { it.isNotEmpty() },
                "correctOptionIndex" to correctOptionIndex?.coerceIn(-1, 5)?.toLong(),
                "marks" to marks.coerceIn(0, 10).toLong(),
                "status" to status,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (existingId.isNullOrBlank()) {
                fields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                val payload = fields.filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>()
                fields.forEach { (k, v) -> updatePayload[k] = v ?: FieldValue.delete() }
                docRef.update(updatePayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteStudyMaterial(materialId: String): Result<Unit> {
        val safeId = sanitizeDocId(materialId)
        val path = "study_materials/$safeId"
        return try {
            requireUserId()
            db.collection("study_materials").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE STUDENT PROFILE ---

    suspend fun ensureStudentProfile(userId: String, defaultName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val cleanName = defaultName.trim().take(80).ifBlank { "SSLC Student" }
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "studentClass" to "Class 10 (SSLC)",
                    "academicYear" to "2026-2027",
                    "medium" to "English Medium",
                    "selectedFirstLang" to "First Language English",
                    "selectedSecondLang" to "Kannada",
                    "selectedThirdLang" to "Hindi",
                    "targetPercent" to 95L,
                    "completedChaptersCount" to 0L,
                    "totalMockTests" to 0L,
                    "averageScorePercent" to 0.0,
                    "studyStreakDays" to 1L,
                    "bonusPracticeUnlockedCount" to 0L,
                    "adNonBehavioral" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeStudentProfile(userId: String): Flow<StudentProfile> = flow {
        if (userId.isBlank()) {
            emit(StudentProfile())
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: StudentProfile(userId = userId)
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun updateStudentProfileSettings(
        userId: String,
        displayName: String,
        schoolName: String?,
        firstLang: String,
        secondLang: String,
        thirdLang: String,
        targetPercent: Int,
        adNonBehavioral: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Student name cannot be empty." }
            val updateMap = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "schoolName" to (schoolName?.trim()?.take(120)?.takeIf { it.isNotEmpty() } ?: FieldValue.delete()),
                "selectedFirstLang" to firstLang.trim().take(60).ifBlank { "First Language English" },
                "selectedSecondLang" to secondLang.trim().take(60).ifBlank { "Kannada" },
                "selectedThirdLang" to thirdLang.trim().take(60).ifBlank { "Hindi" },
                "targetPercent" to targetPercent.coerceIn(35, 100).toLong(),
                "adNonBehavioral" to adNonBehavioral,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(userId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementBonusPracticeUnlocked(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "bonusPracticeUnlockedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- BOOKMARKS ---

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun toggleBookmark(
        userId: String,
        itemType: String,
        itemId: String,
        subjectId: String,
        title: String,
        subtitle: String?,
        currentlyBookmarked: Boolean
    ): Result<Boolean> {
        val docId = sanitizeDocId("${itemType}_${itemId}")
        val path = "users/$userId/bookmarks/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(userId).collection("bookmarks").document(docId)
            if (currentlyBookmarked) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to userId,
                    "itemType" to itemType,
                    "itemId" to itemId.take(140),
                    "subjectId" to subjectId.take(60),
                    "title" to title.trim().take(200).ifBlank { "Saved Item" },
                    "subtitle" to subtitle?.trim()?.take(240)?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                ref.set(payload as Map<String, Any>).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- TEST ATTEMPTS ---

    fun observeTestAttempts(userId: String): Flow<List<TestAttempt>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/test_attempts"
        emitAll(
            db.collection("users").document(userId).collection("test_attempts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TestAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun recordTestAttempt(
        userId: String,
        testMode: String,
        subjectId: String,
        subjectName: String,
        title: String,
        totalQuestions: Int,
        correctCount: Int,
        incorrectCount: Int,
        unansweredCount: Int,
        durationSeconds: Int,
        todayIsoDate: String?,
        existingAttempts: List<TestAttempt>
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("test_attempts").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val scorePercent = ((correctCount.toDouble() / safeTotal.toDouble()) * 1000.0).roundToInt() / 10.0
            val payload = mapOf(
                "userId" to userId,
                "testMode" to testMode,
                "subjectId" to subjectId.take(60),
                "subjectName" to subjectName.take(80),
                "title" to title.trim().take(160),
                "totalQuestions" to safeTotal.toLong(),
                "correctCount" to correctCount.toLong(),
                "incorrectCount" to incorrectCount.toLong(),
                "unansweredCount" to unansweredCount.toLong(),
                "scorePercent" to scorePercent.coerceIn(0.0, 100.0),
                "durationSeconds" to durationSeconds.coerceIn(0, 18000).toLong(),
                "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            // Recompute profile aggregate metrics cleanly
            val newTotalCount = existingAttempts.size + 1
            val avg = ((existingAttempts.sumOf { it.scorePercent } + scorePercent) / newTotalCount * 10.0)
                .roundToInt() / 10.0
            val statsUpdate = mutableMapOf<String, Any>(
                "totalMockTests" to newTotalCount.toLong(),
                "averageScorePercent" to avg.coerceIn(0.0, 100.0),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (testMode == "daily_quiz" && !todayIsoDate.isNullOrBlank()) {
                statsUpdate["dailyQuizLastDate"] = todayIsoDate.take(20)
                statsUpdate["studyStreakDays"] = FieldValue.increment(1L)
            }
            runCatching {
                db.collection("users").document(userId).update(statsUpdate).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PERSONAL STUDY TIMETABLE ---

    fun observeTimetable(userId: String): Flow<List<TimetableSlot>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/timetable"
        emitAll(
            db.collection("users").document(userId).collection("timetable")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TimetableSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ dayOrder(it.dayOfWeek) }, { it.timeLabel }))
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addTimetableSlot(
        userId: String,
        dayOfWeek: String,
        timeLabel: String,
        subjectId: String,
        topic: String,
        durationMinutes: Int
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("timetable").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanTopic = topic.trim().take(140)
            val cleanTime = timeLabel.trim().take(40)
            require(cleanTopic.isNotEmpty()) { "Please enter a study topic." }
            require(cleanTime.length >= 3) { "Please enter a valid time slot." }
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "dayOfWeek" to dayOfWeek,
                    "timeLabel" to cleanTime,
                    "subjectId" to subjectId,
                    "topic" to cleanTopic,
                    "durationMinutes" to durationMinutes.coerceIn(5, 480).toLong(),
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTimetableSlot(userId: String, slotId: String, completed: Boolean): Result<Unit> {
        val safeId = sanitizeDocId(slotId)
        val path = "users/$userId/timetable/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("timetable").document(safeId)
                .update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetableSlot(userId: String, slotId: String): Result<Unit> {
        val safeId = sanitizeDocId(slotId)
        val path = "users/$userId/timetable/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("timetable").document(safeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CHAPTER PROGRESS ---

    fun observeChapterProgress(userId: String): Flow<List<ChapterProgress>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/chapter_progress"
        emitAll(
            db.collection("users").document(userId).collection("chapter_progress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChapterProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun setChapterCompleted(
        userId: String,
        subjectId: String,
        chapterId: String,
        completed: Boolean,
        newCompletedTotal: Int
    ): Result<Unit> {
        val safeId = sanitizeDocId(chapterId)
        val path = "users/$userId/chapter_progress/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val ref = db.collection("users").document(userId).collection("chapter_progress").document(safeId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to userId,
                        "subjectId" to subjectId,
                        "chapterId" to safeId,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            runCatching {
                db.collection("users").document(userId).update(
                    mapOf(
                        "completedChaptersCount" to newCompletedTotal.coerceIn(0, 500).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun dayOrder(day: String): Int = when (day) {
        "Mon" -> 0; "Tue" -> 1; "Wed" -> 2; "Thu" -> 3; "Fri" -> 4; "Sat" -> 5; else -> 6
    }

    companion object {
        fun defaultExamMillis(): Long = DEFAULT_EXAM_DATE_EPOCH_MILLIS
    }
}
