package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffects
import com.example.data.ChapterStats
import com.example.data.InteractionMode
import com.example.data.MapPoint
import com.example.data.SubGroupStyles
import com.example.ui.theme.AppIcons
import com.example.ui.theme.GeographyTeal
import com.example.ui.theme.GeographyTealSoft
import com.example.ui.theme.HistoryAmber
import com.example.ui.theme.HistoryAmberSoft

/**
 * Flat LazyColumn row model so every chapter header, sub-group header, and location row
 * measures/draws independently in O(1) — zero giant monolithic cards and silky 60–120fps scrolling.
 */
private sealed interface CurriculumRow {
    val key: String
    val contentType: String

    data class SubjectHeader(
        val subject: String,
        val count: Int,
        val isHistory: Boolean
    ) : CurriculumRow {
        override val key: String = "sub_$subject"
        override val contentType: String = "subject_header"
    }

    data class ChapterHeader(
        val subject: String,
        val chapter: String,
        val subGroupCount: Int,
        val pointCount: Int,
        val stat: ChapterStats?,
        val isHistory: Boolean,
        val isExpanded: Boolean
    ) : CurriculumRow {
        override val key: String = "ch_${subject}_$chapter"
        override val contentType: String = "chapter_header"
    }

    data class SubGroupHeader(
        val chapter: String,
        val subGroup: String,
        val itemCount: Int
    ) : CurriculumRow {
        override val key: String = "sg_${chapter}_$subGroup"
        override val contentType: String = "subgroup_header"
    }

    data class PointRow(
        val point: MapPoint,
        val isLastInSubGroup: Boolean,
        val isLastInChapter: Boolean
    ) : CurriculumRow {
        override val key: String = "pt_${point.id}"
        override val contentType: String = "point_row"
    }

