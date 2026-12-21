package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.audio.SoundEffects
import com.example.data.AnswerMatcher
import com.example.data.HitRadiusLevel
import com.example.data.IndiaStateMask
import com.example.data.InteractionMode
import com.example.data.PinPointingMode
import com.example.data.QuizMode
import com.example.data.QuizQuestionMode
import com.example.data.SubGroupStyles
import com.example.ui.components.IndiaMapCanvas
import com.example.ui.components.KeepScreenOnEffect
import com.example.ui.components.MapStateLabel
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AtlasNavy
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.GeographyTeal
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueSoft
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft
import com.example.viewmodel.QuizSessionState

@Composable
fun QuizScreen(
    session: QuizSessionState,
    stateMaskReady: Boolean,
    hitRadiusLevel: HitRadiusLevel,
    pinPointingMode: PinPointingMode = PinPointingMode.CENTER_CROSSHAIR,
    hapticsEnabled: Boolean,
    showQuizTimer: Boolean,
    autoRetrySkipped: Boolean,
    keepScreenOn: Boolean,
    autoHideKeyboard: Boolean = true,
    onExitQuiz: () -> Unit,
    onRevealHint: () -> Unit,
    onSkipQuestion: () -> Unit,
    onPinDropped: (normX: Float, normY: Float) -> Unit,
    onBrushSubmitted: (List<List<Pair<Float, Float>>>) -> Unit,
    onStatesSubmitted: (Set<Int>) -> Unit,
    onIdentifySubmitted: (String) -> Unit,
    onNextQuestion: () -> Unit
) {
    KeepScreenOnEffect(keepScreenOn)
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var showExitConfirm by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    BackHandler {
        SoundEffects.playBack()
        focusManager.clearFocus()
        keyboard?.hide()
        showExitConfirm = true
    }

    val target = session.currentPoint
    val interactionMode = target?.interactionMode ?: InteractionMode.PIN_DROP
    val isIdentifyMode = session.currentQuestionMode == QuizQuestionMode.IDENTIFY

    // Top-of-map 1-second hold progress (never hidden by user's finger!)
    var topHoldProgress by remember { mutableStateOf<Float?>(null) }

    // Live coordinates beneath the fixed center teardrop pin (non-state array = ZERO recompositions while panning!)
    val crosshairNorm = remember { floatArrayOf(50f, 50f) }

    // Brush tool state
    var brushToolActive by remember { mutableStateOf(true) }
    var brushWidthDp by remember { mutableFloatStateOf(24f) }
    var brushStrokes by remember { mutableStateOf<List<List<Pair<Float, Float>>>>(emptyList()) }

    // Full-state selection state
    var selectedStateIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    // Identification typed answer state
    var typedAnswer by remember { mutableStateOf("") }

    LaunchedEffect(session.currentIndex) {
        topHoldProgress = null
        crosshairNorm[0] = 50f
        crosshairNorm[1] = 50f
        brushStrokes = emptyList()
        selectedStateIds = emptySet()
        brushToolActive = true
        typedAnswer = ""
        focusManager.clearFocus()
        keyboard?.hide()
    }

    // Whole-state overlay colors for STATE_SELECT (Producer States) in BOTH Locate and Identify modes
    val overlayStateColors: Map<Int, Int> = remember(
        target,
        interactionMode,
        isIdentifyMode,
        selectedStateIds,
        session.lastAttempt
    ) {
        if (target == null || interactionMode != InteractionMode.STATE_SELECT) return@remember emptyMap()
        val result = session.lastAttempt
        val map = mutableMapOf<Int, Int>()
        if (isIdentifyMode) {
            val valid = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[target.id].orEmpty()
            val colorInt = when {
                result == null -> 0xA80284C7.toInt() // Marked target state(s)
                result.isCorrect -> 0xA816A34A.toInt()
                else -> 0xA8DC2626.toInt()
            }
            valid.forEach { map[it] = colorInt }
        } else if (result == null) {
            selectedStateIds.forEach { map[it] = 0x880284C7.toInt() }
        } else {
            val valid = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[target.id].orEmpty()
            valid.forEach { map[it] = 0x8816A34A.toInt() } // Green valid states
            result.selectedStateIds.filter { it !in valid }.forEach {
                map[it] = 0x88DC2626.toInt() // Red wrong picks
            }
        }
        map
    }

    val requiredStateCount = remember(target, interactionMode) {
        if (target != null && interactionMode == InteractionMode.STATE_SELECT) {
            IndiaStateMask.requiredStateCount(target.id)
        } else 1
    }

    // Crisp on-map state labels for STATE_SELECT (NEVER reveal answer crop name before answering in Identify!)
    val stateMapLabels: List<MapStateLabel> = remember(
        target,
        interactionMode,
        isIdentifyMode,
        selectedStateIds,
        session.lastAttempt
    ) {
        if (target == null || interactionMode != InteractionMode.STATE_SELECT) return@remember emptyList()
        val result = session.lastAttempt
        if (isIdentifyMode) {
            if (result == null) return@remember emptyList()
            val valid = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[target.id].orEmpty()
            val accent = if (result.isCorrect) CorrectGreen else WrongRed
            valid.mapNotNull { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@mapNotNull null
                val name = IndiaStateMask.STATE_NAMES[sid] ?: return@mapNotNull null
                MapStateLabel(name, coord.first, coord.second, accent, filled = true)
            }
        } else if (result == null) {
            selectedStateIds.mapNotNull { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@mapNotNull null
                val name = IndiaStateMask.STATE_SHORT_NAMES[sid] ?: return@mapNotNull null
                MapStateLabel(
                    text = name,
                    x = coord.first,
                    y = coord.second,
                    accentColor = OceanBlue,
                    filled = true
                )
            }
        } else {
            val valid = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[target.id].orEmpty()
            val labels = mutableListOf<MapStateLabel>()
            valid.forEach { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@forEach
                val name = IndiaStateMask.STATE_NAMES[sid] ?: return@forEach
                labels.add(MapStateLabel(name, coord.first, coord.second, CorrectGreen, filled = true))
            }
            result.selectedStateIds.filter { it !in valid }.forEach { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@forEach
                val name = IndiaStateMask.STATE_SHORT_NAMES[sid] ?: return@forEach
                labels.add(MapStateLabel(name, coord.first, coord.second, WrongRed, filled = true))
            }
            labels
        }
    }

    // Organic brush-belt overlay for BRUSH_AREA (Soils, Rice, Wheat):
    // Shown immediately in IDENTIFY mode; shown as green feedback after answering in LOCATE mode.
    val feedbackBeltBitmap = remember(target, interactionMode, isIdentifyMode, session.lastAttempt, stateMaskReady) {
        if (!stateMaskReady || target == null || interactionMode != InteractionMode.BRUSH_AREA) {
            null
        } else if (isIdentifyMode) {
            val beltColor = when {
                session.lastAttempt == null -> 0xB80284C7.toInt()
                session.lastAttempt.isCorrect -> 0xB016A34A.toInt()
                else -> 0xB0DC2626.toInt()
            }
            IndiaStateMask.buildClippedBrushBeltBitmap(target.id, beltColor)
        } else if (session.lastAttempt != null) {
            IndiaStateMask.buildClippedBrushBeltBitmap(target.id, 0xA016A34A.toInt())
        } else {
            null
        }
    }

    val sgStyle = target?.let { SubGroupStyles.forSubGroup(it.subGroup) }

    val compactTypingHeader = isIdentifyMode && imeVisible

    Scaffold(
        // Use zero insets here so status bar, nav bar, and IME are each applied EXACTLY once (fixes double IME gap!)
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(autoHideKeyboard) {
                                if (autoHideKeyboard) {
                                    detectTapGestures(onTap = {
                                        focusManager.clearFocus()
                                        keyboard?.hide()
                                    })
                                }
                            }
                            .statusBarsPadding()
                            .padding(
                                horizontal = 8.dp,
                                vertical = if (compactTypingHeader) 2.dp else 6.dp
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    SoundEffects.playBack()
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    showExitConfirm = true
                                },
                                modifier = Modifier.testTag("quiz_exit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        target == null -> ""
                                        isIdentifyMode && !session.isAnswered -> AnswerMatcher.promptTitle(target)
                                        !session.isAnswered && target.subGroup == "International Airports" -> target.shortName
                                        else -> target.name
                                    },
                                    style = if (compactTypingHeader) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleLarge
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = if (compactTypingHeader) 1 else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("quiz_target_name")
                                )
                                // Compact inline row: Sub-topic pill + live status pills (NO wasted extra row, NO 'Hold 2s Pin' text!)
                                if (!compactTypingHeader && target != null && sgStyle != null) {
                                    Spacer(Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            color = sgStyle.softColor,
                                            shape = RoundedCornerShape(7.dp),
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isIdentifyMode) Icons.Rounded.Edit else sgStyle.icon,
                                                    contentDescription = null,
                                                    tint = sgStyle.color,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = sgStyle.shortTitle,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                    color = sgStyle.color,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (session.results.isNotEmpty()) {
                                            MiniQuizPill(
                                                text = "${session.correctCount}/${session.results.size}",
                                                containerColor = CorrectGreenSoft,
                                                contentColor = CorrectGreen
                                            )
                                        }
                                        if (session.streakCount >= 2) {
                                            MiniQuizPill(
                                                text = "${session.streakCount}",
                                                containerColor = Color(0xFFFEF3C7),
                                                contentColor = Color(0xFFB45309),
                                                leadingIcon = AppIcons.LocalFireDepartment
                                            )
                                        }
                                        if (session.skippedPoints.isNotEmpty()) {
                                            MiniQuizPill(
                                                text = "${session.skippedPoints.size} skp",
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            // Single compact (i) button for all question-type instructions
                            IconButton(
                                onClick = {
                                    SoundEffects.playInfo()
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    showGuideDialog = true
                                },
                                modifier = Modifier.testTag("quiz_guide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "How to answer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    Text(
                                        text = session.progressLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("quiz_progress_counter")
                                    )
                                }
                                if (showQuizTimer && !compactTypingHeader) {
                                    Spacer(Modifier.height(1.dp))
                                    Text(
                                        text = formatTimer(session.elapsedSeconds),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Practice Mode State Hint Banner
                        AnimatedVisibility(visible = session.hintRevealed && target != null && !session.isAnswered) {
                            Surface(
                                color = OceanBlueSoft,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 5.dp, start = 6.dp, end = 6.dp, bottom = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Lightbulb,
                                        contentDescription = null,
                                        tint = OceanBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isIdentifyMode && target != null -> AnswerMatcher.hintText(target)
                                            interactionMode == InteractionMode.BRUSH_AREA && target != null ->
                                                "Hint: ${brushRegionHint(target.id)}"
                                            else -> "Hint: Look in ${target?.state}"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AtlasNavy
                                    )
                                }
                            }
                        }
                    }
                    // Crisp quiz progress bar along the bottom edge of the top bar
                    LinearProgressIndicator(
                        progress = { session.progressFraction },
                        color = GeographyTeal,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(
                            horizontal = 12.dp,
                            vertical = if (compactTypingHeader) 6.dp else 8.dp
                        )
                ) {
                    AnimatedContent(
                        targetState = session.lastAttempt,
                        label = "feedbackBar"
                    ) { result ->
                        if (result == null) {
                            if (isIdentifyMode && target != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = typedAnswer,
                                        onValueChange = { if (it.length <= 42) typedAnswer = it },
                                        placeholder = { Text(AnswerMatcher.placeholderText(target)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (typedAnswer.trim().isNotEmpty()) {
                                                    focusManager.clearFocus()
                                                    keyboard?.hide()
                                                    onIdentifySubmitted(typedAnswer)
                                                }
                                            }
                                        ),
                                        trailingIcon = {
                                            if (typedAnswer.isNotEmpty()) {
                                                IconButton(onClick = {
                                                    SoundEffects.playBack()
                                                    typedAnswer = ""
                                                }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Clear answer")
                                                }
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("identify_answer_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (session.mode == QuizMode.PRACTICE) {
                                            HintButton(session.hintRevealed, onRevealHint)
                                        }
                                        SkipButton(
                                            label = if (autoRetrySkipped) "Later" else "Skip",
                                            onClick = {
                                                focusManager.clearFocus()
                                                keyboard?.hide()
                                                onSkipQuestion()
                                            }
                                        )
                                        Button(
                                            onClick = {
                                                focusManager.clearFocus()
                                                keyboard?.hide()
                                                onIdentifySubmitted(typedAnswer)
                                            },
                                            enabled = typedAnswer.trim().isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("submit_identify_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Check", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            } else when (interactionMode) {
                                InteractionMode.PIN_DROP -> {
                                    if (pinPointingMode == PinPointingMode.CENTER_CROSSHAIR) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (session.mode == QuizMode.PRACTICE) {
                                                HintButton(
                                                    revealed = session.hintRevealed,
                                                    onClick = onRevealHint
                                                )
                                            }
                                            SkipButton(
                                                label = if (autoRetrySkipped) "Later" else "Skip",
                                                onClick = onSkipQuestion
                                            )
                                            Button(
                                                onClick = { onPinDropped(crosshairNorm[0], crosshairNorm[1]) },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("submit_center_pin_button")
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Check", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (session.mode == QuizMode.PRACTICE) {
                                                HintButton(
                                                    revealed = session.hintRevealed,
                                                    onClick = onRevealHint,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            SkipButton(
                                                label = if (autoRetrySkipped) "Later" else "Skip",
                                                onClick = onSkipQuestion,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                InteractionMode.BRUSH_AREA -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    onClick = {
                                                        SoundEffects.playToggle(!brushToolActive)
                                                        brushToolActive = !brushToolActive
                                                    },
                                                    color = if (brushToolActive) OceanBlue else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = if (brushToolActive) AppIcons.Brush else AppIcons.PanTool,
                                                            contentDescription = null,
                                                            tint = if (brushToolActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(
                                                            text = if (brushToolActive) "Brush" else "Pan",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (brushToolActive) Color.White else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                                // Brush thickness quick toggles
                                                listOf("S" to 16f, "M" to 24f, "L" to 34f).forEach { (lbl, sz) ->
                                                    Surface(
                                                        onClick = {
                                                            SoundEffects.playTap()
                                                            brushWidthDp = sz
                                                            brushToolActive = true
                                                        },
                                                        color = if (brushWidthDp == sz) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (brushWidthDp == sz) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        if (brushStrokes.isNotEmpty()) brushStrokes = brushStrokes.dropLast(1)
                                                    },
                                                    enabled = brushStrokes.isNotEmpty()
                                                ) {
                                                    Icon(AppIcons.Undo, contentDescription = "Undo stroke")
                                                }
                                                IconButton(
                                                    onClick = { brushStrokes = emptyList() },
                                                    enabled = brushStrokes.isNotEmpty()
                                                ) {
                                                    Icon(AppIcons.DeleteSweep, contentDescription = "Clear brush")
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (session.mode == QuizMode.PRACTICE) {
                                                HintButton(session.hintRevealed, onRevealHint)
                                            }
                                            SkipButton(
                                                label = if (autoRetrySkipped) "Later" else "Skip",
                                                onClick = onSkipQuestion
                                            )
                                            Button(
                                                onClick = { onBrushSubmitted(brushStrokes) },
                                                enabled = brushStrokes.isNotEmpty(),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("submit_brush_button")
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Check", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }

                                InteractionMode.STATE_SELECT -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (selectedStateIds.isEmpty()) {
                                                Text(
                                                    text = if (requiredStateCount == 1) {
                                                        "Tap 1 major producer state (incl. islands) on the map"
                                                    } else {
                                                        "Tap $requiredStateCount major producer states on the map"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else {
                                                selectedStateIds.forEach { sid ->
                                                    val nm = IndiaStateMask.STATE_NAMES[sid] ?: return@forEach
                                                    Surface(
                                                        onClick = { selectedStateIds = selectedStateIds - sid },
                                                        color = OceanBlueSoft,
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.45f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = nm,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = AtlasNavy,
                                                                maxLines = 1
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = "Remove $nm",
                                                                tint = OceanBlue,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (requiredStateCount > 1 && selectedStateIds.size < requiredStateCount) {
                                                    Text(
                                                        text = "(${selectedStateIds.size}/$requiredStateCount)",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (session.mode == QuizMode.PRACTICE) {
                                                HintButton(session.hintRevealed, onRevealHint)
                                            }
                                            SkipButton(
                                                label = if (autoRetrySkipped) "Later" else "Skip",
                                                onClick = onSkipQuestion
                                            )
                                            Button(
                                                onClick = { onStatesSubmitted(selectedStateIds) },
                                                enabled = selectedStateIds.size == requiredStateCount,
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("submit_states_button")
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (requiredStateCount > 1 && selectedStateIds.size < requiredStateCount) {
                                                        "Pick ${requiredStateCount - selectedStateIds.size} more"
                                                    } else "Check",
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Feedback Banner
                            val isCorrect = result.isCorrect
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = if (isCorrect) CorrectGreenSoft else WrongRedSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, if (isCorrect) CorrectGreen else WrongRed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_feedback_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else AppIcons.Cancel,
                                            contentDescription = null,
                                            tint = if (isCorrect) CorrectGreen else WrongRed,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isCorrect) "Correct!" else "Not quite — saved to Mistake Bank",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCorrect) CorrectGreen else WrongRed
                                            )
                                            Text(
                                                text = result.feedbackDetail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AtlasNavy
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = onNextQuestion,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("quiz_next_button")
                                ) {
                                    Text(
                                        text = if (session.isLastQuestion) "Finish & View Summary" else "Next Location",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            IndiaMapCanvas(
                isQuizMode = true,
                interactionMode = interactionMode,
                quizAllowInput = !session.isAnswered && !isIdentifyMode,
                brushToolActive = brushToolActive && !isIdentifyMode,
                brushWidthDp = brushWidthDp,
                brushStrokes = if (isIdentifyMode) emptyList() else brushStrokes,
                stateOverlayColors = overlayStateColors,
                stateLabels = stateMapLabels,
                customOverlayBitmap = feedbackBeltBitmap,
                stateMaskReady = stateMaskReady,
                quizResult = session.lastAttempt,
                hintTarget = if (!isIdentifyMode && session.hintRevealed) target else null,
                identifyTarget = if (isIdentifyMode) target else null,
                hintRadiusPercent = hitRadiusLevel.radiusPercent,
                hapticsEnabled = hapticsEnabled,
                resetTrigger = session.currentIndex,
                focusTarget = if (isIdentifyMode && target != null) target.x to target.y else null,
                focusZoom = if (isIdentifyMode && target != null) {
                    when (interactionMode) {
                        InteractionMode.BRUSH_AREA -> if (imeVisible) 1.15f else 1.35f
                        InteractionMode.STATE_SELECT -> if (imeVisible) 1.25f else 1.45f
                        InteractionMode.PIN_DROP -> if (imeVisible) 1.45f else 1.65f
                    }
                } else 1.0f,
                focusVerticalBias = if (isIdentifyMode) {
                    when (interactionMode) {
                        InteractionMode.PIN_DROP -> if (imeVisible) 0.14f else 0.0f
                        else -> if (imeVisible) 0.06f else -0.04f
                    }
                } else -0.06f,
                showResetZoomButton = !imeVisible,
                focusTrigger = if (isIdentifyMode) "${session.currentIndex}_${target?.id}_$imeVisible" else null,
                onEmptyTapNorm = { _, _ ->
                    if (autoHideKeyboard) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                },
                onPinDropped = onPinDropped,
                useCenterCrosshair = !isIdentifyMode &&
                    interactionMode == InteractionMode.PIN_DROP &&
                    pinPointingMode == PinPointingMode.CENTER_CROSSHAIR,
                onCenterNormChanged = { nx, ny ->
                    crosshairNorm[0] = nx
                    crosshairNorm[1] = ny
                },
                onHoldProgressChanged = { topHoldProgress = it },
                onStateTapped = { sid ->
                    selectedStateIds = if (requiredStateCount == 1) {
                        if (selectedStateIds == setOf(sid)) emptySet() else setOf(sid)
                    } else {
                        when {
                            sid in selectedStateIds -> selectedStateIds - sid
                            selectedStateIds.size < requiredStateCount -> selectedStateIds + sid
                            else -> selectedStateIds.drop(1).toSet() + sid
                        }
                    }
                },
                onBrushStrokeAdded = { stroke -> brushStrokes = brushStrokes + listOf(stroke) },
                modifier = Modifier.fillMaxSize()
            )

            // Prominent TOP-OF-MAP 1-second hold progress bar (never hidden by finger!)
            val holdVal = topHoldProgress
            AnimatedVisibility(
                visible = !isIdentifyMode &&
                    holdVal != null &&
                    interactionMode == InteractionMode.PIN_DROP &&
                    pinPointingMode == PinPointingMode.HOLD_TO_PIN &&
                    !session.isAnswered,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                val p = (holdVal ?: 0f).coerceIn(0f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("top_hold_progress_bar")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hold steady to drop pin…",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${"%.1f".format(p * 1f)}s / 1.0s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { p },
                            color = if (p > 0.75f) CorrectGreen else OceanBlue,
                            trackColor = BorderHairline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        Dialog(onDismissRequest = {
            SoundEffects.playBack()
            showExitConfirm = false
        }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leave_test_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Leave this test?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Completed answers are saved offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                SoundEffects.playBack()
                                showExitConfirm = false
                            }
                        ) {
                            Text("Stay", color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                showExitConfirm = false
                                onExitQuiz()
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WrongRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Exit")
                        }
                    }
                }
            }
        }
    }
    if (showGuideDialog) {
        Dialog(onDismissRequest = {
            SoundEffects.playBack()
            showGuideDialog = false
        }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_guide_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "How to Answer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = {
                                SoundEffects.playBack()
                                showGuideDialog = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    GuideRow(
                        icon = AppIcons.TouchApp,
                        title = "Pin Drop",
                        desc = if (pinPointingMode == PinPointingMode.CENTER_CROSSHAIR) {
                            "Move or zoom the map (1 or 2 fingers) to align the spot under the center pin, then tap Check."
                        } else {
                            "Press & hold 1 second on the exact spot on the map."
                        },
                        active = !isIdentifyMode && interactionMode == InteractionMode.PIN_DROP
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    GuideRow(
                        icon = Icons.Rounded.Edit,
                        title = "Type Name (Identify)",
                        desc = "Look at the marked pin or region, then type its name.",
                        active = isIdentifyMode
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    GuideRow(
                        icon = AppIcons.Map,
                        title = "Select State",
                        desc = "Tap the required state(s) on the map (incl. islands).",
                        active = !isIdentifyMode && interactionMode == InteractionMode.STATE_SELECT
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    GuideRow(
                        icon = AppIcons.Brush,
                        title = "Brush Paint",
                        desc = "Paint inside the soil or crop belt and tap Check.",
                        active = !isIdentifyMode && interactionMode == InteractionMode.BRUSH_AREA
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    active: Boolean
) {
    Surface(
        color = if (active) OceanBlueSoft.copy(alpha = 0.7f) else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        border = if (active) BorderStroke(1.dp, OceanBlue.copy(alpha = 0.5f)) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) OceanBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (active) "$title (Current)" else title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (active) AtlasNavy else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HintButton(
    revealed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !revealed,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        border = BorderStroke(1.dp, if (revealed) BorderHairline else OceanBlue),
        modifier = modifier
            .height(48.dp)
            .testTag("hint_button")
    ) {
        Icon(
            imageVector = AppIcons.Lightbulb,
            contentDescription = stringResource(R.string.cd_hint),
            tint = if (revealed) InkSecondary else OceanBlue,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (revealed) "Shown" else "Hint",
            color = if (revealed) InkSecondary else OceanBlue,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SkipButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(48.dp)
            .testTag("skip_question_button")
    ) {
        Icon(
            imageVector = AppIcons.SkipNext,
            contentDescription = "Skip question",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MiniQuizPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

fun formatTimer(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

private fun brushRegionHint(pointId: String): String = when (pointId) {
    "geo_soil_forest" -> "High-altitude Himalayan mountain belt across the far north & north-east"
    "geo_soil_alluvial" -> "Fertile Northern Plains & river deltas stretching towards the eastern coast"
    "geo_soil_red_yellow" -> "Eastern & southern plateau interior region"
    "geo_soil_black" -> "Central-western Deccan lava plateau region"
    "geo_soil_laterite" -> "Heavy-rainfall belt along the Western Ghats coast & north-eastern hills"
    "geo_soil_arid" -> "Dry sandy desert belt along the far western border"
    "geo_agri_rice" -> "Warm, high-rainfall eastern & coastal monsoon rice belt"
    "geo_agri_wheat" -> "Cool, irrigated north-western plains wheat belt"
    else -> "Focus on the broad geographic belt on the map"
}
