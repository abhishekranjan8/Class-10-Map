package com.example.data.local

import android.content.Context
import com.example.data.AppThemeMode
import com.example.data.HitRadiusLevel
import com.example.data.PinPointingMode
import com.example.data.QuizInputStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProgressRepository(private val dao: ProgressDao) {
    val mistakesFlow: Flow<List<MistakeEntity>> = dao.observeMistakes()
    val chapterMasteryFlow: Flow<List<ChapterMasteryEntity>> = dao.observeChapterMastery()

    suspend fun recordAttempt(pointId: String, chapter: String, isCorrect: Boolean) {
        val current = dao.getChapterMastery(chapter)
        val updated = ChapterMasteryEntity(
            chapter = chapter,
            totalAttempts = (current?.totalAttempts ?: 0) + 1,
            correctAttempts = (current?.correctAttempts ?: 0) + if (isCorrect) 1 else 0,
            lastPracticedAt = System.currentTimeMillis()
        )
        dao.upsertChapterMastery(updated)

        if (isCorrect) {
            dao.removeMistake(pointId)
        } else {
            dao.addMistake(MistakeEntity(pointId = pointId))
        }
    }

    suspend fun removeMistake(pointId: String) {
        dao.removeMistake(pointId)
    }

    suspend fun clearAllMistakes() {
        dao.clearMistakes()
    }

    suspend fun resetAllProgress() {
        dao.clearMistakes()
        dao.clearChapterMastery()
    }
}

class SettingsPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _hitRadiusLevel = MutableStateFlow(readHitRadius())
    val hitRadiusLevel: StateFlow<HitRadiusLevel> = _hitRadiusLevel.asStateFlow()

    private val _defaultShowLabels = MutableStateFlow(prefs.getBoolean(KEY_DEFAULT_LABELS, true))
    val defaultShowLabels: StateFlow<Boolean> = _defaultShowLabels.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _studentName = MutableStateFlow(prefs.getString(KEY_STUDENT_NAME, "")?.trim().orEmpty())
    val studentName: StateFlow<String> = _studentName.asStateFlow()

    private val _showQuizTimer = MutableStateFlow(prefs.getBoolean(KEY_SHOW_QUIZ_TIMER, true))
    val showQuizTimer: StateFlow<Boolean> = _showQuizTimer.asStateFlow()

    private val _autoRetrySkipped = MutableStateFlow(prefs.getBoolean(KEY_AUTO_RETRY_SKIPPED, false))
    val autoRetrySkipped: StateFlow<Boolean> = _autoRetrySkipped.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_ON, true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _disclaimerAccepted = MutableStateFlow(prefs.getBoolean(KEY_DISCLAIMER_ACCEPTED, false))
    val disclaimerAccepted: StateFlow<Boolean> = _disclaimerAccepted.asStateFlow()

    private val _immersiveFullscreen = MutableStateFlow(prefs.getBoolean(KEY_IMMERSIVE_FULLSCREEN, true))
    val immersiveFullscreen: StateFlow<Boolean> = _immersiveFullscreen.asStateFlow()

    private val _autoHideKeyboard = MutableStateFlow(prefs.getBoolean(KEY_AUTO_HIDE_KEYBOARD, true))
    val autoHideKeyboard: StateFlow<Boolean> = _autoHideKeyboard.asStateFlow()

    private val _quizInputStyle = MutableStateFlow(readQuizInputStyle())
    val quizInputStyle: StateFlow<QuizInputStyle> = _quizInputStyle.asStateFlow()

    private val _pinPointingMode = MutableStateFlow(readPinPointingMode())
    val pinPointingMode: StateFlow<PinPointingMode> = _pinPointingMode.asStateFlow()

    fun setHitRadiusLevel(level: HitRadiusLevel) {
        prefs.edit().putString(KEY_HIT_RADIUS, level.name).apply()
        _hitRadiusLevel.value = level
    }

    fun setDefaultShowLabels(show: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_LABELS, show).apply()
        _defaultShowLabels.value = show
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        _soundEnabled.value = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    fun setStudentName(name: String) {
        val clean = name.trim().take(32)
        prefs.edit().putString(KEY_STUDENT_NAME, clean).apply()
        _studentName.value = clean
    }

    fun setShowQuizTimer(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_QUIZ_TIMER, show).apply()
        _showQuizTimer.value = show
    }

    fun setAutoRetrySkipped(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_RETRY_SKIPPED, enabled).apply()
        _autoRetrySkipped.value = enabled
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
        _keepScreenOn.value = enabled
    }

    fun setDisclaimerAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_DISCLAIMER_ACCEPTED, accepted).apply()
        _disclaimerAccepted.value = accepted
    }

    fun setImmersiveFullscreen(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IMMERSIVE_FULLSCREEN, enabled).apply()
        _immersiveFullscreen.value = enabled
    }

    fun setAutoHideKeyboard(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_HIDE_KEYBOARD, enabled).apply()
        _autoHideKeyboard.value = enabled
    }

    fun setQuizInputStyle(style: QuizInputStyle) {
        prefs.edit().putString(KEY_QUIZ_INPUT_STYLE, style.name).apply()
        _quizInputStyle.value = style
    }

    fun setPinPointingMode(mode: PinPointingMode) {
        prefs.edit().putString(KEY_PIN_POINTING_MODE, mode.name).apply()
        _pinPointingMode.value = mode
    }

    private fun readHitRadius(): HitRadiusLevel {
        val raw = prefs.getString(KEY_HIT_RADIUS, HitRadiusLevel.MEDIUM.name)
        return HitRadiusLevel.entries.firstOrNull { it.name == raw } ?: HitRadiusLevel.MEDIUM
    }

    private fun readThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.name)
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.LIGHT
    }

    private fun readQuizInputStyle(): QuizInputStyle {
        val raw = prefs.getString(KEY_QUIZ_INPUT_STYLE, QuizInputStyle.CBSE_AUTO.name)
        return QuizInputStyle.entries.firstOrNull { it.name == raw } ?: QuizInputStyle.CBSE_AUTO
    }

    private fun readPinPointingMode(): PinPointingMode {
        val raw = prefs.getString(KEY_PIN_POINTING_MODE, PinPointingMode.CENTER_CROSSHAIR.name)
        return PinPointingMode.entries.firstOrNull { it.name == raw } ?: PinPointingMode.CENTER_CROSSHAIR
    }

    companion object {
        private const val PREFS_NAME = "sst_map_settings"
        private const val KEY_HIT_RADIUS = "hit_radius_level"
        private const val KEY_DEFAULT_LABELS = "default_show_labels"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_SHOW_QUIZ_TIMER = "show_quiz_timer"
        private const val KEY_AUTO_RETRY_SKIPPED = "auto_retry_skipped"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_DISCLAIMER_ACCEPTED = "disclaimer_accepted"
        private const val KEY_IMMERSIVE_FULLSCREEN = "immersive_fullscreen"
        private const val KEY_AUTO_HIDE_KEYBOARD = "auto_hide_keyboard"
        private const val KEY_QUIZ_INPUT_STYLE = "quiz_input_style"
        private const val KEY_PIN_POINTING_MODE = "pin_pointing_mode"
    }
}
