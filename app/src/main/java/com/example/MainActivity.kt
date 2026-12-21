package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.SoundEffects
import com.example.data.AppScreen
import com.example.data.AppThemeMode
import com.example.ui.screens.CurriculumScreen
import com.example.ui.screens.ExploreMapScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MistakeBankScreen
import com.example.ui.screens.OfficialCurriculumScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.QuizSetupScreen
import com.example.ui.screens.QuizSummaryScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SplashOnboardingScreen
import com.example.ui.theme.AppIcons
import com.example.ui.theme.SSTMapMasterTheme
import com.example.ui.theme.WrongRed
import com.example.viewmodel.MapMasterViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MapMasterViewModel by viewModels()
    private var lastIsDark: Boolean = false
    private var lastScreen: AppScreen = AppScreen.Home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val immersiveFullscreen by viewModel.immersiveFullscreen.collectAsStateWithLifecycle()
            val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
            val useDark = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            lastIsDark = useDark
            lastScreen = currentScreen

            val hideBars = shouldHideSystemBars(currentScreen, immersiveFullscreen)
            LaunchedEffect(hideBars, useDark) {
                applySystemBars(hideBars, useDark)
            }
            SSTMapMasterTheme(themeMode = themeMode) {
                SSTMapMasterApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applySystemBars(
            hide = shouldHideSystemBars(lastScreen, viewModel.immersiveFullscreen.value),
            isDark = lastIsDark
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applySystemBars(
                hide = shouldHideSystemBars(lastScreen, viewModel.immersiveFullscreen.value),
                isDark = lastIsDark
            )
        }
    }

    private fun shouldHideSystemBars(screen: AppScreen, immersive: Boolean): Boolean {
        return immersive && (screen is AppScreen.ExploreMap || screen is AppScreen.QuizSession)
    }

    private fun applySystemBars(hide: Boolean, isDark: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
        if (hide) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

private enum class BottomNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "bottom_nav_home"),
    MAPS("Maps", AppIcons.Map, AppIcons.MapOutlined, "bottom_nav_maps"),
    QUIZ("Quiz", AppIcons.Quiz, AppIcons.QuizOutlined, "bottom_nav_quiz"),
    MISTAKES("Mistakes", AppIcons.BookmarkRemove, AppIcons.BookmarkRemoveOutlined, "bottom_nav_mistakes"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "bottom_nav_settings")
}

@Composable
private fun SSTMapMasterApp(viewModel: MapMasterViewModel) {
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val disclaimerAccepted by viewModel.disclaimerAccepted.collectAsStateWithLifecycle()
    val studentName by viewModel.studentName.collectAsStateWithLifecycle()

    val dataReady = allPoints.isNotEmpty()
    val needsOnboarding = !disclaimerAccepted || studentName.isBlank()
    var onboardingDone by remember { mutableStateOf(!needsOnboarding) }
    val showSplash = !dataReady || !onboardingDone

    if (showSplash) {
        SplashOnboardingScreen(
            dataReady = dataReady,
            existingName = studentName,
            disclaimerAccepted = disclaimerAccepted,
            autoHideKeyboard = true,
            onNameSubmitted = viewModel::setStudentName,
            onDisclaimerAccepted = { viewModel.setDisclaimerAccepted(true) },
            onFinished = { onboardingDone = true }
        )
    } else {
        MainAppShell(viewModel = viewModel)
    }
}

