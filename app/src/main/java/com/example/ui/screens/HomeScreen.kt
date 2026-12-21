package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffects
import com.example.data.InteractionMode
import com.example.data.MapPoint
import com.example.data.OverallStats
import com.example.data.SubGroupStyles
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AtlasNavy
import com.example.ui.theme.AtlasNavyLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GeographyTeal
import com.example.ui.theme.GeographyTealSoft
import com.example.ui.theme.HistoryAmber
import com.example.ui.theme.HistoryAmberSoft
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueSoft
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft
import java.util.Calendar

private data class HomeTopicSection(
    val title: String,
    val subject: String,
    val subGroups: List<String>
)

private val HOME_GEOGRAPHY_SECTIONS = listOf(
    HomeTopicSection(
        title = "Land & Water",
        subject = "Geography",
        subGroups = listOf("Major Soil Types", "Major Dams")
    ),
    HomeTopicSection(
        title = "Agriculture",
        subject = "Geography",
        subGroups = listOf("Major Crop Areas", "Major Producer States")
    ),
    HomeTopicSection(
        title = "Minerals & Energy",
        subject = "Geography",
        subGroups = listOf(
            "Iron Ore Mines",
            "Coal Mines",
            "Oil Fields",
            "Thermal Power Plants",
            "Nuclear Power Plants"
        )
    ),
    HomeTopicSection(
        title = "Manufacturing",
        subject = "Geography",
        subGroups = listOf(
            "Cotton Textile Industries",
            "Iron and Steel Plants",
            "Software Technology Parks"
        )
    ),
    HomeTopicSection(
        title = "Lifelines",
        subject = "Geography",
        subGroups = listOf("Major Sea Ports", "International Airports")
    )
)