    data class ChapterGap(val id: String) : CurriculumRow {
        override val key: String = "gap_$id"
        override val contentType: String = "gap"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumScreen(
    allPoints: List<MapPoint>,
    chapterStats: List<ChapterStats>,
    onBack: () -> Unit,
    onViewChapterOnMap: (chapter: String) -> Unit,
    onViewSubGroupOnMap: (chapter: String, subGroup: String) -> Unit,
    onViewPointOnMap: (MapPoint) -> Unit,
    onPracticeChapter: (chapter: String) -> Unit,
    onPracticeSubGroup: (subGroup: String) -> Unit,
    onOpenOfficialCurriculum: () -> Unit = {},
    isActive: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    expandedChapters: MutableMap<String, Boolean> = remember {
        mutableStateMapOf<String, Boolean>().apply {
            allPoints.map { it.chapter }.distinct().forEach { put(it, true) }
        }
    }
) {
    BackHandler(enabled = isActive) { onBack() }

    val statsByChapter = remember(chapterStats) { chapterStats.associateBy { it.chapter } }
    var selectedSubject by rememberSaveable { mutableStateOf<String?>(null) }

    // Precompute expansion snapshot key so remember invalidates only when a chapter toggles
    val expandedSnapshot = remember(expandedChapters.toMap()) { expandedChapters.toMap() }

    val flatRows = remember(allPoints, statsByChapter, selectedSubject, expandedSnapshot) {
        val filtered = if (selectedSubject == null) allPoints
        else allPoints.filter { it.subject.equals(selectedSubject, ignoreCase = true) }
        val bySubject = filtered.groupBy { it.subject }

        val rows = ArrayList<CurriculumRow>(filtered.size + 48)
        bySubject.forEach { (subject, subjectPoints) ->
            val isHistory = subject.equals("History", ignoreCase = true)
            rows.add(CurriculumRow.SubjectHeader(subject, subjectPoints.size, isHistory))

            val byChapter = subjectPoints.groupBy { it.chapter }
            byChapter.forEach { (chapter, chPoints) ->
                val isExpanded = expandedSnapshot[chapter] != false
                val bySubGroup = chPoints.groupBy { it.subGroup }
                rows.add(
                    CurriculumRow.ChapterHeader(
                        subject = subject,
                        chapter = chapter,
                        subGroupCount = bySubGroup.size,
                        pointCount = chPoints.size,
                        stat = statsByChapter[chapter],
                        isHistory = isHistory,
                        isExpanded = isExpanded
                    )
                )
                if (isExpanded) {
                    val sgEntries = bySubGroup.entries.toList()
                    sgEntries.forEachIndexed { sgIdx, (subGroup, sgPoints) ->
                        val isLastSg = sgIdx == sgEntries.lastIndex
                        rows.add(
                            CurriculumRow.SubGroupHeader(
                                chapter = chapter,
                                subGroup = subGroup,
                                itemCount = sgPoints.size
                            )
                        )
                        sgPoints.forEachIndexed { ptIdx, pt ->
                            val isLastPt = ptIdx == sgPoints.lastIndex
                            rows.add(
                                CurriculumRow.PointRow(
                                    point = pt,
                                    isLastInSubGroup = isLastPt && !isLastSg,
                                    isLastInChapter = isLastPt && isLastSg
                                )
                            )
                        }
                    }
                }
                rows.add(CurriculumRow.ChapterGap("${subject}_$chapter"))
            }
        }
        rows
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Maps & Syllabus",
                                style = MaterialTheme.typography.titleLarge,
                                color = onSurface
                            )
                            Text(
                                text = "Find any map separated by topic",
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant,
                                lineHeight = 14.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("curriculum_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = onSurface
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = onOpenOfficialCurriculum,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .testTag("official_curriculum_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Description,
                                    contentDescription = "Official Curriculum",
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Official\nCurriculum",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 10.5.sp
                                    ),
                                    color = primaryColor,
                                    maxLines = 2
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceColor)
                )
                Column(modifier = Modifier.background(surfaceColor)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSubject == null,
                            onClick = {
                                SoundEffects.playTap()
                                selectedSubject = null
                            },
                            label = { Text("All (${allPoints.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryColor,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("curriculum_filter_all")
                        )
                        FilterChip(
                            selected = selectedSubject == "History",
                            onClick = {
                                SoundEffects.playTap()
                                selectedSubject = "History"
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.HistoryEdu,
                                    contentDescription = null,
                                    tint = if (selectedSubject == "History") Color.White else HistoryAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("History") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HistoryAmber,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("curriculum_filter_history")
                        )
                        FilterChip(
                            selected = selectedSubject == "Geography",
                            onClick = {
                                SoundEffects.playTap()
                                selectedSubject = "Geography"
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Public,
                                    contentDescription = null,
                                    tint = if (selectedSubject == "Geography") Color.White else GeographyTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Geography") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GeographyTeal,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("curriculum_filter_geography")
                        )
                    }
                    HorizontalDivider(color = outlineColor)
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                items(
                    items = flatRows,
                    key = { it.key },
                    contentType = { it.contentType }
                ) { row ->
                    when (row) {
                        is CurriculumRow.SubjectHeader -> {
                            val accent = if (row.isHistory) HistoryAmber else GeographyTeal
                            val softBg = if (row.isHistory) HistoryAmberSoft else GeographyTealSoft
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(softBg)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = row.subject.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accent
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${row.count} locations",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = onSurfaceVariant
                                )
                            }
                        }

                        is CurriculumRow.ChapterHeader -> {
                            val accent = if (row.isHistory) HistoryAmber else GeographyTeal
                            val headerShape = if (row.isExpanded) {
                                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                            } else {
                                RoundedCornerShape(16.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(headerShape)
                                    .background(surfaceColor)
                                    .border(1.dp, outlineColor, headerShape)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = !row.isExpanded
                                            SoundEffects.playToggle(next)
                                            expandedChapters[row.chapter] = next
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.chapter,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = onSurface,
                                            lineHeight = 20.sp
                                        )
                                        Text(
                                            text = "${row.subGroupCount} sub-group${if (row.subGroupCount > 1) "s" else ""} • ${row.pointCount} items",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant,
                                            lineHeight = 15.sp
                                        )
                                        val stat = row.stat
                                        if (stat != null && stat.attempts > 0) {
                                            Spacer(Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { stat.accuracyPercent / 100f },
                                                color = accent,
                                                trackColor = outlineColor,
                                                modifier = Modifier
                                                    .fillMaxWidth(0.75f)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (row.isExpanded) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                        contentDescription = null,
                                        tint = onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp)
                                        .padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onViewChapterOnMap(row.chapter) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("view_chapter_map_${row.chapter}")
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Map,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Chapter Map",
                                            color = primaryColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onPracticeChapter(row.chapter) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = primaryColor,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("practice_chapter_${row.chapter}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(text = "Quiz All", maxLines = 1)
                                    }
                                }
                            }
                        }

                        is CurriculumRow.SubGroupHeader -> {
                            val sgStyle = SubGroupStyles.forSubGroup(row.subGroup)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(surfaceColor)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(sgStyle.softColor)
                                    ) {
                                        Icon(
                                            imageVector = sgStyle.icon,
                                            contentDescription = null,
                                            tint = sgStyle.color,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = row.subGroup,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = sgStyle.color,
                                            lineHeight = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${row.itemCount} item${if (row.itemCount == 1) "" else "s"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(sgStyle.softColor)
                                            .clickable { onViewSubGroupOnMap(row.chapter, row.subGroup) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("view_subgroup_${row.chapter}_${row.subGroup}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Map,
                                            contentDescription = null,
                                            tint = sgStyle.color,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Map",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = sgStyle.color
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(primaryColor)
                                            .clickable { onPracticeSubGroup(row.subGroup) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .testTag("quiz_subgroup_${row.subGroup}")
                                    ) {
                                        Text(
                                            text = "Quiz",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }

                        is CurriculumRow.PointRow -> {
                            val pt = row.point
                            val bottomShape = if (row.isLastInChapter) {
                                RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                            } else {
                                RoundedCornerShape(0.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(bottomShape)
                                    .background(surfaceColor)
                                    .then(
                                        if (row.isLastInChapter) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = outlineColor,
                                                shape = bottomShape
                                            )
                                        } else Modifier
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onViewPointOnMap(pt) }
                                        .padding(
                                            start = 18.dp,
                                            end = 14.dp,
                                            top = 4.dp,
                                            bottom = if (row.isLastInChapter) 10.dp else 4.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "• ${pt.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = onSurface,
                                        lineHeight = 18.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (pt.interactionMode != InteractionMode.BRUSH_AREA) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = pt.state,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = onSurfaceVariant,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                                if (row.isLastInSubGroup) {
                                    HorizontalDivider(
                                        color = outlineColor.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        is CurriculumRow.ChapterGap -> {
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
                item(key = "curriculum_end_spacer", contentType = "gap") {
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}
