package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffects
import com.example.data.AnswerMatcher
import com.example.data.AppScreen
import com.example.data.AppThemeMode
import com.example.data.ChapterStats
import com.example.data.HitRadiusLevel
import com.example.data.IndiaStateMask
import com.example.data.InteractionMode
import com.example.data.MapBitmapCache
import com.example.data.MapDataLoader
import com.example.data.MapPoint
import com.example.data.OverallStats
import com.example.data.PinPointingMode
import com.example.data.QuizConfig
import com.example.data.QuizInputStyle
import com.example.data.QuizMode
import com.example.data.QuizQuestionMode
import com.example.data.QuizQuestionResult
import com.example.data.QuizScopeType
import com.example.data.QuizSummary
import com.example.data.local.AppDatabase
import com.example.data.local.ProgressRepository
import com.example.data.local.SettingsPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class QuizSessionState(
    val mode: QuizMode = QuizMode.PRACTICE,
    val inputStyle: QuizInputStyle = QuizInputStyle.CBSE_AUTO,
    val queue: List<MapPoint> = emptyList(),
    val questionModes: List<QuizQuestionMode> = emptyList(),
    val currentIndex: Int = 0,
    val lastAttempt: QuizQuestionResult? = null,
    val results: List<QuizQuestionResult> = emptyList(),
    val skippedPoints: List<MapPoint> = emptyList(),
    val requeuedIds: Set<String> = emptySet(),
    val streakCount: Int = 0,
    val bestStreak: Int = 0,
    val hintRevealed: Boolean = false,
    val elapsedSeconds: Int = 0
) {
    val currentPoint: MapPoint? get() = queue.getOrNull(currentIndex)
    val currentQuestionMode: QuizQuestionMode
        get() = questionModes.getOrNull(currentIndex) ?: QuizQuestionMode.LOCATE
    val isAnswered: Boolean get() = lastAttempt != null
    val isLastQuestion: Boolean get() = currentIndex >= queue.lastIndex
    val correctCount: Int get() = results.count { it.isCorrect }
    val progressFraction: Float
        get() = if (queue.isEmpty()) 0f else ((currentIndex + if (isAnswered) 1 else 0).toFloat() / queue.size).coerceIn(0f, 1f)
    val progressLabel: String get() = if (queue.isEmpty()) "0 / 0" else "${currentIndex + 1} / ${queue.size}"
}

class MapMasterViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProgressRepository(AppDatabase.getInstance(application).progressDao())
    private val settings = SettingsPreferences(application)

    private val _allPoints = MutableStateFlow<List<MapPoint>>(emptyList())
    val allPoints: StateFlow<List<MapPoint>> = _allPoints.asStateFlow()

    private val _stateMaskReady = MutableStateFlow(false)
    val stateMaskReady: StateFlow<Boolean> = _stateMaskReady.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.Home))
    val currentScreen: StateFlow<AppScreen> = _backStack
        .map { it.lastOrNull() ?: AppScreen.Home }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppScreen.Home)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _quizConfig = MutableStateFlow(QuizConfig(inputStyle = QuizInputStyle.CBSE_AUTO))
    val quizConfig: StateFlow<QuizConfig> = _quizConfig.asStateFlow()

    private val _quizSession = MutableStateFlow(QuizSessionState())
    val quizSession: StateFlow<QuizSessionState> = _quizSession.asStateFlow()

    private val _lastSummary = MutableStateFlow<QuizSummary?>(null)
    val lastSummary: StateFlow<QuizSummary?> = _lastSummary.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _aboutOpen = MutableStateFlow(false)
    val aboutOpen: StateFlow<Boolean> = _aboutOpen.asStateFlow()

    private var timerJob: Job? = null

    val hitRadiusLevel: StateFlow<HitRadiusLevel> = settings.hitRadiusLevel
    val defaultShowLabels: StateFlow<Boolean> = settings.defaultShowLabels
    val themeMode: StateFlow<AppThemeMode> = settings.themeMode
    val soundEnabled: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val hapticsEnabled: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val studentName: StateFlow<String> = settings.studentName
    val showQuizTimer: StateFlow<Boolean> = settings.showQuizTimer
    val autoRetrySkipped: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val keepScreenOn: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val disclaimerAccepted: StateFlow<Boolean> = settings.disclaimerAccepted
    val immersiveFullscreen: StateFlow<Boolean> = settings.immersiveFullscreen
    val autoHideKeyboard: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
    val quizInputStyle: StateFlow<QuizInputStyle> = MutableStateFlow(QuizInputStyle.CBSE_AUTO).asStateFlow()
    val pinPointingMode: StateFlow<PinPointingMode> = settings.pinPointingMode

    val mistakeIds: StateFlow<Set<String>> = repository.mistakesFlow
        .map { list -> list.map { it.pointId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val mistakePoints: StateFlow<List<MapPoint>> = combine(_allPoints, mistakeIds) { points, ids ->
        if (ids.isEmpty()) emptyList() else points.filter { it.id in ids }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<MapPoint>> = combine(_allPoints, _searchQuery) { points, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) emptyList()
        else points.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.chapter.contains(trimmed, ignoreCase = true) ||
                it.subGroup.contains(trimmed, ignoreCase = true) ||
                (it.interactionMode != InteractionMode.BRUSH_AREA &&
                    it.state.contains(trimmed, ignoreCase = true))
        }.take(12)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapterList: StateFlow<List<Pair<String, String>>> = _allPoints.map { points ->
        points.map { it.subject to it.chapter }.distinct()
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subGroupList: StateFlow<List<Triple<String, String, String>>> = _allPoints.map { points ->
        points.map { Triple(it.subject, it.chapter, it.subGroup) }.distinct()
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapterStats: StateFlow<List<ChapterStats>> = combine(
        _allPoints,
        repository.chapterMasteryFlow
    ) { points, masteryList ->
        val masteryMap = masteryList.associateBy { it.chapter }
        points.groupBy { it.chapter }.map { (chapter, chapterPoints) ->
            val entity = masteryMap[chapter]
            ChapterStats(
                chapter = chapter,
                subject = chapterPoints.firstOrNull()?.subject ?: "Geography",
                attempts = entity?.totalAttempts ?: 0,
                correct = entity?.correctAttempts ?: 0,
                totalSyllabusPoints = chapterPoints.size
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overallStats: StateFlow<OverallStats> = combine(
        _allPoints,
        mistakeIds,
        repository.chapterMasteryFlow
    ) { points, mistakes, masteryList ->
        OverallStats(
            totalAttempts = masteryList.sumOf { it.totalAttempts },
            totalCorrect = masteryList.sumOf { it.correctAttempts },
            mistakeCount = mistakes.size,
            totalLocations = points.size
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallStats())

    @Volatile
    private var mapWarmupStarted = false

    init {
        SoundEffects.enabled = true
        // 1. Initialize SoundPool immediately on its own IO coroutine so taps have sound right away
        SoundEffects.init(application)

        // 2. Publish the tiny 31KB syllabus list first so Home opens instantly with zero blocking
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = MapDataLoader.loadPoints(application)
            val firstChapter = loaded.firstOrNull()?.chapter.orEmpty()
            val firstSubGroup = loaded.firstOrNull()?.subGroup.orEmpty()
            _allPoints.value = loaded
            _quizConfig.value = _quizConfig.value.copy(
                selectedSingleChapter = firstChapter,
                selectedSubGroup = firstSubGroup,
                selectedChapters = if (firstChapter.isNotEmpty()) setOf(firstChapter) else emptySet()
            )
            // Wait until the initial UI settles smoothly before warming heavy bitmap assets
            delay(1400L)
            ensureMapAssetsLoaded()
        }
    }

    fun ensureMapAssetsLoaded() {
        if (mapWarmupStarted) return
        mapWarmupStarted = true
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val maskJob = async { IndiaStateMask.ensureLoaded(app) }
            val mapJob = async { MapBitmapCache.loadBlocking(app) }
            maskJob.await()
            _stateMaskReady.value = true
            mapJob.await()
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen is AppScreen.ExploreMap || screen is AppScreen.QuizSession) {
            ensureMapAssetsLoaded()
        }
        SoundEffects.playNav()
        _backStack.value = _backStack.value + screen
    }

    fun popBack() {
        val stack = _backStack.value
        if (stack.size > 1) {
            SoundEffects.playBack()
            if (stack.last() == AppScreen.QuizSession) stopTimer()
            _backStack.value = stack.dropLast(1)
        }
    }

    fun goHome() {
        SoundEffects.playNav()
        stopTimer()
        _backStack.value = listOf(AppScreen.Home)
    }

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun openPointOnMap(point: MapPoint) {
        _searchQuery.value = ""
        SoundEffects.playNav()
        navigateTo(
            AppScreen.ExploreMap(
                initialChapter = point.chapter,
                initialSubGroup = point.subGroup,
                highlightPointId = point.id,
                title = point.subGroup
            )
        )
    }

    fun openSettings(open: Boolean) {
        if (open) SoundEffects.playNav() else SoundEffects.playBack()
        _settingsOpen.value = open
    }

    fun openAbout(open: Boolean) {
        if (open) SoundEffects.playInfo() else SoundEffects.playBack()
        _aboutOpen.value = open
    }

    fun setHitRadiusLevel(level: HitRadiusLevel) {
        SoundEffects.playToggle(true)
        settings.setHitRadiusLevel(level)
    }

    fun setDefaultShowLabels(show: Boolean) {
        SoundEffects.playToggle(show)
        settings.setDefaultShowLabels(show)
    }

    fun setThemeMode(mode: AppThemeMode) {
        SoundEffects.playToggle(true)
        settings.setThemeMode(mode)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        SoundEffects.playToggle(enabled)
        settings.setHapticsEnabled(enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        settings.setSoundEnabled(enabled)
        SoundEffects.enabled = enabled
        if (enabled) SoundEffects.playToggle(true)
    }

    fun setStudentName(name: String) {
        SoundEffects.playSubmit()
        settings.setStudentName(name)
    }

    fun setShowQuizTimer(show: Boolean) {
        SoundEffects.playToggle(show)
        settings.setShowQuizTimer(show)
    }

    fun setAutoRetrySkipped(enabled: Boolean) {
        SoundEffects.playToggle(enabled)
        settings.setAutoRetrySkipped(enabled)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        SoundEffects.playToggle(enabled)
        settings.setKeepScreenOn(enabled)
    }

    fun setDisclaimerAccepted(accepted: Boolean) {
        settings.setDisclaimerAccepted(accepted)
    }

    fun setImmersiveFullscreen(enabled: Boolean) {
        SoundEffects.playToggle(enabled)
        settings.setImmersiveFullscreen(enabled)
    }

    fun setAutoHideKeyboard(enabled: Boolean) {
        SoundEffects.playToggle(enabled)
        settings.setAutoHideKeyboard(enabled)
    }

    fun setQuizInputStyle(style: QuizInputStyle) {
        SoundEffects.playToggle(true)
        settings.setQuizInputStyle(style)
        _quizConfig.value = _quizConfig.value.copy(inputStyle = style)
    }

    fun setPinPointingMode(mode: PinPointingMode) {
        SoundEffects.playToggle(true)
        settings.setPinPointingMode(mode)
    }

    fun updateQuizMode(mode: QuizMode) {
        SoundEffects.playToggle(true)
        _quizConfig.value = _quizConfig.value.copy(mode = mode)
    }

    fun updateQuizInputStyleInSetup(style: QuizInputStyle) {
        SoundEffects.playToggle(true)
        _quizConfig.value = _quizConfig.value.copy(inputStyle = style)
    }

    fun updateScopeType(scopeType: QuizScopeType) {
        SoundEffects.playToggle(true)
        _quizConfig.value = _quizConfig.value.copy(scopeType = scopeType)
    }

    fun selectSingleChapter(chapter: String) {
        SoundEffects.playTap()
        _quizConfig.value = _quizConfig.value.copy(selectedSingleChapter = chapter)
    }

    fun selectSubGroup(subGroup: String) {
        SoundEffects.playTap()
        _quizConfig.value = _quizConfig.value.copy(selectedSubGroup = subGroup)
    }

    fun toggleMultiChapter(chapter: String) {
        val current = _quizConfig.value.selectedChapters
        val adding = chapter !in current
        SoundEffects.playToggle(adding)
        val updated = if (adding) current + chapter else current - chapter
        _quizConfig.value = _quizConfig.value.copy(selectedChapters = updated)
    }

    fun setShuffleQuestions(shuffle: Boolean) {
        SoundEffects.playToggle(shuffle)
        _quizConfig.value = _quizConfig.value.copy(shuffleQuestions = shuffle)
    }

    fun resolveQuizQueue(config: QuizConfig = _quizConfig.value): List<MapPoint> {
        val points = _allPoints.value
        val base = when (config.scopeType) {
            QuizScopeType.SINGLE_SUBGROUP -> points.filter { it.subGroup == config.selectedSubGroup }
            QuizScopeType.SINGLE_CHAPTER -> points.filter { it.chapter == config.selectedSingleChapter }
            QuizScopeType.MULTI_CHAPTER -> points.filter { it.chapter in config.selectedChapters }
            QuizScopeType.FULL_SYLLABUS -> points
            QuizScopeType.MISTAKE_BANK -> {
                val ids = mistakeIds.value
                points.filter { it.id in ids }
            }
        }
        return if (config.shuffleQuestions) base.shuffled() else base
    }

    fun startConfiguredQuiz() {
        val queue = resolveQuizQueue(_quizConfig.value)
        if (queue.isEmpty()) return
        SoundEffects.playSubmit()
        launchSession(queue, _quizConfig.value.mode, _quizConfig.value.inputStyle)
    }

    fun startQuickChapterPractice(chapter: String, mode: QuizMode = QuizMode.PRACTICE) {
        val queue = _allPoints.value.filter { it.chapter == chapter }.shuffled()
        if (queue.isEmpty()) return
        SoundEffects.playSubmit()
        launchSession(queue, mode, QuizInputStyle.CBSE_AUTO)
    }

    fun startQuickSubGroupPractice(subGroup: String, mode: QuizMode = QuizMode.PRACTICE) {
        val queue = _allPoints.value.filter { it.subGroup == subGroup }.shuffled()
        if (queue.isEmpty()) return
        SoundEffects.playSubmit()
        launchSession(queue, mode, QuizInputStyle.CBSE_AUTO)
    }

    fun startMistakeRevision(mode: QuizMode = QuizMode.PRACTICE) {
        val ids = mistakeIds.value
        val queue = _allPoints.value.filter { it.id in ids }.shuffled()
        if (queue.isEmpty()) return
        SoundEffects.playSubmit()
        launchSession(queue, mode, QuizInputStyle.CBSE_AUTO)
    }

    fun startRetryMissed(missed: List<MapPoint>, mode: QuizMode) {
        if (missed.isEmpty()) return
        SoundEffects.playSubmit()
        launchSession(missed.shuffled(), mode, QuizInputStyle.CBSE_AUTO)
    }

    private fun resolveQuestionModes(queue: List<MapPoint>, style: QuizInputStyle): List<QuizQuestionMode> {
        var historyToggle = 0
        return queue.map { pt ->
            when (style) {
                QuizInputStyle.LOCATE_ONLY -> QuizQuestionMode.LOCATE
                QuizInputStyle.IDENTIFY_ONLY -> QuizQuestionMode.IDENTIFY
                QuizInputStyle.CBSE_AUTO -> when {
                    pt.isIdentifyOnly -> QuizQuestionMode.IDENTIFY
                    pt.supportsBothModes -> {
                        // Nationalism in India supports BOTH Locate & Identify — alternate evenly
                        val m = if (historyToggle % 2 == 0) QuizQuestionMode.IDENTIFY else QuizQuestionMode.LOCATE
                        historyToggle++
                        m
                    }
                    else -> QuizQuestionMode.LOCATE
                }
            }
        }
    }

    private fun launchSession(queue: List<MapPoint>, mode: QuizMode, style: QuizInputStyle) {
        ensureMapAssetsLoaded()
        _quizSession.value = QuizSessionState(
            mode = mode,
            inputStyle = style,
            queue = queue,
            questionModes = resolveQuestionModes(queue, style),
            currentIndex = 0,
            lastAttempt = null,
            results = emptyList(),
            hintRevealed = false,
            elapsedSeconds = 0
        )
        startTimer()
        _backStack.value = _backStack.value.filterNot {
            it == AppScreen.QuizSummaryView || it == AppScreen.QuizSession
        } + AppScreen.QuizSession
    }

    fun revealHint() {
        val current = _quizSession.value
        if (current.mode == QuizMode.PRACTICE && !current.isAnswered) {
            SoundEffects.playHint()
            _quizSession.value = current.copy(hintRevealed = true)
        }
    }

    /**
     * Skips the current question without penalizing accuracy or adding to Mistake Bank.
     * If "Auto-Retry Skipped" is enabled, moves the item to the end of the queue once.
     */
    fun skipCurrentQuestion() {
        val state = _quizSession.value
        val target = state.currentPoint ?: return
        val targetMode = state.currentQuestionMode
        if (state.isAnswered) return
        SoundEffects.playSkip()

        val shouldRequeue = autoRetrySkipped.value && target.id !in state.requeuedIds && state.queue.size > 1
        val updatedQueue = if (shouldRequeue) state.queue + target else state.queue
        val updatedModes = if (shouldRequeue) state.questionModes + targetMode else state.questionModes
        val updatedRequeued = if (shouldRequeue) state.requeuedIds + target.id else state.requeuedIds
        val updatedSkipped = if (shouldRequeue) {
            state.skippedPoints
        } else {
            if (state.skippedPoints.any { it.id == target.id }) state.skippedPoints
            else state.skippedPoints + target
        }

        val isAtEnd = state.currentIndex >= updatedQueue.lastIndex
        if (isAtEnd) {
            stopTimer()
            val summary = QuizSummary(
                mode = state.mode,
                results = state.results,
                elapsedSeconds = state.elapsedSeconds,
                skippedPoints = updatedSkipped,
                bestStreak = state.bestStreak
            )
            _lastSummary.value = summary
            _backStack.value = _backStack.value.dropLast(1) + AppScreen.QuizSummaryView
        } else {
            _quizSession.value = state.copy(
                queue = updatedQueue,
                questionModes = updatedModes,
                currentIndex = state.currentIndex + 1,
                skippedPoints = updatedSkipped,
                requeuedIds = updatedRequeued,
                streakCount = 0,
                lastAttempt = null,
                hintRevealed = false
            )
        }
    }

    fun submitIdentifyAnswer(rawAnswer: String) {
        val state = _quizSession.value
        val target = state.currentPoint ?: return
        if (state.isAnswered) return
        val trimmed = rawAnswer.trim()
        if (trimmed.isEmpty()) return

        val isCorrect = AnswerMatcher.isMatch(trimmed, target)
        if (isCorrect) SoundEffects.playCorrect() else SoundEffects.playWrong()

        val displayLocation = if (target.interactionMode == InteractionMode.BRUSH_AREA) {
            target.name
        } else {
            "${target.name} • ${target.state}"
        }
        val result = QuizQuestionResult(
            point = target,
            userX = target.x,
            userY = target.y,
            distancePercent = 0f,
            isCorrect = isCorrect,
            feedbackDetail = if (isCorrect) {
                "Answer: $displayLocation"
            } else {
                "You wrote \"$trimmed\" • Correct: $displayLocation"
            },
            questionMode = QuizQuestionMode.IDENTIFY,
            typedAnswer = trimmed
        )
        recordAndApplyResult(state, target, result)
    }

    fun submitPinDrop(normX: Float, normY: Float) {
        val state = _quizSession.value
        val target = state.currentPoint ?: return
        if (state.isAnswered) return

        val distance = hypot(normX - target.x, normY - target.y)
        val isCorrect = distance <= hitRadiusLevel.value.radiusPercent
        if (isCorrect) SoundEffects.playCorrect() else SoundEffects.playWrong()

        val result = QuizQuestionResult(
            point = target,
            userX = normX,
            userY = normY,
            distancePercent = distance,
            isCorrect = isCorrect,
            feedbackDetail = if (isCorrect) {
                "${target.state} • ${"%.1f".format(distance)}% away"
            } else {
                "Green pin = ${target.shortName} (${target.state})"
            },
            questionMode = QuizQuestionMode.LOCATE
        )
        recordAndApplyResult(state, target, result)
    }

    fun submitBrushAnswer(strokes: List<List<Pair<Float, Float>>>) {
        val state = _quizSession.value
        val target = state.currentPoint ?: return
        if (state.isAnswered) return

        val flat = strokes.flatten()
        val (isCorrect, insidePct) = IndiaStateMask.evaluateBrushPoints(flat, target.id)
        if (isCorrect) SoundEffects.playCorrect() else SoundEffects.playWrong()

        val result = QuizQuestionResult(
            point = target,
            userX = target.x,
            userY = target.y,
            distancePercent = 0f,
            isCorrect = isCorrect,
            feedbackDetail = if (isCorrect) {
                "$insidePct% of your paint landed inside the target belt!"
            } else {
                "Only $insidePct% overlapped. Green shading shows the real belt."
            },
            brushStrokes = strokes,
            questionMode = QuizQuestionMode.LOCATE
        )
        recordAndApplyResult(state, target, result)
    }

    fun submitStateSelection(selectedStateIds: Set<Int>) {
        val state = _quizSession.value
        val target = state.currentPoint ?: return
        if (state.isAnswered) return

        val isCorrect = IndiaStateMask.evaluateSelectedStates(selectedStateIds, target.id)
        if (isCorrect) SoundEffects.playCorrect() else SoundEffects.playWrong()

        val validIds = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[target.id].orEmpty()
        val validNames = validIds
            .mapNotNull { IndiaStateMask.STATE_NAMES[it] }
            .joinToString(" & ")
        val pickedNames = selectedStateIds
            .mapNotNull { IndiaStateMask.STATE_NAMES[it] }
            .joinToString(", ")

        val result = QuizQuestionResult(
            point = target,
            userX = target.x,
            userY = target.y,
            distancePercent = 0f,
            isCorrect = isCorrect,
            feedbackDetail = if (isCorrect) {
                "Exact match: $validNames!"
            } else {
                "You picked: ${pickedNames.ifBlank { "none" }} • Correct: $validNames"
            },
            selectedStateIds = selectedStateIds,
            questionMode = QuizQuestionMode.LOCATE
        )
        recordAndApplyResult(state, target, result)
    }

    private fun recordAndApplyResult(
        state: QuizSessionState,
        target: MapPoint,
        result: QuizQuestionResult
    ) {
        val newStreak = if (result.isCorrect) state.streakCount + 1 else 0
        val newBest = maxOf(state.bestStreak, newStreak)
        _quizSession.value = state.copy(
            lastAttempt = result,
            results = state.results + result,
            skippedPoints = state.skippedPoints.filterNot { it.id == target.id },
            streakCount = newStreak,
            bestStreak = newBest
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordAttempt(target.id, target.chapter, result.isCorrect)
        }
    }

    fun advanceQuiz() {
        val state = _quizSession.value
        if (!state.isAnswered) return

        if (state.isLastQuestion) {
            stopTimer()
            val summary = QuizSummary(
                mode = state.mode,
                results = state.results,
                elapsedSeconds = state.elapsedSeconds,
                skippedPoints = state.skippedPoints,
                bestStreak = state.bestStreak
            )
            _lastSummary.value = summary
            if (summary.totalCount > 0 && summary.accuracyPercent >= 80) SoundEffects.playFanfare()
            else SoundEffects.playSubmit()
            _backStack.value = _backStack.value.dropLast(1) + AppScreen.QuizSummaryView
        } else {
            SoundEffects.playTap()
            _quizSession.value = state.copy(
                currentIndex = state.currentIndex + 1,
                lastAttempt = null,
                hintRevealed = false
            )
        }
    }

    fun removeMistake(pointId: String) {
        SoundEffects.playBack()
        viewModelScope.launch(Dispatchers.IO) { repository.removeMistake(pointId) }
    }

    fun clearAllMistakes() {
        SoundEffects.playBack()
        viewModelScope.launch(Dispatchers.IO) { repository.clearAllMistakes() }
    }

    fun resetAllProgress() {
        SoundEffects.playBack()
        viewModelScope.launch(Dispatchers.IO) { repository.resetAllProgress() }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _quizSession.value = _quizSession.value.copy(
                    elapsedSeconds = _quizSession.value.elapsedSeconds + 1
                )
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        stopTimer()
        super.onCleared()
    }
}