@Composable
fun HomeScreen(
    studentName: String,
    overallStats: OverallStats,
    allPoints: List<MapPoint>,
    searchQuery: String,
    searchResults: List<MapPoint>,
    mistakeCount: Int,
    onSearchChange: (String) -> Unit,
    onSearchResultClick: (MapPoint) -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenPracticeSetup: () -> Unit,
    onOpenMistakeBank: () -> Unit,
    onQuickSubGroupOpen: (chapter: String, subGroup: String) -> Unit,
    onEditNameClick: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val pointsBySubGroup = remember(allPoints) {
        allPoints.groupBy { it.subGroup }
    }
    val historySubGroups = remember(allPoints) {
        allPoints.filter { it.subject.equals("History", ignoreCase = true) }
            .map { it.subGroup }
            .distinct()
    }
    val displayName = studentName.trim().ifBlank { "Student" }
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val initial = remember(displayName) {
        displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background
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
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Warm Personalized Greeting + Overall Stats Hero Card
                item(key = "home_hero", contentType = "hero") {
                    val heroBrush = remember {
                        Brush.linearGradient(
                            listOf(AtlasNavy, AtlasNavyLight, Color(0xFF0E4A5F))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(heroBrush)
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$greeting,",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OceanBlueSoft
                                    )
                                    Text(
                                        text = "$displayName!",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("home_student_greeting")
                                    )
                                    Text(
                                        text = "Ready for today's map practice?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    onClick = onEditNameClick,
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_avatar_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Compact Overall Stats Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                HomeOverallStat(
                                    value = if (overallStats.totalAttempts > 0) "${overallStats.accuracyPercent}%" else "—",
                                    label = "Accuracy"
                                )
                                HomeOverallStat(
                                    value = overallStats.totalAttempts.toString(),
                                    label = "Practiced"
                                )
                                HomeOverallStat(
                                    value = overallStats.mistakeCount.toString(),
                                    label = "Mistakes"
                                )
                                HomeOverallStat(
                                    value = overallStats.totalLocations.toString(),
                                    label = "Locations"
                                )
                            }
                        }
                    }
                }

                // Quick Search Bar
                item(key = "home_search", contentType = "search") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            SoundEffects.playBack()
                                            onSearchChange("")
                                        },
                                        modifier = Modifier.testTag("clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_search_input")
                        )

                        AnimatedVisibility(
                            visible = searchQuery.isNotBlank(),
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                if (searchResults.isEmpty()) {
                                    Text(
                                        text = "No locations match \"$searchQuery\".",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                } else {
                                    Column {
                                        searchResults.forEachIndexed { idx, pt ->
                                            val style = SubGroupStyles.forSubGroup(pt.subGroup)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSearchResultClick(pt) }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                                    .testTag("search_result_${pt.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = style.softColor,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = style.icon,
                                                            contentDescription = null,
                                                            tint = style.color,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = pt.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (pt.interactionMode == com.example.data.InteractionMode.BRUSH_AREA) {
                                                            pt.subGroup
                                                        } else {
                                                            "${pt.state} • ${pt.subGroup}"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (idx < searchResults.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Quick Action Tiles
                item(key = "home_quick_actions", contentType = "quick_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            label = "All Maps",
                            icon = AppIcons.Map,
                            iconTint = OceanBlue,
                            iconBg = OceanBlueSoft,
                            badgeCount = null,
                            testTag = "nav_curriculum_card",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCurriculum
                        )
                        QuickActionTile(
                            label = "Practice Quiz",
                            icon = AppIcons.Quiz,
                            iconTint = GeographyTeal,
                            iconBg = GeographyTealSoft,
                            badgeCount = null,
                            testTag = "nav_practice_card",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenPracticeSetup
                        )
                        QuickActionTile(
                            label = "Mistakes",
                            icon = AppIcons.BookmarkRemove,
                            iconTint = if (mistakeCount > 0) WrongRed else CorrectGreen,
                            iconBg = if (mistakeCount > 0) WrongRedSoft else Color(0xFFDCFCE7),
                            badgeCount = mistakeCount,
                            testTag = "nav_mistakes_card",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenMistakeBank
                        )
                    }
                }

                // History Subsection
                if (historySubGroups.isNotEmpty()) {
                    item(key = "home_history_header", contentType = "sec_header") {
                        SectionHeaderRow(
                            title = "History",
                            icon = AppIcons.HistoryEdu,
                            accent = HistoryAmber,
                            softBg = HistoryAmberSoft
                        )
                    }
                    item(key = "home_history_grid", contentType = "topic_grid") {
                        TopicGrid(
                            subGroups = historySubGroups,
                            pointsBySubGroup = pointsBySubGroup,
                            onTopicClick = onQuickSubGroupOpen
                        )
                    }
                }

                // Geography Subsection Header
                item(key = "home_geo_header", contentType = "sec_header") {
                    SectionHeaderRow(
                        title = "Geography",
                        icon = AppIcons.Public,
                        accent = GeographyTeal,
                        softBg = GeographyTealSoft
                    )
                }

                // Categorized Geography Subsections
                HOME_GEOGRAPHY_SECTIONS.forEach { section ->
                    val availableSubGroups = section.subGroups.filter { pointsBySubGroup.containsKey(it) }
                    if (availableSubGroups.isNotEmpty()) {
                        item(key = "geo_sec_${section.title}", contentType = "topic_grid") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                TopicGrid(
                                    subGroups = availableSubGroups,
                                    pointsBySubGroup = pointsBySubGroup,
                                    onTopicClick = onQuickSubGroupOpen
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun HomeOverallStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OceanBlueSoft
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    icon: ImageVector,
    accent: Color,
    softBg: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Surface(
            color = softBg,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    badgeCount: Int?,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount != null && badgeCount > 0) {
                        Badge(
                            containerColor = WrongRed,
                            contentColor = Color.White
                        ) {
                            Text(badgeCount.toString())
                        }
                    }
                }
            ) {
                Surface(
                    color = iconBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TopicGrid(
    subGroups: List<String>,
    pointsBySubGroup: Map<String, List<MapPoint>>,
    onTopicClick: (chapter: String, subGroup: String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        subGroups.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                rowItems.forEach { subGroup ->
                    val pts = pointsBySubGroup[subGroup].orEmpty()
                    val chapter = pts.firstOrNull()?.chapter.orEmpty()
                    val mode = pts.firstOrNull()?.interactionMode ?: InteractionMode.PIN_DROP
                    TopicCard(
                        subGroup = subGroup,
                        count = pts.size,
                        mode = mode,
                        modifier = Modifier.weight(1f),
                        onClick = { onTopicClick(chapter, subGroup) }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TopicCard(
    subGroup: String,
    count: Int,
    mode: InteractionMode,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val sgStyle = SubGroupStyles.forSubGroup(subGroup)
    val metaText = when (mode) {
        InteractionMode.BRUSH_AREA -> if (count == 1) "1 area" else "$count areas"
        InteractionMode.STATE_SELECT -> if (count == 1) "1 crop" else "$count crops"
        InteractionMode.PIN_DROP -> if (count == 1) "1 point" else "$count points"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.testTag("quick_subgroup_$subGroup")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = sgStyle.softColor,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = sgStyle.icon,
                        contentDescription = null,
                        tint = sgStyle.color,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sgStyle.shortTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
