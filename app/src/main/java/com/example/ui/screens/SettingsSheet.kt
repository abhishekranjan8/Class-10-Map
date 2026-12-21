package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEffects
import com.example.data.AppThemeMode
import com.example.data.HitRadiusLevel
import com.example.data.PinPointingMode
import com.example.ui.theme.AppIcons
import com.example.ui.theme.GeographyTeal
import com.example.ui.theme.WrongRed

private val InfoExpandedAccent = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    studentName: String,
    themeMode: AppThemeMode,
    pinPointingMode: PinPointingMode,
    hitRadiusLevel: HitRadiusLevel,
    defaultShowLabels: Boolean,
    showQuizTimer: Boolean,
    immersiveFullscreen: Boolean,
    aboutOpen: Boolean,
    onDismiss: () -> Unit,
    onStudentNameChange: (String) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onPinPointingModeChange: (PinPointingMode) -> Unit,
    onHitRadiusChange: (HitRadiusLevel) -> Unit,
    onDefaultShowLabelsChange: (Boolean) -> Unit,
    onShowQuizTimerChange: (Boolean) -> Unit,
    onImmersiveFullscreenChange: (Boolean) -> Unit,
    onAboutToggle: (Boolean) -> Unit,
    onClearMistakesOnly: () -> Unit,
    onResetProgress: () -> Unit
) {
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }
    var disclaimerDialogOpen by remember { mutableStateOf(false) }
    var editNameOpen by remember { mutableStateOf(false) }
    var nameDraft by remember(studentName) { mutableStateOf(studentName) }

    var pointingModeInfoOpen by remember { mutableStateOf(false) }
    var hitRadiusInfoOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 0. Student Profile
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            SoundEffects.playTap()
                            nameDraft = studentName
                            editNameOpen = true
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("edit_student_name_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Student Name",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = studentName.ifBlank { "Tap to set your name" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit name",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            SettingsPartitionDivider()

            // 1. Theme Selector (Light / Dark / System)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = AppThemeMode.entries.size
                            ),
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            icon = {
                                val ic = when (mode) {
                                    AppThemeMode.LIGHT -> AppIcons.LightMode
                                    AppThemeMode.DARK -> AppIcons.DarkMode
                                    AppThemeMode.SYSTEM -> AppIcons.SettingsBrightness
                                }
                                Icon(ic, contentDescription = null)
                            },
                            modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }
            }

            SettingsPartitionDivider()

            // 2. Map Pointing Technique Selector (Center Pin vs Hold 1s)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeaderWithInfo(
                    title = "Map Pointing Technique",
                    expanded = pointingModeInfoOpen,
                    infoText = "Center Pin keeps a fixed teardrop pin in the center with a dotted accuracy circle—drag or zoom the map (1 or 2 fingers) and tap Check instantly. Hold 1s drops a pin after holding 1 second directly on a spot.",
                    onToggle = { pointingModeInfoOpen = !pointingModeInfoOpen },
                    testTag = "pointing_mode_info_button"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PinPointingMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = PinPointingMode.entries.size
                            ),
                            selected = pinPointingMode == mode,
                            onClick = { onPinPointingModeChange(mode) },
                            icon = {
                                val ic = when (mode) {
                                    PinPointingMode.CENTER_CROSSHAIR -> AppIcons.MyLocation
                                    PinPointingMode.HOLD_TO_PIN -> AppIcons.TouchApp
                                }
                                Icon(ic, contentDescription = null)
                            },
                            modifier = Modifier.testTag("pointing_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.shortLabel, maxLines = 1)
                        }
                    }
                }
            }

            SettingsPartitionDivider()

            // 3. Pin Drop Accuracy Tolerance with info icon
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionHeaderWithInfo(
                    title = "Pin Drop Accuracy",
                    expanded = hitRadiusInfoOpen,
                    infoText = "Controls how close your dropped pin must be to count as correct in Locate quizzes.",
                    onToggle = { hitRadiusInfoOpen = !hitRadiusInfoOpen },
                    testTag = "hit_radius_info_button"
                )
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        HitRadiusLevel.entries.forEachIndexed { idx, level ->
                            val selected = hitRadiusLevel == level
                            var showLevelInfo by remember { mutableStateOf(false) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onHitRadiusChange(level) }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("hit_radius_${level.name.lowercase()}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (selected) {
                                            AppIcons.RadioButtonChecked
                                        } else {
                                            AppIcons.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (selected) GeographyTeal else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "${level.label} (${level.radiusPercent}%)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    InlineInfoButton(
                                        expanded = showLevelInfo,
                                        contentDescription = "Info about ${level.label} accuracy",
                                        onClick = { showLevelInfo = !showLevelInfo }
                                    )
                                }
                                AnimatedVisibility(
                                    visible = showLevelInfo,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Text(
                                        text = level.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 36.dp, bottom = 6.dp, end = 8.dp)
                                    )
                                }
                            }
                            if (idx < HitRadiusLevel.entries.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            SettingsPartitionDivider()

            // 3. Quiz & Display Options (streamlined; sound/haptics/keep-screen-on/auto-retry/auto-hide-keyboard/CBSE style are ON by default)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quiz & Map Options",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        SettingSwitchRow(
                            icon = AppIcons.Fullscreen,
                            title = "Fullscreen on Maps & Quiz",
                            description = "Hides the status bar and 3-button navigation bar only while viewing a map or taking a quiz. Always stays visible on other screens.",
                            checked = immersiveFullscreen,
                            onCheckedChange = onImmersiveFullscreenChange,
                            testTag = "immersive_fullscreen_toggle"
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                        )
                        SettingSwitchRow(
                            icon = AppIcons.Timer,
                            title = "Show Quiz Timer",
                            description = "Displays elapsed time at the top right while taking a quiz or practice test.",
                            checked = showQuizTimer,
                            onCheckedChange = onShowQuizTimerChange,
                            testTag = "show_timer_toggle"
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                        )
                        SettingSwitchRow(
                            icon = null,
                            title = "Show Labels by Default",
                            description = "Turn this off to open Explore maps blank for self-testing from memory.",
                            checked = defaultShowLabels,
                            onCheckedChange = onDefaultShowLabelsChange,
                            testTag = "default_labels_toggle"
                        )
                    }
                }
            }

            SettingsPartitionDivider()

            // 4. Support, Disclaimer & About
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    InfoActionRow(
                        icon = AppIcons.BugReport,
                        title = "Report a Bug",
                        infoDescription = "Send feedback or bug reports to abhishekranjangolu2011@gmail.com",
                        testTag = "report_bug_row",
                        onClick = {
                            SoundEffects.playTap()
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:abhishekranjangolu2011@gmail.com")
                                putExtra(Intent.EXTRA_SUBJECT, "Bug Report - PinPoint SST (v1.0)")
                                putExtra(Intent.EXTRA_TEXT, "Describe the bug or suggestion:\n\n")
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Report Bug via Email"))
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Email: abhishekranjangolu2011@gmail.com",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                    )
                    InfoActionRow(
                        icon = AppIcons.Shield,
                        title = "Disclaimer",
                        infoDescription = "Read the independent educational use disclaimer shown at first launch.",
                        testTag = "disclaimer_row",
                        onClick = {
                            SoundEffects.playInfo()
                            disclaimerDialogOpen = true
                        }
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                    )
                    InfoActionRow(
                        icon = Icons.Rounded.Info,
                        title = "About",
                        infoDescription = "Version 1.0 • Built for Class 10 students by Abhishek Ranjan.",
                        testTag = "about_row",
                        onClick = { onAboutToggle(true) }
                    )
                }
            }

            SettingsPartitionDivider()

            // 5. Reset Progress
            OutlinedButton(
                onClick = {
                    SoundEffects.playTap()
                    confirmReset = true
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WrongRed.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("reset_progress_button")
            ) {
                Icon(AppIcons.RestartAlt, contentDescription = null, tint = WrongRed)
                Spacer(Modifier.width(6.dp))
                Text("Reset Progress & Mistake Bank", color = WrongRed)
            }

            Text(
                text = "Created by Abhishek Ranjan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp)
                    .testTag("settings_creator_credit")
            )
        }
    }

    if (editNameOpen) {
        val focusManager = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        AlertDialog(
            onDismissRequest = {
                SoundEffects.playBack()
                editNameOpen = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit Student Name", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Box(
                    modifier = Modifier.pointerInput(Unit) {
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        })
                    }
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { if (it.length <= 28) nameDraft = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                val clean = nameDraft.trim()
                                if (clean.isNotEmpty()) onStudentNameChange(clean)
                                editNameOpen = false
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = nameDraft.trim()
                        if (clean.isNotEmpty()) onStudentNameChange(clean)
                        else SoundEffects.playBack()
                        editNameOpen = false
                    }
                ) {
                    Text("Save", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    SoundEffects.playBack()
                    editNameOpen = false
                }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (disclaimerDialogOpen) {
        AlertDialog(
            onDismissRequest = {
                SoundEffects.playBack()
                disclaimerDialogOpen = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Disclaimer", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    text = APP_DISCLAIMER_TEXT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    SoundEffects.playBack()
                    disclaimerDialogOpen = false
                }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { onAboutToggle(false) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("About PinPoint SST", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "PinPoint SST is a clean, completely offline companion designed to help students master Class 10 Social Science map work with confidence.\n\n" +
                        "What's Inside:\n" +
                        "• High-resolution interactive maps organized topic by topic\n" +
                        "• In-app Official Curriculum reference (Pages 7–8)\n" +
                        "• Practice & Exam modes featuring Center Pin, Hold 1s, Brush Paint, State Tap, and Identify typing\n" +
                        "• Built-in Mistake Bank and automatic offline progress tracking\n\n" +
                        "Designed & Developed by: Abhishek Ranjan\n" +
                        "Version: 1.0\n" +
                        "Feedback & Support: abhishekranjangolu2011@gmail.com",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { onAboutToggle(false) }) {
                    Text("Close", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = {
                SoundEffects.playBack()
                confirmReset = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset progress?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "Clear only your Mistake Bank, or reset all chapter stats and mistakes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                        onDismiss()
                    }
                ) {
                    Text("Reset All", color = WrongRed)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            confirmReset = false
                            onClearMistakesOnly()
                        }
                    ) {
                        Text("Mistakes Only", color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = {
                        SoundEffects.playBack()
                        confirmReset = false
                    }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsPartitionDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    )
}

@Composable
private fun SectionHeaderWithInfo(
    title: String,
    expanded: Boolean,
    infoText: String,
    onToggle: () -> Unit,
    testTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            InlineInfoButton(
                expanded = expanded,
                contentDescription = "Info about $title",
                onClick = onToggle,
                testTag = testTag
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = infoText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector?,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    var infoExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                InlineInfoButton(
                    expanded = infoExpanded,
                    contentDescription = "Info about $title",
                    onClick = { infoExpanded = !infoExpanded },
                    testTag = "${testTag}_info"
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = GeographyTeal),
                modifier = Modifier.testTag(testTag)
            )
        }
        AnimatedVisibility(
            visible = infoExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = if (icon != null) 31.dp else 0.dp,
                    end = 56.dp,
                    bottom = 8.dp
                )
            )
        }
    }
}

@Composable
private fun InfoActionRow(
    icon: ImageVector,
    title: String,
    infoDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    var infoExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )
            InlineInfoButton(
                expanded = infoExpanded,
                contentDescription = "Info about $title",
                onClick = { infoExpanded = !infoExpanded }
            )
        }
        AnimatedVisibility(
            visible = infoExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = infoDescription,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 31.dp, end = 8.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun InlineInfoButton(
    expanded: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    SoundEffects.playInfo()
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = contentDescription,
            tint = if (expanded) {
                InfoExpandedAccent
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            },
            modifier = Modifier.size(18.dp)
        )
    }
}
