package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_ADMIN_EMAIL = "preetamking45@gmail.com"

// Default expected Karnataka SSLC 2027 exam start: March 20, 2027 04:45 UTC (10:15 AM IST)
const val DEFAULT_EXAM_DATE_EPOCH_MILLIS = 1805517900000L

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LanguageConfig(
    @DocumentId val id: String = "languages",
    val enabledSubjectIds: List<String> = listOf(
        "first_lang_english",
        "second_lang_english",
        "kannada",
        "hindi",
        "mathematics",
        "science",
        "social_science"
    ),
    val firstLanguageLabel: String = "First Language English",
    val secondLanguageLabel: String = "Kannada / Second Language English",
    val thirdLanguageLabel: String = "Hindi",
    val examDateEpochMillis: Long = DEFAULT_EXAM_DATE_EPOCH_MILLIS,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuestionPaper(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "model", // "model" | "previous_year" | "lba"
    val subjectId: String = "mathematics",
    val chapterName: String? = null,
    val examYear: Long = 2027L,
    val modelNumber: Long = 0L, // 1..24 for model papers, 0 otherwise
    val sourceLabel: String = "official_kseab", // "official_kseab" | "school_lba" | "study_reference"
    val status: String = "published", // "published" | "draft"
    val pdfUrl: String? = null,
    val localFileName: String? = null,
    val answerKeyUrl: String? = null,
    val answerKeyText: String? = null,
    val solutionUrl: String? = null,
    val solutionText: String? = null,
    val pageCount: Long = 0L,
    val fileSizeKb: Long = 0L,
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun hasRemotePdf(): Boolean = !pdfUrl.isNullOrBlank() && pdfUrl.startsWith("https://")
    fun hasLocalFile(): Boolean = !localFileName.isNullOrBlank()
    fun hasAnswerKey(): Boolean = !answerKeyUrl.isNullOrBlank() || !answerKeyText.isNullOrBlank()
    fun hasSolution(): Boolean = !solutionUrl.isNullOrBlank() || !solutionText.isNullOrBlank()
}

@Keep
@IgnoreExtraProperties
data class StudyMaterial(
    @DocumentId val id: String = "",
    val subjectId: String = "mathematics",
    val chapterId: String = "",
    val chapterName: String = "",
    val materialType: String = "note",
    val title: String = "",
    val content: String = "",
    val answer: String? = null,
    val options: List<String>? = null,
    val correctOptionIndex: Long? = null,
    val marks: Long = 0L,
    val status: String = "published",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "SSLC Student",
    val schoolName: String? = null,
    val studentClass: String = "Class 10 (SSLC)",
    val academicYear: String = "2026-2027",
    val medium: String = "English Medium",
    val selectedFirstLang: String = "First Language English",
    val selectedSecondLang: String = "Kannada",
    val selectedThirdLang: String = "Hindi",
    val targetPercent: Long = 95L,
    val completedChaptersCount: Long = 0L,
    val totalMockTests: Long = 0L,
    val averageScorePercent: Double = 0.0,
    val studyStreakDays: Long = 1L,
    val dailyQuizLastDate: String? = null,
    val bonusPracticeUnlockedCount: Long = 0L,
    val adNonBehavioral: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "question", // "question" | "paper" | "formula" | "note"
    val itemId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val subtitle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testMode: String = "mock", // "mock" | "practice" | "lba" | "daily_quiz" | "bonus_practice"
    val subjectId: String = "",
    val subjectName: String = "",
    val title: String = "",
    val totalQuestions: Long = 0L,
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val unansweredCount: Long = 0L,
    val scorePercent: Double = 0.0,
    val durationSeconds: Long = 0L,
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: String = "Mon",
    val timeLabel: String = "06:00 AM - 07:00 AM",
    val subjectId: String = "mathematics",
    val topic: String = "",
    val durationMinutes: Long = 60L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChapterProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class PaperCategory(val wireValue: String, val label: String) {
    MODEL("model", "Model Papers"),
    PREVIOUS_YEAR("previous_year", "Previous Year"),
    LBA("lba", "LBA Papers");

    companion object {
        fun fromWire(value: String): PaperCategory =
            entries.firstOrNull { it.wireValue == value } ?: MODEL
    }
}

enum class MaterialType(val wireValue: String, val label: String, val defaultMarks: Int) {
    NOTE("note", "Chapter Notes", 0),
    IMPORTANT_Q("important_q", "Important Questions", 2),
    ONE_MARK("one_mark", "1-Mark Questions", 1),
    TWO_MARK("two_mark", "2-Mark Questions", 2),
    THREE_MARK("three_mark", "3-Mark Questions", 3),
    FOUR_MARK("four_mark", "4-Mark Questions", 4),
    MCQ("mcq", "MCQs", 1),
    FILL_BLANK("fill_blank", "Fill in the Blanks", 1),
    TRUE_FALSE("true_false", "True or False", 1),
    TEXTBOOK_SOLUTION("textbook_solution", "Textbook Solutions", 0),
    LBA_QUESTION("lba_question", "LBA Questions", 2),
    MATH_PROBLEM("math_problem", "Worked Problems", 3);

    companion object {
        fun fromWire(value: String): MaterialType =
            entries.firstOrNull { it.wireValue == value } ?: NOTE
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
