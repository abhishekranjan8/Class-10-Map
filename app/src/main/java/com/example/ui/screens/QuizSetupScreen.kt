package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HitRadiusLevel
import com.example.data.QuizConfig
import com.example.data.QuizInputStyle
import com.example.data.QuizMode
import com.example.data.QuizScopeType
import com.example.data.SubGroupStyles
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AtlasNavy
import com.example.ui.theme.GeographyTeal
import com.example.ui.theme.HistoryAmber
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.WrongRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSetupScreen(
    config: QuizConfig,
    chapters: List<Pair<String, String>>,
    subGroups: List<Triple<String, String, String>>,
    mistakeCount: Int,
    resolvedQuestionCount: Int,
    hitRadiusLevel: HitRadiusLevel,
    onBack: () -> Unit,
    onModeChange: (QuizMode) -> Unit,
    onInputStyleChange: (QuizInputStyle) -> Unit,
    onScopeChange: (QuizScopeType) -> Unit,
    onSubGroupChange: (String) -> Unit,
    onSingleChapterChange: (String) -> Unit,
    onToggleMultiChapter: (String) -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onStartQuiz: () -> Unit,
    isActive: Boolean = true,
    listState: LazyListState = rememberLazyListState()
) {
    BackHandler(enabled = isActive) { onBack() }

    val heroSubtitle = when (config.scopeType) {
        QuizScopeType.SINGLE_SUBGROUP -> config.selectedSubGroup.ifBlank { "Pick a sub-group" }
        QuizScopeType.SINGLE_CHAPTER -> config.selectedSingleChapter.ifBlank { "Pick a chapter" }
        QuizScopeType.MULTI_CHAPTER -> "${config.selectedChapters.size} chapters selected"
        QuizScopeType.FULL_SYLLABUS -> "Complete Class 10 syllabus"
        QuizScopeType.MISTAKE_BANK -> "$mistakeCount saved weak point${if (mistakeCount == 1) "" else "s"}"
    }

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Quiz Setup",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Choose mode, topics & start",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("setup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onStartQuiz,
                        enabled = resolvedQuestionCount > 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(50.dp)
                            .testTag("start_quiz_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (resolvedQuestionCount == 0) {
                                "Select at least 1 location"
                            } else {
                                "Start Quiz • $resolvedQuestionCount Items"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Ready-to-Quiz Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(AtlasNavy, GeographyTeal)
                                )
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "$resolvedQuestionCount ${if (resolvedQuestionCount == 1) "item" else "items"}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = hitRadiusLevel.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.95f),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = config.scopeType.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = heroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Quiz,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Step 1: Mode Selector
                item {
                    SectionLabel(step = "1", title = "Quiz Mode")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeOptionCard(
                            selected = config.mode == QuizMode.PRACTICE,
                            title = "Practice",
                            subtitle = "Hints enabled",
                            icon = AppIcons.Lightbulb,
                            accent = OceanBlue,
                            testTag = "mode_practice_card",
                            modifier = Modifier.weight(1f),
                            onClick = { onModeChange(QuizMode.PRACTICE) }
                        )
                        ModeOptionCard(
                            selected = config.mode == QuizMode.QUICK_TEST,
                            title = "Quick Test",
                            subtitle = "Exam style",
                            icon = AppIcons.Timer,
                            accent = HistoryAmber,
                            testTag = "mode_quick_test_card",
                            modifier = Modifier.weight(1f),
                            onClick = { onModeChange(QuizMode.QUICK_TEST) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Question Style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        QuizInputStyle.entries.forEachIndexed { idx, style ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = QuizInputStyle.entries.size
                                ),
                                selected = config.inputStyle == style,
                                onClick = { onInputStyleChange(style) },
                                modifier = Modifier.testTag("setup_style_${style.name.lowercase()}")
                            ) {
                                Text(style.shortLabel, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = config.inputStyle.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // Step 2: Visual 2x2 Scope Grid + Mistake Bank Bar
                item {
                    SectionLabel(step = "2", title = "Pick Topics")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScopeTile(
                                selected = config.scopeType == QuizScopeType.SINGLE_SUBGROUP,
                                title = "Sub-topic",
                                subtitle = "e.g. Iron Ore Mines",
                                icon = AppIcons.Bookmark,
                                accent = GeographyTeal,
                                testTag = "scope_${QuizScopeType.SINGLE_SUBGROUP.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                                onClick = { onScopeChange(QuizScopeType.SINGLE_SUBGROUP) }
                            )
                            ScopeTile(
                                selected = config.scopeType == QuizScopeType.SINGLE_CHAPTER,
                                title = "One Chapter",
                                subtitle = "All items inside",
                                icon = AppIcons.MenuBook,
                                accent = OceanBlue,
                                testTag = "scope_${QuizScopeType.SINGLE_CHAPTER.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                                onClick = { onScopeChange(QuizScopeType.SINGLE_CHAPTER) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ScopeTile(
                                selected = config.scopeType == QuizScopeType.MULTI_CHAPTER,
                                title = "Multi-Chapter",
                                subtitle = "Mix chapters",
                                icon = AppIcons.CollectionsBookmark,
                                accent = Color(0xFF7C3AED),
                                testTag = "scope_${QuizScopeType.MULTI_CHAPTER.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                                onClick = { onScopeChange(QuizScopeType.MULTI_CHAPTER) }
                            )
                            ScopeTile(
                                selected = config.scopeType == QuizScopeType.FULL_SYLLABUS,
                                title = "Full Syllabus",
                                subtitle = "Complete mock",
                                icon = AppIcons.Public,
                                accent = HistoryAmber,
                                testTag = "scope_${QuizScopeType.FULL_SYLLABUS.name.lowercase()}",
                                modifier = Modifier.weight(1f),
                                onClick = { onScopeChange(QuizScopeType.FULL_SYLLABUS) }
                            )
                        }

                        // Dedicated Mistake Bank card
                        val isMistakeSelected = config.scopeType == QuizScopeType.MISTAKE_BANK
                        Card(
                            onClick = { onScopeChange(QuizScopeType.MISTAKE_BANK) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMistakeSelected) {
                                    WrongRed.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (isMistakeSelected) 2.dp else 1.dp,
                                color = if (isMistakeSelected) WrongRed else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scope_${QuizScopeType.MISTAKE_BANK.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isMistakeSelected) WrongRed else WrongRed.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (isMistakeSelected) Color.White else WrongRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = QuizScopeType.MISTAKE_BANK.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (mistakeCount == 0) {
                                            "No weak points saved yet"
                                        } else {
                                            "Revise your missed map locations"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (mistakeCount > 0) WrongRed else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "$mistakeCount",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (mistakeCount > 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Sub-group / Chapter Pickers
                item {
                    AnimatedVisibility(
                        visible = config.scopeType == QuizScopeType.SINGLE_SUBGROUP,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            SectionLabel(step = "3", title = "Choose Sub-topic")
                            Spacer(Modifier.height(8.dp))
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    subGroups.forEachIndexed { idx, (_, chapter, subGroup) ->
                                        val st = SubGroupStyles.forSubGroup(subGroup)
                                        val selected = config.selectedSubGroup == subGroup
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (selected) st.color.copy(alpha = 0.11f) else Color.Transparent)
                                                .clickable { onSubGroupChange(subGroup) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = if (selected) st.color else st.softColor,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = st.icon,
                                                        contentDescription = null,
                                                        tint = if (selected) Color.White else st.color,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = subGroup,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = chapter,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.CheckCircle else AppIcons.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (selected) st.color else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (idx < subGroups.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = config.scopeType == QuizScopeType.SINGLE_CHAPTER,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            SectionLabel(step = "3", title = "Choose Chapter")
                            Spacer(Modifier.height(8.dp))
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    chapters.forEachIndexed { idx, (subject, chapter) ->
                                        val selected = config.selectedSingleChapter == chapter
                                        val accent = if (subject == "History") HistoryAmber else GeographyTeal
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (selected) accent.copy(alpha = 0.11f) else Color.Transparent)
                                                .clickable { onSingleChapterChange(chapter) }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = if (selected) accent else accent.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = AppIcons.Map,
                                                        contentDescription = null,
                                                        tint = if (selected) Color.White else accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = chapter,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = subject,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent
                                                )
                                            }
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.CheckCircle else AppIcons.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (selected) accent else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (idx < chapters.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = config.scopeType == QuizScopeType.MULTI_CHAPTER,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            SectionLabel(step = "3", title = "Select Chapters")
                            Spacer(Modifier.height(8.dp))
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    chapters.forEachIndexed { idx, (subject, chapter) ->
                                        val checked = chapter in config.selectedChapters
                                        val accent = if (subject == "History") HistoryAmber else GeographyTeal
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (checked) accent.copy(alpha = 0.11f) else Color.Transparent)
                                                .clickable { onToggleMultiChapter(chapter) }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = if (checked) accent else accent.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, if (checked) accent else accent.copy(alpha = 0.35f)),
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (checked) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = chapter,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = subject,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent
                                                )
                                            }
                                        }
                                        if (idx < chapters.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Shuffle & Accuracy Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = OceanBlue.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = AppIcons.Shuffle,
                                        contentDescription = null,
                                        tint = OceanBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Shuffle Questions",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Random order • ${hitRadiusLevel.label} (${hitRadiusLevel.radiusPercent}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.shuffleQuestions,
                                onCheckedChange = onShuffleChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = GeographyTeal),
                                modifier = Modifier.testTag("shuffle_switch")
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(6.dp)) }
            }
        }
    }
}

@Composable
private fun SectionLabel(step: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            shape = CircleShape,
            modifier = Modifier.size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ModeOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = if (selected) accent else accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else accent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                if (selected) {
                    Surface(
                        color = accent,
                        shape = CircleShape,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScopeTile(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (selected) accent else accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