@Composable
private fun MainAppShell(viewModel: MapMasterViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val settingsOpen by viewModel.settingsOpen.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Hoisted scroll & expand states stay alive in memory for 0ms instant tab switches!
    val homeListState = rememberLazyListState()
    val curriculumListState = rememberLazyListState()
    val quizSetupListState = rememberLazyListState()
    val mistakeBankListState = rememberLazyListState()
    val curriculumExpandedChapters = remember { mutableStateMapOf<String, Boolean>() }

    // Lazy-mount each primary tab on first visit, then keep alive offscreen (zero disposal/re-inflation!)
    var visitedMaps by remember { mutableStateOf(false) }
    var visitedQuiz by remember { mutableStateOf(false) }
    var visitedMistakes by remember { mutableStateOf(false) }

    when (currentScreen) {
        AppScreen.Curriculum -> visitedMaps = true
        AppScreen.QuizSetup -> visitedQuiz = true
        AppScreen.MistakeBank -> visitedMistakes = true
        else -> {}
    }

    val isTopTab = currentScreen is AppScreen.Home ||
        currentScreen is AppScreen.Curriculum ||
        currentScreen is AppScreen.QuizSetup ||
        currentScreen is AppScreen.MistakeBank

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isTopTab) {
                BottomNavBarHost(
                    currentScreen = currentScreen,
                    settingsOpen = settingsOpen,
                    viewModel = viewModel,
                    onTabTap = { tab ->
                        focusManager.clearFocus()
                        keyboard?.hide()
                        when (tab) {
                            BottomNavTab.SETTINGS -> viewModel.openSettings(true)
                            BottomNavTab.HOME -> {
                                if (settingsOpen) viewModel.openSettings(false)
                                if (currentScreen !is AppScreen.Home) viewModel.goHome()
                                else SoundEffects.playTap()
                            }
                            BottomNavTab.MAPS -> {
                                if (settingsOpen) viewModel.openSettings(false)
                                if (currentScreen !is AppScreen.Curriculum) viewModel.navigateTo(AppScreen.Curriculum)
                                else SoundEffects.playTap()
                            }
                            BottomNavTab.QUIZ -> {
                                if (settingsOpen) viewModel.openSettings(false)
                                if (currentScreen !is AppScreen.QuizSetup) viewModel.navigateTo(AppScreen.QuizSetup)
                                else SoundEffects.playTap()
                            }
                            BottomNavTab.MISTAKES -> {
                                if (settingsOpen) viewModel.openSettings(false)
                                if (currentScreen !is AppScreen.MistakeBank) viewModel.navigateTo(AppScreen.MistakeBank)
                                else SoundEffects.playTap()
                            }
                        }
                    }
                )
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    })
                }
                .padding(bottom = if (isTopTab) outerPadding.calculateBottomPadding() else 0.dp)
        ) {
            // Kept-alive primary tabs: instant 0ms switch, zero lag, exact scroll position retained
            val homeVisible = currentScreen is AppScreen.Home && isTopTab
            Box(
                modifier = tabVisibilityModifier(homeVisible)
            ) {
                HomeTabHost(viewModel = viewModel, listState = homeListState)
            }

            if (visitedMaps) {
                val mapsVisible = currentScreen is AppScreen.Curriculum && isTopTab
                Box(modifier = tabVisibilityModifier(mapsVisible)) {
                    CurriculumTabHost(
                        viewModel = viewModel,
                        isActive = mapsVisible && !settingsOpen,
                        listState = curriculumListState,
                        expandedChapters = curriculumExpandedChapters
                    )
                }
            }

            if (visitedQuiz) {
                val quizVisible = currentScreen is AppScreen.QuizSetup && isTopTab
                Box(modifier = tabVisibilityModifier(quizVisible)) {
                    QuizSetupTabHost(
                        viewModel = viewModel,
                        isActive = quizVisible && !settingsOpen,
                        listState = quizSetupListState
                    )
                }
            }

            if (visitedMistakes) {
                val mistakesVisible = currentScreen is AppScreen.MistakeBank && isTopTab
                Box(modifier = tabVisibilityModifier(mistakesVisible)) {
                    MistakeBankTabHost(
                        viewModel = viewModel,
                        isActive = mistakesVisible && !settingsOpen,
                        listState = mistakeBankListState
                    )
                }
            }

            // Secondary full-screen overlays (disposed when closed to keep RAM ultra-light)
            if (!isTopTab) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(2f)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (val screen = currentScreen) {
                        AppScreen.OfficialCurriculum -> {
                            OfficialCurriculumScreen(onBack = viewModel::popBack)
                        }

                        is AppScreen.ExploreMap -> {
                            ExploreMapHost(screen = screen, viewModel = viewModel)
                        }

                        AppScreen.QuizSession -> {
                            QuizSessionHost(viewModel = viewModel)
                        }

                        AppScreen.QuizSummaryView -> {
                            QuizSummaryHost(viewModel = viewModel)
                        }

                        else -> {}
                    }
                }
            }
        }
    }

    if (settingsOpen) {
        SettingsSheetHost(viewModel = viewModel)
    }
}

