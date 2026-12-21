package com.example.data

import androidx.compose.runtime.Immutable

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class InteractionMode(val label: String) {
    PIN_DROP("Pin Drop"),
    BRUSH_AREA("Brush Paint"),
    STATE_SELECT("Select State")
}

enum class PinPointingMode(val label: String, val shortLabel: String, val description: String) {
    CENTER_CROSSHAIR(
        "Move Map to Pin",
        "Center Pin",
        "A teardrop pin stays fixed in the center with a dotted tolerance circle. Move or zoom the map (1 or 2 fingers), then tap Check."
    ),
    HOLD_TO_PIN(
        "Hold 1s to Drop Pin",
        "Hold 1s",
        "Press and hold 1 second directly on the exact spot on the map to drop your pin."
    )
}

enum class QuizInputStyle(val label: String, val shortLabel: String, val description: String) {
    CBSE_AUTO("CBSE Pattern", "CBSE", "Uses Identify (type name) for Soils, Agriculture & Minerals; Locate for Dams, Power, Industries & Lifelines; both for History"),
    LOCATE_ONLY("Locate on Map", "Locate", "Classic map pointing for every topic (Pin Hold, Brush Paint or State Tap)"),
    IDENTIFY_ONLY("Identify (Type)", "Identify", "Shows each location already marked on the map — type its name")
}

enum class QuizQuestionMode {
    LOCATE,
    IDENTIFY
}

@Immutable
data class MapPoint(
    val id: String,
    val name: String,
    val subject: String,
    val chapter: String,
    val subGroup: String,
    val state: String,
    val x: Float, // Normalized 0.0..100.0 relative to map width
    val y: Float, // Normalized 0.0..100.0 relative to map height
    val taskType: String = "Locate & Label",
    val note: String = ""
) {
    val isHistory: Boolean get() = subject.equals("History", ignoreCase = true)
    val shortName: String get() = name.substringBefore(" (").trim()

    /**
     * Exact CBSE identification-only chapters/sub-topics:
     * Ch 1 Resources & Development (Soils), Ch 4 Agriculture (Crops & Producers),
     * Ch 5 Minerals (Iron Ore, Coal, Oil Fields — NOT Power Plants).
     */
    val isIdentifyOnly: Boolean
        get() = taskType.equals("Identify", ignoreCase = true) ||
            chapter.equals("Resources and Development", ignoreCase = true) ||
            chapter.equals("Agriculture", ignoreCase = true) ||
            subGroup in IDENTIFY_ONLY_SUBGROUPS

    /**
     * History Ch 2 Nationalism in India supports BOTH Locate & Label and Identification.
     */
    val supportsBothModes: Boolean
        get() = chapter.equals("Nationalism in India", ignoreCase = true)

    val interactionMode: InteractionMode
        get() = when {
            IndiaStateMask.PRODUCER_STATES_BY_POINT_ID.containsKey(id) -> InteractionMode.STATE_SELECT
            IndiaStateMask.AREA_BRUSH_BELTS_BY_POINT_ID.containsKey(id) -> InteractionMode.BRUSH_AREA
            else -> InteractionMode.PIN_DROP
        }

    companion object {
        private val IDENTIFY_ONLY_SUBGROUPS = setOf(
            "Major Soil Types",
            "Major Crop Areas",
            "Major Producer States",
            "Iron Ore Mines",
            "Coal Mines",
            "Oil Fields"
        )
    }
}

enum class QuizMode(val title: String, val subtitle: String) {
    PRACTICE("Practice Mode", "Includes Hint button for guided recall"),
    QUICK_TEST("Quick Test", "Exam-style mode with no hints")
}

enum class QuizScopeType(val title: String) {
    SINGLE_SUBGROUP("Single Sub-Group"),
    SINGLE_CHAPTER("Single Chapter"),
    MULTI_CHAPTER("Custom Multi-Chapter"),
    FULL_SYLLABUS("Full SST Syllabus"),
    MISTAKE_BANK("Mistake Bank Only")
}

enum class HitRadiusLevel(
    val label: String,
    val radiusPercent: Float,
    val description: String
) {
    EASY("Easy", 5.0f, "Forgiving radius (5.0% of map width)"),
    MEDIUM("Medium", 3.5f, "Recommended default (3.5% of map width)"),
    STRICT("Strict", 2.2f, "Board-exam precision (2.2% of map width)")
}

@Immutable
data class QuizConfig(
    val mode: QuizMode = QuizMode.PRACTICE,
    val scopeType: QuizScopeType = QuizScopeType.SINGLE_SUBGROUP,
    val inputStyle: QuizInputStyle = QuizInputStyle.CBSE_AUTO,
    val selectedSubGroup: String = "",
    val selectedSingleChapter: String = "",
    val selectedChapters: Set<String> = emptySet(),
    val shuffleQuestions: Boolean = true
)

@Immutable
data class QuizQuestionResult(
    val point: MapPoint,
    val userX: Float,
    val userY: Float,
    val distancePercent: Float,
    val isCorrect: Boolean,
    val feedbackDetail: String = "",
    val selectedStateIds: Set<Int> = emptySet(),
    val brushStrokes: List<List<Pair<Float, Float>>> = emptyList(),
    val questionMode: QuizQuestionMode = QuizQuestionMode.LOCATE,
    val typedAnswer: String = ""
)

@Immutable
data class QuizSummary(
    val mode: QuizMode,
    val results: List<QuizQuestionResult>,
    val elapsedSeconds: Int,
    val skippedPoints: List<MapPoint> = emptyList(),
    val bestStreak: Int = 0
) {
    val totalCount: Int get() = results.size
    val correctCount: Int get() = results.count { it.isCorrect }
    val skippedCount: Int get() = skippedPoints.size
    val accuracyPercent: Int
        get() = if (totalCount == 0) 0 else (correctCount * 100) / totalCount
    val missedResults: List<QuizQuestionResult>
        get() = results.filter { !it.isCorrect }
}

@Immutable
data class ChapterStats(
    val chapter: String,
    val subject: String,
    val attempts: Int,
    val correct: Int,
    val totalSyllabusPoints: Int
) {
    val accuracyPercent: Int
        get() = if (attempts == 0) 0 else (correct * 100) / attempts
}

@Immutable
data class OverallStats(
    val totalAttempts: Int = 0,
    val totalCorrect: Int = 0,
    val mistakeCount: Int = 0,
    val totalLocations: Int = 0
) {
    val accuracyPercent: Int
        get() = if (totalAttempts == 0) 0 else (totalCorrect * 100) / totalAttempts
}

sealed interface AppScreen {
    data object Home : AppScreen
    data object Curriculum : AppScreen
    data object MistakeBank : AppScreen
    data object QuizSetup : AppScreen
    data class ExploreMap(
        val initialChapter: String,
        val initialSubGroup: String? = null,
        val highlightPointId: String? = null,
        val title: String
    ) : AppScreen
    data object QuizSession : AppScreen
    data object QuizSummaryView : AppScreen
    data object OfficialCurriculum : AppScreen
}
