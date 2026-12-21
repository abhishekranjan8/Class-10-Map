package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IndiaStateMask
import com.example.data.InteractionMode
import com.example.data.MapPoint
import com.example.data.SubGroupStyles
import com.example.ui.components.IndiaMapCanvas
import com.example.ui.components.KeepScreenOnEffect
import com.example.ui.components.MapStateLabel
import com.example.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreMapScreen(
    allPoints: List<MapPoint>,
    stateMaskReady: Boolean,
    initialChapter: String,
    initialSubGroup: String?,
    highlightPointId: String?,
    title: String,
    defaultShowLabels: Boolean,
    hapticsEnabled: Boolean,
    keepScreenOn: Boolean = true,
    onBack: () -> Unit,
    onPracticeSubGroup: (String) -> Unit,
    onPracticeChapter: (String) -> Unit
) {
    KeepScreenOnEffect(keepScreenOn)
    BackHandler { onBack() }

    val chapterPoints = remember(allPoints, initialChapter) {
        allPoints.filter { it.chapter == initialChapter }
    }
    val subGroupsInChapter = remember(chapterPoints) {
        chapterPoints.map { it.subGroup }.distinct()
    }

    var showLabels by remember { mutableStateOf(defaultShowLabels) }
    var activeSubGroup by remember(initialChapter, initialSubGroup) {
        mutableStateOf(initialSubGroup)
    }

    val visiblePoints = remember(chapterPoints, activeSubGroup) {
        if (activeSubGroup == null) chapterPoints
        else chapterPoints.filter { it.subGroup == activeSubGroup }
    }

    val isProducerSubGroup = activeSubGroup == "Major Producer States"
    var showAllProducerCrops by remember(initialChapter, initialSubGroup) {
        mutableStateOf(false)
    }

    var selectedPoint by remember(initialChapter, initialSubGroup, highlightPointId) {
        mutableStateOf(
            visiblePoints.firstOrNull { it.id == highlightPointId }
                ?: if (visiblePoints.firstOrNull()?.interactionMode != InteractionMode.PIN_DROP) {
                    visiblePoints.firstOrNull()
                } else null
        )
    }
    // Brief card opens ONLY when tapping a location directly on the map (or deep-linking from search/summary)
    var showBriefCard by remember(initialChapter, initialSubGroup, highlightPointId) {
        mutableStateOf(highlightPointId != null)
    }
    var focusNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeSubGroup) {
        showAllProducerCrops = false
        val first = visiblePoints.firstOrNull()
        if (selectedPoint == null || visiblePoints.none { it.id == selectedPoint?.id }) {
            selectedPoint = if (first != null && first.interactionMode != InteractionMode.PIN_DROP) first else null
        }
        focusNonce++
    }

    val activeAreaTarget: MapPoint? = remember(selectedPoint, visiblePoints, showAllProducerCrops) {
        if (showAllProducerCrops) null
        else selectedPoint ?: visiblePoints.firstOrNull { it.interactionMode != InteractionMode.PIN_DROP }
    }

    val brushOverlayBitmap = remember(activeAreaTarget, stateMaskReady, showAllProducerCrops) {
        if (showAllProducerCrops || !stateMaskReady || activeAreaTarget == null ||
            activeAreaTarget.interactionMode != InteractionMode.BRUSH_AREA
        ) {
            null
        } else {
            IndiaStateMask.buildClippedBrushBeltBitmap(activeAreaTarget.id)
        }
    }

    val stateOverlayColors: Map<Int, Int> = remember(activeAreaTarget, visiblePoints, isProducerSubGroup, showAllProducerCrops) {
        if (isProducerSubGroup && showAllProducerCrops) {
            val map = mutableMapOf<Int, Int>()
            visiblePoints.forEach { pt ->
                val fill = IndiaStateMask.AREA_COLOR_BY_POINT_ID[pt.id]
                val sids = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[pt.id]
                if (fill != null && sids != null) {
                    sids.forEach { map[it] = fill }
                }
            }
            map
        } else if (activeAreaTarget != null && activeAreaTarget.interactionMode == InteractionMode.STATE_SELECT) {
            val fillArgb = IndiaStateMask.AREA_COLOR_BY_POINT_ID[activeAreaTarget.id]
            val targetStates = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[activeAreaTarget.id]
            if (fillArgb != null && targetStates != null) {
                targetStates.associateWith { fillArgb }
            } else {
                emptyMap()
            }
        } else {
            emptyMap()
        }
    }

    val stateLabels: List<MapStateLabel> = remember(
        activeAreaTarget,
        visiblePoints,
        isProducerSubGroup,
        showAllProducerCrops,
        showLabels
    ) {
        if (!showLabels) return@remember emptyList()
        if (isProducerSubGroup && showAllProducerCrops) {
            val labels = mutableListOf<MapStateLabel>()
            visiblePoints.forEach { pt ->
                val colorArgb = IndiaStateMask.AREA_COLOR_BY_POINT_ID[pt.id] ?: return@forEach
                val accent = Color(colorArgb).copy(alpha = 1f)
                IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[pt.id].orEmpty().forEach { sid ->
                    val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@forEach
                    val stateShort = IndiaStateMask.STATE_SHORT_NAMES[sid] ?: return@forEach
                    labels.add(
                        MapStateLabel(
                            text = "${pt.shortName} • $stateShort",
                            x = coord.first,
                            y = coord.second,
                            accentColor = accent,
                            filled = true
                        )
                    )
                }
            }
            labels
        } else if (activeAreaTarget != null && activeAreaTarget.interactionMode == InteractionMode.STATE_SELECT) {
            val colorArgb = IndiaStateMask.AREA_COLOR_BY_POINT_ID[activeAreaTarget.id]
            val accent = if (colorArgb != null) Color(colorArgb).copy(alpha = 1f) else Color(0xFF0F766E)
            IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[activeAreaTarget.id].orEmpty().mapNotNull { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@mapNotNull null
                val name = IndiaStateMask.STATE_NAMES[sid] ?: return@mapNotNull null
                MapStateLabel(
                    text = name,
                    x = coord.first,
                    y = coord.second,
                    accentColor = accent,
                    filled = true
                )
            }
        } else if (activeAreaTarget != null && activeAreaTarget.interactionMode == InteractionMode.BRUSH_AREA) {
            val colorArgb = IndiaStateMask.AREA_COLOR_BY_POINT_ID[activeAreaTarget.id]
            val accent = if (colorArgb != null) Color(colorArgb).copy(alpha = 1f) else Color(0xFF0F766E)
            IndiaStateMask.COVERED_STATES_BY_BRUSH_ID[activeAreaTarget.id].orEmpty().mapNotNull { sid ->
                val coord = IndiaStateMask.STATE_CENTER_COORDS[sid] ?: return@mapNotNull null
                val name = IndiaStateMask.STATE_SHORT_NAMES[sid] ?: return@mapNotNull null
                MapStateLabel(
                    text = name,
                    x = coord.first,
                    y = coord.second,
                    accentColor = accent,
                    filled = false
                )
            }
        } else {
            emptyList()
        }
    }

    // Balanced zoom so the entire state/pin cluster fits clearly inside the open map area
    val focusTarget: Pair<Float, Float>? = remember(selectedPoint, showAllProducerCrops) {
        if (showAllProducerCrops) return@remember null
        val pt = selectedPoint ?: return@remember null
        when (pt.interactionMode) {
            InteractionMode.STATE_SELECT -> {
                val sids = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[pt.id].orEmpty()
                val coords = sids.mapNotNull { IndiaStateMask.STATE_CENTER_COORDS[it] }
                if (coords.isNotEmpty()) {
                    val avgX = coords.map { it.first }.average().toFloat()
                    val avgY = coords.map { it.second }.average().toFloat()
                    avgX to avgY
                } else {
                    pt.x to pt.y
                }
            }
            InteractionMode.BRUSH_AREA -> null
            InteractionMode.PIN_DROP -> pt.x to pt.y
        }
    }
    val focusZoom: Float = remember(selectedPoint, showAllProducerCrops) {
        if (showAllProducerCrops) return@remember 1.0f
        val pt = selectedPoint ?: return@remember 1.0f
        when (pt.interactionMode) {
            InteractionMode.STATE_SELECT -> if (pt.id == "geo_agri_cotton") 1.32f else 1.45f
            InteractionMode.BRUSH_AREA -> 1.0f
            InteractionMode.PIN_DROP -> 1.25f
        }
    }

    val visibleSubGroups = remember(visiblePoints) {
        visiblePoints.map { it.subGroup }.distinct()
    }
    val hasAreaSelectorStrip = activeSubGroup != null && visiblePoints.any { it.interactionMode != InteractionMode.PIN_DROP }
    val showDetailCard = showBriefCard && selectedPoint != null && !showAllProducerCrops
    val highlightedLegendSubGroup = activeSubGroup ?: if (showDetailCard) selectedPoint?.subGroup else null

    val canvasPins = remember(visiblePoints, activeSubGroup) {
        if (activeSubGroup != null && visiblePoints.all { it.interactionMode != InteractionMode.PIN_DROP }) {
            emptyList()
        } else {
            visiblePoints.filter { it.interactionMode == InteractionMode.PIN_DROP }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = activeSubGroup ?: initialChapter,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (activeSubGroup != null) {
                                        "${visiblePoints.size} items • $initialChapter"
                                    } else {
                                        "${visibleSubGroups.size} sub-groups • ${visiblePoints.size} items"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("explore_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showLabels = !showLabels },
                                modifier = Modifier.testTag("toggle_labels_button")
                            ) {
                                Icon(
                                    imageVector = if (showLabels) AppIcons.Label else AppIcons.LabelOff,
                                    contentDescription = stringResource(R.string.cd_toggle_labels),
                                    tint = if (showLabels) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Moved Quiz shortcut to upper-right corner next to Labels toggle
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .padding(end = 10.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        val sgTarget = activeSubGroup ?: if (showDetailCard) selectedPoint?.subGroup else null
                                        if (sgTarget != null) onPracticeSubGroup(sgTarget)
                                        else onPracticeChapter(initialChapter)
                                    }
                                    .testTag("detail_practice_chapter_button")
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(20.dp),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "Quiz",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                    )

                    // Row 1: Sub-group switcher tabs (sleek horizontal scroll — zero map obstruction!)
                    if (subGroupsInChapter.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            subGroupsInChapter.forEach { sg ->
                                val st = SubGroupStyles.forSubGroup(sg)
                                val selected = activeSubGroup == sg
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        activeSubGroup = sg
                                        showAllProducerCrops = false
                                        showBriefCard = false
                                        val firstInSg = chapterPoints.firstOrNull { it.subGroup == sg }
                                        selectedPoint = if (firstInSg != null && firstInSg.interactionMode != InteractionMode.PIN_DROP) {
                                            firstInSg
                                        } else {
                                            null
                                        }
                                        focusNonce++
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = st.icon,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else st.color,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = st.shortTitle,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = st.color.copy(alpha = 0.35f),
                                        selectedBorderColor = st.color,
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.5.dp
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = st.softColor.copy(alpha = 0.32f),
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedContainerColor = st.color,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            val allSelected = activeSubGroup == null
                            FilterChip(
                                selected = allSelected,
                                onClick = {
                                    activeSubGroup = null
                                    showAllProducerCrops = false
                                    showBriefCard = false
                                    selectedPoint = null
                                    focusNonce++
                                },
                                label = {
                                    Text(
                                        text = "All (${chapterPoints.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                },
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = allSelected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.5.dp
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    // Row 2 (compact single-line horizontal strip!): Area / Producer Crop Selector Legend
                    if (hasAreaSelectorStrip) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isProducerSubGroup) {
                                FilterChip(
                                    selected = showAllProducerCrops,
                                    onClick = {
                                        showAllProducerCrops = true
                                        showBriefCard = false
                                        selectedPoint = null
                                        focusNonce++
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Layers,
                                            contentDescription = null,
                                            tint = if (showAllProducerCrops) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "All 6",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (showAllProducerCrops) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = showAllProducerCrops,
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.5.dp
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("producer_all_crops_chip")
                                )
                            }
                            visiblePoints.forEach { pt ->
                                val argb = IndiaStateMask.AREA_COLOR_BY_POINT_ID[pt.id]
                                val swatch = if (argb != null) Color(argb).copy(alpha = 1f) else MaterialTheme.colorScheme.primary
                                val isSel = !showAllProducerCrops && activeAreaTarget?.id == pt.id
                                val chipLabel = if (isProducerSubGroup && showLabels) {
                                    val stShort = when (pt.id) {
                                        "geo_agri_sugarcane" -> "UP"
                                        "geo_agri_cotton" -> "GJ·MH"
                                        "geo_agri_jute" -> "WB"
                                        else -> pt.state
                                    }
                                    "${pt.shortName} · $stShort"
                                } else {
                                    pt.shortName
                                }
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        showAllProducerCrops = false
                                        showBriefCard = false
                                        selectedPoint = pt
                                        focusNonce++
                                    },
                                    leadingIcon = {
                                        Surface(
                                            color = if (isSel) Color.White else swatch,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.size(9.dp)
                                        ) {}
                                    },
                                    label = {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSel,
                                        borderColor = swatch.copy(alpha = 0.4f),
                                        selectedBorderColor = swatch,
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.5.dp
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = swatch.copy(alpha = 0.08f),
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedContainerColor = swatch,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    } else if (visibleSubGroups.size > 1) {
                        // Compact single-line Google Maps pin color legend — highlights the active sub-group!
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            visibleSubGroups.forEach { sg ->
                                val st = SubGroupStyles.forSubGroup(sg)
                                val isActiveLegend = highlightedLegendSubGroup == sg
                                Surface(
                                    color = if (isActiveLegend) st.color else st.softColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (isActiveLegend) 1.5.dp else 1.dp,
                                        color = if (isActiveLegend) st.color else st.color.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            activeSubGroup = sg
                                            showAllProducerCrops = false
                                            showBriefCard = false
                                            val firstInSg = chapterPoints.firstOrNull { it.subGroup == sg }
                                            selectedPoint = if (firstInSg != null && firstInSg.interactionMode != InteractionMode.PIN_DROP) {
                                                firstInSg
                                            } else {
                                                null
                                            }
                                            focusNonce++
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PinSwatch(
                                            color = if (isActiveLegend) Color.White else st.color,
                                            holeColor = if (isActiveLegend) st.color else Color.White
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = st.shortTitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isActiveLegend) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isActiveLegend) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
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
                points = canvasPins,
                showLabels = showLabels,
                selectedPointId = if (showDetailCard) selectedPoint?.id else null,
                highlightPointId = null,
                stateOverlayColors = stateOverlayColors,
                stateLabels = stateLabels,
                customOverlayBitmap = brushOverlayBitmap,
                stateMaskReady = stateMaskReady,
                isQuizMode = false,
                hapticsEnabled = hapticsEnabled,
                focusTarget = focusTarget,
                focusZoom = focusZoom,
                focusTrigger = focusNonce,
                bottomOverlayPadding = if (showDetailCard) 122.dp else 14.dp,
                onPointTapped = {
                    showAllProducerCrops = false
                    selectedPoint = it
                    showBriefCard = true
                    focusNonce++
                },
                onEmptyTapNorm = { nx, ny ->
                    val sid = IndiaStateMask.stateIdAt(nx, ny)
                    if (isProducerSubGroup && showAllProducerCrops) {
                        val match = if (sid != 0) {
                            visiblePoints.firstOrNull { pt ->
                                sid in IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[pt.id].orEmpty()
                            }
                        } else null
                        if (match != null) {
                            showAllProducerCrops = false
                            selectedPoint = match
                            showBriefCard = true
                            focusNonce++
                        } else {
                            showBriefCard = false
                        }
                    } else if (activeAreaTarget != null && activeAreaTarget.interactionMode == InteractionMode.STATE_SELECT) {
                        val validStates = IndiaStateMask.PRODUCER_STATES_BY_POINT_ID[activeAreaTarget.id].orEmpty()
                        if (sid != 0 && sid in validStates) {
                            selectedPoint = activeAreaTarget
                            showBriefCard = true
                        } else {
                            showBriefCard = false
                        }
                    } else if (activeAreaTarget != null && activeAreaTarget.interactionMode == InteractionMode.BRUSH_AREA) {
                        val covered = IndiaStateMask.COVERED_STATES_BY_BRUSH_ID[activeAreaTarget.id].orEmpty()
                        if (sid != 0 && (covered.isEmpty() || sid in covered)) {
                            selectedPoint = activeAreaTarget
                            showBriefCard = true
                        } else {
                            showBriefCard = false
                        }
                    } else {
                        showBriefCard = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Compact, readable Brief Card: header strip + wide description flanked by side < / > buttons
            AnimatedVisibility(
                visible = showDetailCard,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                selectedPoint?.let { pt ->
                    val sgStyle = SubGroupStyles.forSubGroup(pt.subGroup)
                    val coveredStatesText = remember(pt.id) {
                        if (pt.interactionMode == InteractionMode.BRUSH_AREA) {
                            IndiaStateMask.COVERED_STATES_BY_BRUSH_ID[pt.id]
                                ?.mapNotNull { IndiaStateMask.STATE_SHORT_NAMES[it] }
                                ?.joinToString(", ")
                                .orEmpty()
                        } else ""
                    }
                    val currentIdx = remember(visiblePoints, pt.id) {
                        visiblePoints.indexOfFirst { it.id == pt.id }
                    }
                    val subLine = when {
                        pt.interactionMode == InteractionMode.BRUSH_AREA && showLabels && coveredStatesText.isNotBlank() ->
                            coveredStatesText
                        pt.interactionMode == InteractionMode.BRUSH_AREA ->
                            sgStyle.shortTitle
                        else -> pt.state
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)),
                        border = BorderStroke(1.dp, sgStyle.color.copy(alpha = 0.45f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_detail_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 8.dp)
                        ) {
                            // Top row: pin dot + title + state + close
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PinSwatch(color = sgStyle.color, size = 13.dp)
                                Spacer(Modifier.width(7.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pt.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subLine.isNotBlank()) {
                                        Text(
                                            text = subLine,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = sgStyle.color,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showBriefCard = false },
                                    modifier = Modifier.testTag("close_pin_detail_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_sheet),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Body row: wide readable full description flanked by side < and > buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (visiblePoints.size > 1 && currentIdx >= 0) {
                                    IconButton(
                                        onClick = {
                                            val prevIdx = if (currentIdx > 0) currentIdx - 1 else visiblePoints.lastIndex
                                            selectedPoint = visiblePoints[prevIdx]
                                            showBriefCard = true
                                            focusNonce++
                                        },
                                        modifier = Modifier.testTag("detail_prev_point_button")
                                    ) {
                                        Surface(
                                            color = sgStyle.softColor,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = AppIcons.ChevronLeft,
                                                    contentDescription = "Previous location",
                                                    tint = sgStyle.color,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = pt.note.ifBlank { "Tap another location on the map to view details." },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )

                                if (visiblePoints.size > 1 && currentIdx >= 0) {
                                    IconButton(
                                        onClick = {
                                            val nextIdx = if (currentIdx < visiblePoints.lastIndex) currentIdx + 1 else 0
                                            selectedPoint = visiblePoints[nextIdx]
                                            showBriefCard = true
                                            focusNonce++
                                        },
                                        modifier = Modifier.testTag("detail_next_point_button")
                                    ) {
                                        Surface(
                                            color = sgStyle.softColor,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = AppIcons.ChevronRight,
                                                    contentDescription = "Next location",
                                                    tint = sgStyle.color,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinSwatch(
    color: Color,
    holeColor: Color = Color.White,
    size: Dp = 13.dp
) {
    Canvas(modifier = Modifier.size(width = size * 0.85f, height = size)) {
        val h = this.size.height
        val cx = this.size.width / 2f
        val bulbR = h * 0.34f
        val cy = bulbR + 0.5.dp.toPx()
        val tipY = h - 0.5.dp.toPx()
        val sinA = 0.5736f
        val cosA = 0.8192f
        val dx = bulbR * cosA
        val dy = bulbR * sinA

        val pinPath = Path().apply {
            arcTo(
                rect = Rect(cx - bulbR, cy - bulbR, cx + bulbR, cy + bulbR),
                startAngleDegrees = 145f,
                sweepAngleDegrees = 250f,
                forceMoveTo = true
            )
            cubicTo(
                cx + dx * 0.86f, cy + bulbR * 1.16f,
                cx + bulbR * 0.28f, tipY - h * 0.14f,
                cx, tipY
            )
            cubicTo(
                cx - bulbR * 0.28f, tipY - h * 0.14f,
                cx - dx * 0.86f, cy + bulbR * 1.16f,
                cx - dx, cy + dy
            )
            close()
        }
        drawPath(pinPath, color = color)
        drawPath(
            pinPath,
            color = color.copy(alpha = 0.3f),
            style = Stroke(width = 0.6.dp.toPx(), join = StrokeJoin.Round)
        )
        drawCircle(color = holeColor, radius = bulbR * 0.42f, center = Offset(cx, cy))
    }
}