private fun tabVisibilityModifier(visible: Boolean): Modifier = Modifier
    .fillMaxSize()
    .zIndex(if (visible) 1f else 0f)
    .graphicsLayer {
        alpha = if (visible) 1f else 0f
        translationX = if (visible) 0f else 100_000f
    }

@Composable
private fun BottomNavBarHost(
    currentScreen: AppScreen,
    settingsOpen: Boolean,
    viewModel: MapMasterViewModel,
    onTabTap: (BottomNavTab) -> Unit
) {
    val mistakeIds by viewModel.mistakeIds.collectAsStateWithLifecycle()
    val mistakeCount = mistakeIds.size

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        BottomNavTab.entries.forEach { tab ->
            val selected = when (tab) {
                BottomNavTab.SETTINGS -> settingsOpen
                BottomNavTab.HOME -> !settingsOpen && currentScreen is AppScreen.Home
                BottomNavTab.MAPS -> !settingsOpen && currentScreen is AppScreen.Curriculum
                BottomNavTab.QUIZ -> !settingsOpen && currentScreen is AppScreen.QuizSetup
                BottomNavTab.MISTAKES -> !settingsOpen && currentScreen is AppScreen.MistakeBank
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onTabTap(tab) },
                icon = {
                    if (tab == BottomNavTab.MISTAKES && mistakeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = WrongRed,
                                    contentColor = Color.White
                                ) {
                                    Text(mistakeCount.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(tab.testTag)
            )
        }
    }
}

@Composable
private fun HomeTabHost(
    viewModel: MapMasterViewModel,
    listState: LazyListState
) {
    val studentName by viewModel.studentName.collectAsStateWithLifecycle()
    val overallStats by viewModel.overallStats.collectAsStateWithLifecycle()
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val mistakeIds by viewModel.mistakeIds.collectAsStateWithLifecycle()

    HomeScreen(
        studentName = studentName,
        overallStats = overallStats,
        allPoints = allPoints,
        searchQuery = searchQuery,
        searchResults = searchResults,
        mistakeCount = mistakeIds.size,
        onSearchChange = viewModel::updateSearchQuery,
        onSearchResultClick = viewModel::openPointOnMap,
        onOpenCurriculum = { viewModel.navigateTo(AppScreen.Curriculum) },
        onOpenPracticeSetup = { viewModel.navigateTo(AppScreen.QuizSetup) },
        onOpenMistakeBank = { viewModel.navigateTo(AppScreen.MistakeBank) },
        onQuickSubGroupOpen = { chapter, subGroup ->
            viewModel.navigateTo(
                AppScreen.ExploreMap(
                    initialChapter = chapter,
                    initialSubGroup = subGroup,
                    title = subGroup
                )
            )
        },
        onEditNameClick = { viewModel.openSettings(true) },
        listState = listState
    )
}

@Composable
private fun CurriculumTabHost(
    viewModel: MapMasterViewModel,
    isActive: Boolean,
    listState: LazyListState,
    expandedChapters: MutableMap<String, Boolean>
) {
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val chapterStats by viewModel.chapterStats.collectAsStateWithLifecycle()

    CurriculumScreen(
        allPoints = allPoints,
        chapterStats = chapterStats,
        onBack = viewModel::popBack,
        onViewChapterOnMap = { chapter ->
            val firstSubGroup = allPoints.firstOrNull { it.chapter == chapter }?.subGroup
            viewModel.navigateTo(
                AppScreen.ExploreMap(
                    initialChapter = chapter,
                    initialSubGroup = firstSubGroup,
                    title = chapter
                )
            )
        },
        onViewSubGroupOnMap = { chapter, subGroup ->
            viewModel.navigateTo(
                AppScreen.ExploreMap(
                    initialChapter = chapter,
                    initialSubGroup = subGroup,
                    title = subGroup
                )
            )
        },
        onViewPointOnMap = viewModel::openPointOnMap,
        onPracticeChapter = { chapter -> viewModel.startQuickChapterPractice(chapter) },
        onPracticeSubGroup = { subGroup -> viewModel.startQuickSubGroupPractice(subGroup) },
        onOpenOfficialCurriculum = { viewModel.navigateTo(AppScreen.OfficialCurriculum) },
        isActive = isActive,
        listState = listState,
        expandedChapters = expandedChapters
    )
}

@Composable
private fun QuizSetupTabHost(
    viewModel: MapMasterViewModel,
    isActive: Boolean,
    listState: LazyListState
) {
    val quizConfig by viewModel.quizConfig.collectAsStateWithLifecycle()
    val chapterList by viewModel.chapterList.collectAsStateWithLifecycle()
    val subGroupList by viewModel.subGroupList.collectAsStateWithLifecycle()
    val mistakeIds by viewModel.mistakeIds.collectAsStateWithLifecycle()
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val hitRadiusLevel by viewModel.hitRadiusLevel.collectAsStateWithLifecycle()

    val resolvedCount = remember(quizConfig, allPoints, mistakeIds) {
        viewModel.resolveQuizQueue(quizConfig).size
    }

    QuizSetupScreen(
        config = quizConfig,
        chapters = chapterList,
        subGroups = subGroupList,
        mistakeCount = mistakeIds.size,
        resolvedQuestionCount = resolvedCount,
        hitRadiusLevel = hitRadiusLevel,
        onBack = viewModel::popBack,
        onModeChange = viewModel::updateQuizMode,
        onInputStyleChange = viewModel::updateQuizInputStyleInSetup,
        onScopeChange = viewModel::updateScopeType,
        onSubGroupChange = viewModel::selectSubGroup,
        onSingleChapterChange = viewModel::selectSingleChapter,
        onToggleMultiChapter = viewModel::toggleMultiChapter,
        onShuffleChange = viewModel::setShuffleQuestions,
        onStartQuiz = viewModel::startConfiguredQuiz,
        isActive = isActive,
        listState = listState
    )
}

@Composable
private fun MistakeBankTabHost(
    viewModel: MapMasterViewModel,
    isActive: Boolean,
    listState: LazyListState
) {
    val mistakePoints by viewModel.mistakePoints.collectAsStateWithLifecycle()

    MistakeBankScreen(
        mistakes = mistakePoints,
        onBack = viewModel::popBack,
        onPointClick = viewModel::openPointOnMap,
        onRemoveMistake = viewModel::removeMistake,
        onClearAll = viewModel::clearAllMistakes,
        onReviseAll = { viewModel.startMistakeRevision() },
        isActive = isActive,
        listState = listState
    )
}

@Composable
private fun ExploreMapHost(
    screen: AppScreen.ExploreMap,
    viewModel: MapMasterViewModel
) {
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val stateMaskReady by viewModel.stateMaskReady.collectAsStateWithLifecycle()
    val defaultShowLabels by viewModel.defaultShowLabels.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()

    ExploreMapScreen(
        allPoints = allPoints,
        stateMaskReady = stateMaskReady,
        initialChapter = screen.initialChapter,
        initialSubGroup = screen.initialSubGroup,
        highlightPointId = screen.highlightPointId,
        title = screen.title,
        defaultShowLabels = defaultShowLabels,
        hapticsEnabled = hapticsEnabled,
        keepScreenOn = keepScreenOn,
        onBack = viewModel::popBack,
        onPracticeSubGroup = { subGroup -> viewModel.startQuickSubGroupPractice(subGroup) },
        onPracticeChapter = { chapter -> viewModel.startQuickChapterPractice(chapter) }
    )
}

@Composable
private fun QuizSessionHost(viewModel: MapMasterViewModel) {
    val quizSession by viewModel.quizSession.collectAsStateWithLifecycle()
    val stateMaskReady by viewModel.stateMaskReady.collectAsStateWithLifecycle()
    val hitRadiusLevel by viewModel.hitRadiusLevel.collectAsStateWithLifecycle()
    val pinPointingMode by viewModel.pinPointingMode.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val showQuizTimer by viewModel.showQuizTimer.collectAsStateWithLifecycle()
    val autoRetrySkipped by viewModel.autoRetrySkipped.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val autoHideKeyboard by viewModel.autoHideKeyboard.collectAsStateWithLifecycle()

    QuizScreen(
        session = quizSession,
        stateMaskReady = stateMaskReady,
        hitRadiusLevel = hitRadiusLevel,
        pinPointingMode = pinPointingMode,
        hapticsEnabled = hapticsEnabled,
        showQuizTimer = showQuizTimer,
        autoRetrySkipped = autoRetrySkipped,
        keepScreenOn = keepScreenOn,
        autoHideKeyboard = autoHideKeyboard,
        onExitQuiz = viewModel::goHome,
        onRevealHint = viewModel::revealHint,
        onSkipQuestion = viewModel::skipCurrentQuestion,
        onPinDropped = viewModel::submitPinDrop,
        onBrushSubmitted = viewModel::submitBrushAnswer,
        onStatesSubmitted = viewModel::submitStateSelection,
        onIdentifySubmitted = viewModel::submitIdentifyAnswer,
        onNextQuestion = viewModel::advanceQuiz
    )
}

@Composable
private fun QuizSummaryHost(viewModel: MapMasterViewModel) {
    val summary by viewModel.lastSummary.collectAsStateWithLifecycle()
    val current = summary
    if (current != null) {
        QuizSummaryScreen(
            summary = current,
            onReviseMissed = { missed -> viewModel.startRetryMissed(missed, current.mode) },
            onReviseSkipped = { skipped -> viewModel.startRetryMissed(skipped, current.mode) },
            onViewMissedOnMap = viewModel::openPointOnMap,
            onBackToHome = viewModel::goHome
        )
    } else {
        LaunchedEffect(Unit) { viewModel.goHome() }
    }
}

@Composable
private fun SettingsSheetHost(viewModel: MapMasterViewModel) {
    val studentName by viewModel.studentName.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val pinPointingMode by viewModel.pinPointingMode.collectAsStateWithLifecycle()
    val hitRadiusLevel by viewModel.hitRadiusLevel.collectAsStateWithLifecycle()
    val defaultShowLabels by viewModel.defaultShowLabels.collectAsStateWithLifecycle()
    val showQuizTimer by viewModel.showQuizTimer.collectAsStateWithLifecycle()
    val immersiveFullscreen by viewModel.immersiveFullscreen.collectAsStateWithLifecycle()
    val aboutOpen by viewModel.aboutOpen.collectAsStateWithLifecycle()

    SettingsSheet(
        studentName = studentName,
        themeMode = themeMode,
        pinPointingMode = pinPointingMode,
        hitRadiusLevel = hitRadiusLevel,
        defaultShowLabels = defaultShowLabels,
        showQuizTimer = showQuizTimer,
        immersiveFullscreen = immersiveFullscreen,
        aboutOpen = aboutOpen,
        onDismiss = { viewModel.openSettings(false) },
        onStudentNameChange = viewModel::setStudentName,
        onThemeChange = viewModel::setThemeMode,
        onPinPointingModeChange = viewModel::setPinPointingMode,
        onHitRadiusChange = viewModel::setHitRadiusLevel,
        onDefaultShowLabelsChange = viewModel::setDefaultShowLabels,
        onShowQuizTimerChange = viewModel::setShowQuizTimer,
        onImmersiveFullscreenChange = viewModel::setImmersiveFullscreen,
        onAboutToggle = viewModel::openAbout,
        onClearMistakesOnly = viewModel::clearAllMistakes,
        onResetProgress = viewModel::resetAllProgress
    )
}
