package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffects
import com.example.data.IndiaStateMask
import com.example.data.InteractionMode
import com.example.data.MapBitmapCache
import com.example.data.MapDataLoader
import com.example.data.MapPoint
import com.example.data.QuizQuestionResult
import com.example.data.SubGroupStyles
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AtlasNavy
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.JakartaFamily
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PinHintBlue
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.WrongRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val HOLD_DURATION_MS = 1000L
private const val MIN_SCALE = 1.0f
private const val MAX_SCALE = 5.5f

@Immutable
data class MapStateLabel(
    val text: String,
    val x: Float,
    val y: Float,
    val accentColor: Color = AtlasNavy,
    val filled: Boolean = false
)

private data class MapViewport(
    val containerW: Float,
    val containerH: Float,
    val imgLeft: Float,
    val imgTop: Float,
    val imgW: Float,
    val imgH: Float
) {
    fun normToScreen(normX: Float, normY: Float, scale: Float, pan: Offset): Offset {
        val baseX = imgLeft + (normX / 100f) * imgW
        val baseY = imgTop + (normY / 100f) * imgH
        return Offset(
            x = (baseX - containerW / 2f) * scale + containerW / 2f + pan.x,
            y = (baseY - containerH / 2f) * scale + containerH / 2f + pan.y
        )
    }

    fun screenToNorm(screenPos: Offset, scale: Float, pan: Offset): Offset {
        val baseX = (screenPos.x - containerW / 2f - pan.x) / scale + containerW / 2f
        val baseY = (screenPos.y - containerH / 2f - pan.y) / scale + containerH / 2f
        return Offset(
            x = (((baseX - imgLeft) / imgW) * 100f).coerceIn(0f, 100f),
            y = (((baseY - imgTop) / imgH) * 100f).coerceIn(0f, 100f)
        )
    }

    fun panToCenter(normX: Float, normY: Float, targetScale: Float, verticalBiasFraction: Float = -0.08f): Offset {
        if (targetScale <= 1.01f) return Offset.Zero
        val baseX = imgLeft + (normX / 100f) * imgW
        val baseY = imgTop + (normY / 100f) * imgH
        val targetScreenY = containerH * (0.5f + verticalBiasFraction)
        val rawPan = Offset(
            x = -(baseX - containerW / 2f) * targetScale,
            y = targetScreenY - containerH / 2f - (baseY - containerH / 2f) * targetScale
        )
        return clampPan(targetScale, rawPan)
    }

    fun clampPan(scale: Float, pan: Offset, allowPanAtBaseScale: Boolean = false): Offset {
        if (!allowPanAtBaseScale && scale <= 1.01f) return Offset.Zero
        val maxPanX = if (allowPanAtBaseScale) {
            (imgW * scale) * 0.50f
        } else {
            ((imgW * scale) - containerW * 0.65f).coerceAtLeast(0f) / 2f + containerW * 0.25f
        }
        val maxPanY = if (allowPanAtBaseScale) {
            (imgH * scale) * 0.50f
        } else {
            ((imgH * scale) - containerH * 0.65f).coerceAtLeast(0f) / 2f + containerH * 0.25f
        }
        return Offset(
            x = pan.x.coerceIn(-maxPanX, maxPanX),
            y = pan.y.coerceIn(-maxPanY, maxPanY)
        )
    }
}

private fun computeViewport(containerW: Float, containerH: Float): MapViewport {
    val ratio = MapDataLoader.MAP_ASPECT_RATIO
    val imgW: Float
    val imgH: Float
    val imgLeft: Float
    val imgTop: Float
    if (containerW / containerH > ratio) {
        imgH = containerH
        imgW = containerH * ratio
        imgLeft = (containerW - imgW) / 2f
        imgTop = 0f
    } else {
        imgW = containerW
        imgH = containerW / ratio
        imgLeft = 0f
        imgTop = (containerH - imgH) / 2f
    }
    return MapViewport(containerW, containerH, imgLeft, imgTop, imgW, imgH)
}

@Composable
fun IndiaMapCanvas(
    modifier: Modifier = Modifier,
    points: List<MapPoint> = emptyList(),
    showLabels: Boolean = true,
    selectedPointId: String? = null,
    highlightPointId: String? = null,
    stateOverlayColors: Map<Int, Int> = emptyMap(),
    stateLabels: List<MapStateLabel> = emptyList(),
    customOverlayBitmap: ImageBitmap? = null,
    stateMaskReady: Boolean = true,
    isQuizMode: Boolean = false,
    interactionMode: InteractionMode = InteractionMode.PIN_DROP,
    quizAllowInput: Boolean = false,
    brushToolActive: Boolean = true,
    brushWidthDp: Float = 22f,
    brushStrokes: List<List<Pair<Float, Float>>> = emptyList(),
    quizResult: QuizQuestionResult? = null,
    hintTarget: MapPoint? = null,
    identifyTarget: MapPoint? = null,
    hintRadiusPercent: Float = 3.5f,
    hapticsEnabled: Boolean = true,
    resetTrigger: Any? = null,
    focusTarget: Pair<Float, Float>? = null,
    focusZoom: Float = 1.0f,
    focusTrigger: Any? = null,
    focusVerticalBias: Float = -0.06f,
    showResetZoomButton: Boolean = true,
    useCenterCrosshair: Boolean = false,
    bottomOverlayPadding: Dp = 14.dp,
    onPointTapped: (MapPoint) -> Unit = {},
    onEmptyTapNorm: ((normX: Float, normY: Float) -> Unit)? = null,
    onPinDropped: (normX: Float, normY: Float) -> Unit = { _, _ -> },
    onCenterNormChanged: (normX: Float, normY: Float) -> Unit = { _, _ -> },
    onHoldProgressChanged: (Float?) -> Unit = {},
    onStateTapped: (Int) -> Unit = {},
    onBrushStrokeAdded: (List<Pair<Float, Float>>) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    // 4K 3474x4096 RGB_565 bitmap decoded once off the main thread & cached globally (instant map opens!)
    var hdMapBitmap by remember { mutableStateOf(MapBitmapCache.peek()) }
    LaunchedEffect(Unit) {
        if (hdMapBitmap == null) {
            hdMapBitmap = withContext(Dispatchers.IO) { MapBitmapCache.loadBlocking(context) }
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var isDraggingMap by remember { mutableStateOf(false) }

    var holdFingerPos by remember { mutableStateOf<Offset?>(null) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var activeStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    val latestPoints by rememberUpdatedState(points)
    val latestOnPointTapped by rememberUpdatedState(onPointTapped)
    val latestOnEmptyTapNorm by rememberUpdatedState(onEmptyTapNorm)
    val latestOnPinDropped by rememberUpdatedState(onPinDropped)
    val latestOnCenterChanged by rememberUpdatedState(onCenterNormChanged)
    val latestOnHoldChanged by rememberUpdatedState(onHoldProgressChanged)
    val latestOnStateTapped by rememberUpdatedState(onStateTapped)
    val latestOnBrushAdded by rememberUpdatedState(onBrushStrokeAdded)
    val latestAllowInput by rememberUpdatedState(quizAllowInput)
    val latestBrushActive by rememberUpdatedState(brushToolActive)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestUseCrosshair by rememberUpdatedState(useCenterCrosshair)

    // Pre-measure label layouts once instead of on every pan/zoom frame!
    val labelStyle = remember {
        TextStyle(
            fontFamily = JakartaFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = AtlasNavy
        )
    }
    val selectedLabelStyle = remember(labelStyle) {
        labelStyle.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
    val orderedPoints = remember(points, selectedPointId, highlightPointId) {
        if (isQuizMode || points.isEmpty()) emptyList()
        else points.sortedBy {
            if (it.id == selectedPointId || it.id == highlightPointId) 1 else 0
        }
    }
    val measuredPinLabels = remember(points, selectedPointId, highlightPointId, textMeasurer) {
        if (isQuizMode || points.isEmpty()) emptyMap()
        else points.associate { pt ->
            val isSel = pt.id == selectedPointId || pt.id == highlightPointId
            pt.id to textMeasurer.measure(
                text = pt.shortName,
                style = if (isSel) selectedLabelStyle else labelStyle
            )
        }
    }
    val baseStateStyle = remember {
        TextStyle(
            fontFamily = JakartaFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = AtlasNavy
        )
    }
    val filledStateStyle = remember(baseStateStyle) {
        baseStateStyle.copy(
            fontSize = 10.5.sp,
            color = Color.White
        )
    }
    val measuredStateLabels = remember(stateLabels, textMeasurer) {
        if (stateLabels.isEmpty()) emptyList()
        else stateLabels.map { lbl ->
            lbl to textMeasurer.measure(
                text = lbl.text,
                style = if (lbl.filled) filledStateStyle else baseStateStyle
            )
        }
    }
    val measuredIdentifyLabel = remember(identifyTarget, quizResult, textMeasurer) {
        if (identifyTarget != null && quizResult != null) {
            textMeasurer.measure(
                text = identifyTarget.shortName,
                style = TextStyle(
                    fontFamily = JakartaFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        } else null
    }

    // Unconditional remember — fixes stale overlay bug when switching between BRUSH_AREA & STATE_SELECT!
    val stateMaskBitmap: ImageBitmap? = remember(stateOverlayColors, stateMaskReady) {
        if (!stateMaskReady || stateOverlayColors.isEmpty()) null
        else IndiaStateMask.buildOverlayBitmap(stateOverlayColors)
    }
    val overlayBitmap: ImageBitmap? = customOverlayBitmap ?: stateMaskBitmap

    LaunchedEffect(resetTrigger) {
        if (resetTrigger != null) {
            val startScale = scale
            val startPan = pan
            val anim = Animatable(0f)
            anim.animateTo(1f, spring(stiffness = 380f, dampingRatio = 0.85f)) {
                scale = startScale + (1f - startScale) * value
                pan = Offset(
                    x = startPan.x + (0f - startPan.x) * value,
                    y = startPan.y + (0f - startPan.y) * value
                )
            }
        }
    }

    // Only pulse when an active highlight/pin/hint is visible — zero wasted 60fps redraws while idle!
    val needsPulse = selectedPointId != null ||
        highlightPointId != null ||
        (isQuizMode && hintTarget != null && quizResult == null) ||
        (isQuizMode && identifyTarget != null && interactionMode == InteractionMode.PIN_DROP) ||
        (isQuizMode && quizResult != null && interactionMode == InteractionMode.PIN_DROP)

    val pulseRadiusFactor: Float
    val pulseAlpha: Float
    if (needsPulse) {
        val infiniteTransition = rememberInfiniteTransition(label = "mapPulse")
        val pr by infiniteTransition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseRadius"
        )
        val pa by infiniteTransition.animateFloat(
            initialValue = 0.40f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        pulseRadiusFactor = pr
        pulseAlpha = pa
    } else {
        pulseRadiusFactor = 1f
        pulseAlpha = 0f
    }

    // Exact match to 4K india_political_map.png ocean color for seamless edges
    val mapOceanEdge = Color(0xFFC7FEFF)
    val touchSlopPx = with(density) { 10.dp.toPx() }
    val tapRadiusPx = with(density) { 28.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(mapOceanEdge)
            .clipToBounds()
    ) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val viewport = remember(containerW, containerH) { computeViewport(containerW, containerH) }

        val crosshairActive = isQuizMode &&
            interactionMode == InteractionMode.PIN_DROP &&
            quizAllowInput &&
            useCenterCrosshair

        // Keep parent crosshair ref synced only once on reset/init (and inside draw/gestures with zero coroutine churn!)
        LaunchedEffect(viewport, crosshairActive) {
            if (crosshairActive) {
                val c = viewport.screenToNorm(Offset(containerW / 2f, containerH / 2f), scale, pan)
                latestOnCenterChanged(c.x, c.y)
            }
        }

        // Smooth camera glide when user switches between map points / states or keyboard resizes viewport
        LaunchedEffect(focusTrigger, viewport, focusVerticalBias, focusZoom) {
            if (focusTrigger != null) {
                val targetScale = focusZoom.coerceIn(MIN_SCALE, MAX_SCALE)
                val targetPan = if (focusTarget != null && targetScale > 1.01f) {
                    viewport.panToCenter(
                        focusTarget.first,
                        focusTarget.second,
                        targetScale,
                        verticalBiasFraction = focusVerticalBias
                    )
                } else {
                    Offset.Zero
                }
                val startScale = scale
                val startPan = pan
                if (abs(startScale - targetScale) > 0.01f || hypot(startPan.x - targetPan.x, startPan.y - targetPan.y) > 2f) {
                    val anim = Animatable(0f)
                    anim.animateTo(1f, spring(stiffness = 300f, dampingRatio = 0.88f)) {
                        scale = startScale + (targetScale - startScale) * value
                        pan = Offset(
                            x = startPan.x + (targetPan.x - startPan.x) * value,
                            y = startPan.y + (targetPan.y - startPan.y) * value
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(viewport, isQuizMode, interactionMode, crosshairActive) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        var moved = false
                        var multiTouch = false
                        var pinDroppedThisGesture = false

                        val isBrushNow = isQuizMode &&
                            interactionMode == InteractionMode.BRUSH_AREA &&
                            latestAllowInput &&
                            latestBrushActive

                        val isCrosshairNow = isQuizMode &&
                            interactionMode == InteractionMode.PIN_DROP &&
                            latestAllowInput &&
                            latestUseCrosshair

                        val isPinHoldNow = isQuizMode &&
                            interactionMode == InteractionMode.PIN_DROP &&
                            latestAllowInput &&
                            !latestUseCrosshair

                        if (isBrushNow) {
                            val n0 = viewport.screenToNorm(startPos, scale, pan)
                            activeStroke = listOf(n0.x to n0.y)
                        }

                        val holdJob = if (isPinHoldNow) {
                            scope.launch {
                                val startMs = System.currentTimeMillis()
                                holdFingerPos = startPos
                                holdProgress = 0f
                                latestOnHoldChanged(0f)
                                while (true) {
                                    val elapsed = System.currentTimeMillis() - startMs
                                    val frac = (elapsed.toFloat() / HOLD_DURATION_MS).coerceIn(0f, 1f)
                                    holdProgress = frac
                                    latestOnHoldChanged(frac)
                                    if (elapsed >= HOLD_DURATION_MS) {
                                        val norm = viewport.screenToNorm(startPos, scale, pan)
                                        if (latestHaptics) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        SoundEffects.playHoldComplete()
                                        pinDroppedThisGesture = true
                                        holdFingerPos = null
                                        holdProgress = 0f
                                        latestOnHoldChanged(null)
                                        latestOnPinDropped(norm.x, norm.y)
                                        break
                                    }
                                    delay(16L)
                                }
                            }
                        } else null

                        try {
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    multiTouch = true
                                    moved = true
                                    holdJob?.cancel()
                                    holdFingerPos = null
                                    holdProgress = 0f
                                    latestOnHoldChanged(null)
                                    if (isBrushNow) activeStroke = emptyList()

                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)

                                    val oldScale = scale
                                    val newScale = (oldScale * zoomChange).coerceIn(MIN_SCALE, MAX_SCALE)
                                    val scaleFactor = newScale / oldScale

                                    val focusOffset = Offset(
                                        x = centroid.x - containerW / 2f - pan.x,
                                        y = centroid.y - containerH / 2f - pan.y
                                    )
                                    val newPan = pan + panChange - focusOffset * (scaleFactor - 1f)
                                    scale = newScale
                                    pan = viewport.clampPan(newScale, newPan, allowPanAtBaseScale = isCrosshairNow)
                                    isDraggingMap = isCrosshairNow
                                    if (isCrosshairNow) {
                                        val c = viewport.screenToNorm(Offset(containerW / 2f, containerH / 2f), scale, pan)
                                        latestOnCenterChanged(c.x, c.y)
                                    }
                                    event.changes.forEach { it.consume() }
                                } else if (pressedCount == 1 && !pinDroppedThisGesture) {
                                    val change = event.changes.first()
                                    if (isBrushNow) {
                                        val n = viewport.screenToNorm(change.position, scale, pan)
                                        val last = activeStroke.lastOrNull()
                                        if (last == null || hypot(n.x - last.first, n.y - last.second) >= 0.7f) {
                                            activeStroke = activeStroke + (n.x to n.y)
                                        }
                                        change.consume()
                                    } else {
                                        val delta = change.position - change.previousPosition
                                        val distFromStart = hypot(
                                            change.position.x - startPos.x,
                                            change.position.y - startPos.y
                                        )
                                        if (distFromStart > touchSlopPx) {
                                            moved = true
                                            holdJob?.cancel()
                                            holdFingerPos = null
                                            holdProgress = 0f
                                            latestOnHoldChanged(null)
                                            if (isCrosshairNow) isDraggingMap = true
                                        }
                                        val canPanNow = isCrosshairNow || scale > 1.01f
                                        if (moved && canPanNow && (abs(delta.x) > 0.1f || abs(delta.y) > 0.1f)) {
                                            pan = viewport.clampPan(scale, pan + delta, allowPanAtBaseScale = isCrosshairNow)
                                            if (isCrosshairNow) {
                                                val c = viewport.screenToNorm(Offset(containerW / 2f, containerH / 2f), scale, pan)
                                                latestOnCenterChanged(c.x, c.y)
                                            }
                                            change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            isDraggingMap = false

                            if (isBrushNow && !multiTouch && activeStroke.size >= 2) {
                                latestOnBrushAdded(activeStroke)
                                if (latestHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            activeStroke = emptyList()

                            if (!moved && !multiTouch) {
                                val normTap = viewport.screenToNorm(startPos, scale, pan)
                                if (isQuizMode && interactionMode == InteractionMode.STATE_SELECT && latestAllowInput) {
                                    val sid = IndiaStateMask.stateIdAt(normTap.x, normTap.y)
                                    if (sid != 0) {
                                        if (latestHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        SoundEffects.playTap()
                                        latestOnStateTapped(sid)
                                    }
                                } else if (isQuizMode) {
                                    latestOnEmptyTapNorm?.invoke(normTap.x, normTap.y)
                                } else if (!isQuizMode) {
                                    var bestPoint: MapPoint? = null
                                    var bestDist = tapRadiusPx
                                    val pinBulbLiftPx = with(density) { 15.dp.toPx() }
                                    for (pt in latestPoints) {
                                        val sp = viewport.normToScreen(pt.x, pt.y, scale, pan)
                                        val dTip = hypot(sp.x - startPos.x, sp.y - startPos.y)
                                        val dBulb = hypot(sp.x - startPos.x, (sp.y - pinBulbLiftPx) - startPos.y)
                                        val d = minOf(dTip, dBulb)
                                        if (d < bestDist) {
                                            bestDist = d
                                            bestPoint = pt
                                        }
                                    }
                                    val hit = bestPoint
                                    if (hit != null) {
                                        if (latestHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        SoundEffects.playTap()
                                        latestOnPointTapped(hit)
                                    } else {
                                        val norm = viewport.screenToNorm(startPos, scale, pan)
                                        latestOnEmptyTapNorm?.invoke(norm.x, norm.y)
                                    }
                                }
                            }
                        } finally {
                            holdJob?.cancel()
                            holdFingerPos = null
                            holdProgress = 0f
                            isDraggingMap = false
                            latestOnHoldChanged(null)
                            activeStroke = emptyList()
                        }
                    }
                }
        ) {
            // Razor-Sharp Direct 4K Canvas Rendering (zero graphicsLayer blur at ANY zoom!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tl = viewport.normToScreen(0f, 0f, scale, pan)
                val br = viewport.normToScreen(100f, 100f, scale, pan)
                val dstOffset = IntOffset(tl.x.roundToInt(), tl.y.roundToInt())
                val dstSize = IntSize(
                    (br.x - tl.x).roundToInt().coerceAtLeast(1),
                    (br.y - tl.y).roundToInt().coerceAtLeast(1)
                )

                // 0. Base 4K 3474x4096 India Political Map (hardware bilinear = crisp AND 60/120fps smooth!)
                hdMapBitmap?.let { bmp ->
                    drawImage(
                        image = bmp,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        filterQuality = FilterQuality.Low
                    )
                }

                // 1. Crisp HD 800x943 State Shading / Producer States / Brush Belt Overlay
                overlayBitmap?.let { bmp ->
                    drawImage(
                        image = bmp,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        filterQuality = if (isDraggingMap) FilterQuality.Low else FilterQuality.Medium
                    )
                }

                // 2. Brush strokes (user painting in Quiz Mode)
                val allStrokes = if (activeStroke.size >= 2) brushStrokes + listOf(activeStroke) else brushStrokes
                if (allStrokes.isNotEmpty()) {
                    val strokeColor = if (quizResult == null) {
                        OceanBlue.copy(alpha = 0.42f)
                    } else if (quizResult.isCorrect) {
                        CorrectGreen.copy(alpha = 0.35f)
                    } else {
                        WrongRed.copy(alpha = 0.32f)
                    }
                    val pxWidth = brushWidthDp.dp.toPx() * (0.65f + 0.35f * scale)
                    for (stroke in allStrokes) {
                        if (stroke.size < 2) continue
                        val path = Path()
                        stroke.forEachIndexed { idx, (nx, ny) ->
                            val sp = viewport.normToScreen(nx, ny, scale, pan)
                            if (idx == 0) path.moveTo(sp.x, sp.y) else path.lineTo(sp.x, sp.y)
                        }
                        drawPath(
                            path = path,
                            color = strokeColor,
                            style = Stroke(
                                width = pxWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // 3. Practice Mode Hint pulsing halo (for PIN_DROP mode)
                if (isQuizMode && interactionMode == InteractionMode.PIN_DROP && hintTarget != null && quizResult == null) {
                    val hashSeed = hintTarget.state.hashCode()
                    val offsetX = ((hashSeed and 7) - 3) * 0.7f
                    val offsetY = (((hashSeed shr 3) and 7) - 3) * 0.7f
                    val hintCenter = viewport.normToScreen(
                        (hintTarget.x + offsetX).coerceIn(5f, 95f),
                        (hintTarget.y + offsetY).coerceIn(5f, 95f),
                        scale,
                        pan
                    )
                    val baseHintPx = (viewport.imgW * 0.085f) * scale
                    drawCircle(
                        color = PinHintBlue.copy(alpha = pulseAlpha * 0.65f),
                        radius = baseHintPx * pulseRadiusFactor,
                        center = hintCenter
                    )
                    drawCircle(
                        color = PinHintBlue.copy(alpha = 0.55f),
                        radius = baseHintPx * pulseRadiusFactor,
                        center = hintCenter,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    )
                }

                // 4. Study / Explore Mode Distinct Sub-Group Pins & Shapes (pre-sorted & pre-measured!)
                if (!isQuizMode && orderedPoints.isNotEmpty()) {
                    for (pt in orderedPoints) {
                        val pos = viewport.normToScreen(pt.x, pt.y, scale, pan)
                        if (pos.x < -60f || pos.x > size.width + 60f || pos.y < -60f || pos.y > size.height + 60f) continue

                        val isSelected = pt.id == selectedPointId || pt.id == highlightPointId
                        val sgStyle = SubGroupStyles.forSubGroup(pt.subGroup)
                        val pinHeight = if (isSelected) 34.dp.toPx() else 26.dp.toPx()
                        val bulbRadius = pinHeight * 0.34f
                        val bulbCenter = Offset(pos.x, pos.y - pinHeight + bulbRadius)

                        if (isSelected) {
                            drawCircle(
                                color = sgStyle.color.copy(alpha = pulseAlpha * 0.9f),
                                radius = bulbRadius * 2.1f * pulseRadiusFactor,
                                center = bulbCenter
                            )
                            drawCircle(
                                color = sgStyle.color.copy(alpha = pulseAlpha * 0.5f),
                                radius = 9.dp.toPx() * pulseRadiusFactor,
                                center = pos
                            )
                        }

                        drawLocationPin(
                            tip = pos,
                            pinHeight = pinHeight,
                            fillColor = sgStyle.color,
                            isSelected = isSelected
                        )

                        if (showLabels || isSelected) {
                            val measured = measuredPinLabels[pt.id] ?: continue
                            val padX = 6.dp.toPx()
                            val padY = 2.dp.toPx()
                            val boxW = measured.size.width + padX * 2
                            val boxH = measured.size.height + padY * 2
                            val topLeftX = (pos.x - boxW / 2f).coerceIn(4f, size.width - boxW - 4f)
                            val topLeftY = (pos.y - pinHeight - boxH - 4.dp.toPx()).coerceAtLeast(4f)

                            drawRoundRect(
                                color = if (isSelected) AtlasNavy else SurfaceWhite.copy(alpha = 0.94f),
                                topLeft = Offset(topLeftX, topLeftY),
                                size = Size(boxW, boxH),
                                cornerRadius = CornerRadius(6.dp.toPx())
                            )
                            drawRoundRect(
                                color = if (isSelected) AtlasNavy else sgStyle.color.copy(alpha = 0.55f),
                                topLeft = Offset(topLeftX, topLeftY),
                                size = Size(boxW, boxH),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            drawText(measured, topLeft = Offset(topLeftX + padX, topLeftY + padY))
                        }
                    }
                }

                // 5. Crisp State / Collective Area Name Pills directly on shaded states/belts (cached layouts!)
                if (measuredStateLabels.isNotEmpty()) {
                    for ((lbl, measured) in measuredStateLabels) {
                        val pos = viewport.normToScreen(lbl.x, lbl.y, scale, pan)
                        if (pos.x < -80f || pos.x > size.width + 80f || pos.y < -40f || pos.y > size.height + 40f) continue
                        val padX = 6.dp.toPx()
                        val padY = 2.5.dp.toPx()
                        val boxW = measured.size.width + padX * 2
                        val boxH = measured.size.height + padY * 2
                        val tlX = (pos.x - boxW / 2f).coerceIn(4f, size.width - boxW - 4f)
                        val tlY = (pos.y - boxH / 2f).coerceIn(4f, size.height - boxH - 4f)

                        drawRoundRect(
                            color = if (lbl.filled) lbl.accentColor.copy(alpha = 0.94f) else SurfaceWhite.copy(alpha = 0.94f),
                            topLeft = Offset(tlX, tlY),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(7.dp.toPx())
                        )
                        drawRoundRect(
                            color = lbl.accentColor.copy(alpha = if (lbl.filled) 1f else 0.72f),
                            topLeft = Offset(tlX, tlY),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(7.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        drawText(measured, topLeft = Offset(tlX + padX, tlY + padY))
                    }
                }

                // 6. Quiz Mode Overlays (Identify unlabelled pin OR Locate pin-drop feedback)
                if (isQuizMode && identifyTarget != null && interactionMode == InteractionMode.PIN_DROP) {
                    val markPos = viewport.normToScreen(identifyTarget.x, identifyTarget.y, scale, pan)
                    val pinColor = when {
                        quizResult == null -> SubGroupStyles.forSubGroup(identifyTarget.subGroup).color
                        quizResult.isCorrect -> CorrectGreen
                        else -> WrongRed
                    }
                    drawCircle(
                        color = pinColor.copy(alpha = pulseAlpha * 0.95f),
                        radius = 22.dp.toPx() * pulseRadiusFactor,
                        center = Offset(markPos.x, markPos.y - 20.dp.toPx())
                    )
                    drawCircle(
                        color = pinColor.copy(alpha = pulseAlpha * 0.55f),
                        radius = 10.dp.toPx() * pulseRadiusFactor,
                        center = markPos
                    )
                    drawLocationPin(
                        tip = markPos,
                        pinHeight = 36.dp.toPx(),
                        fillColor = pinColor,
                        isSelected = true
                    )
                    // Reveal short name pill ONLY AFTER answering
                    if (quizResult != null && measuredIdentifyLabel != null) {
                        val measured = measuredIdentifyLabel
                        val padX = 7.dp.toPx()
                        val padY = 3.dp.toPx()
                        val boxW = measured.size.width + padX * 2
                        val boxH = measured.size.height + padY * 2
                        val tlX = (markPos.x - boxW / 2f).coerceIn(4f, size.width - boxW - 4f)
                        val tlY = (markPos.y - 36.dp.toPx() - boxH - 5.dp.toPx()).coerceAtLeast(4f)
                        drawRoundRect(
                            color = if (quizResult.isCorrect) CorrectGreen else WrongRed,
                            topLeft = Offset(tlX, tlY),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(7.dp.toPx())
                        )
                        drawText(measured, topLeft = Offset(tlX + padX, tlY + padY))
                    }
                } else if (crosshairActive) {
                    // Fixed Center Teardrop Pin + Dotted Tolerance Radius Circle (moves smoothly over map!)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val tolRadiusPx = (viewport.imgW * (hintRadiusPercent / 100f)) * scale
                    val liftPx = if (isDraggingMap) 6.dp.toPx() else 0f

                    // Soft tinted fill + crisp dotted circle showing exact hit-tolerance area
                    drawCircle(
                        color = OceanBlue.copy(alpha = 0.11f),
                        radius = tolRadiusPx.coerceAtLeast(10.dp.toPx()),
                        center = center
                    )
                    drawCircle(
                        color = OceanBlue.copy(alpha = 0.85f),
                        radius = tolRadiusPx.coerceAtLeast(10.dp.toPx()),
                        center = center,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )
                    // Exact pinpoint target crosshair dot sitting directly under the teardrop tip
                    drawCircle(
                        color = Color.White,
                        radius = 4.2.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = AtlasNavy,
                        radius = 2.6.dp.toPx(),
                        center = center
                    )
                    // Slight ground shadow while pin is lifted during drag
                    if (isDraggingMap) {
                        drawOval(
                            color = Color.Black.copy(alpha = 0.22f),
                            topLeft = Offset(center.x - 6.dp.toPx(), center.y - 1.5.dp.toPx()),
                            size = Size(12.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    // Classic teardrop location pin anchored cleanly at exact center
                    drawLocationPin(
                        tip = Offset(center.x, center.y - liftPx),
                        pinHeight = 38.dp.toPx(),
                        fillColor = WrongRed,
                        isSelected = true
                    )
                } else if (isQuizMode && interactionMode == InteractionMode.PIN_DROP && quizResult != null) {
                    val correctPos = viewport.normToScreen(quizResult.point.x, quizResult.point.y, scale, pan)
                    val userPos = viewport.normToScreen(quizResult.userX, quizResult.userY, scale, pan)
                    val hitRadiusPx = (viewport.imgW * (hintRadiusPercent / 100f)) * scale

                    drawCircle(
                        color = CorrectGreen.copy(alpha = 0.14f),
                        radius = hitRadiusPx.coerceAtLeast(14.dp.toPx()),
                        center = correctPos
                    )
                    drawCircle(
                        color = CorrectGreen.copy(alpha = 0.45f),
                        radius = hitRadiusPx.coerceAtLeast(14.dp.toPx()),
                        center = correctPos,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    )

                    if (!quizResult.isCorrect) {
                        drawLine(
                            color = WrongRed.copy(alpha = 0.85f),
                            start = userPos,
                            end = correctPos,
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                        )
                        drawLocationPin(
                            tip = userPos,
                            pinHeight = 28.dp.toPx(),
                            fillColor = WrongRed,
                            isSelected = false
                        )
                    }

                    drawCircle(
                        color = CorrectGreen.copy(alpha = pulseAlpha),
                        radius = 18.dp.toPx() * pulseRadiusFactor,
                        center = correctPos
                    )
                    drawLocationPin(
                        tip = correctPos,
                        pinHeight = 34.dp.toPx(),
                        fillColor = CorrectGreen,
                        isSelected = true
                    )

                    // Subtle small precision markers for correct answers: exact coordinate vs user's placed spot
                    if (quizResult.isCorrect) {
                        val gapPx = hypot(userPos.x - correctPos.x, userPos.y - correctPos.y)
                        if (gapPx > 3.dp.toPx()) {
                            drawLine(
                                color = AtlasNavy.copy(alpha = 0.50f),
                                start = userPos,
                                end = correctPos,
                                strokeWidth = 1.3.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                            )
                        }
                        // Tiny exact location dot
                        drawCircle(
                            color = SurfaceWhite,
                            radius = 3.8.dp.toPx(),
                            center = correctPos
                        )
                        drawCircle(
                            color = CorrectGreen,
                            radius = 2.2.dp.toPx(),
                            center = correctPos
                        )
                        // Tiny user-placed point marker
                        drawCircle(
                            color = SurfaceWhite,
                            radius = 4.4.dp.toPx(),
                            center = userPos
                        )
                        drawCircle(
                            color = OceanBlue,
                            radius = 2.7.dp.toPx(),
                            center = userPos
                        )
                        drawCircle(
                            color = AtlasNavy.copy(alpha = 0.75f),
                            radius = 4.4.dp.toPx(),
                            center = userPos,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // 7. Finger ring (secondary tactile cue alongside the top hold progress bar)
                val ringCenter = holdFingerPos
                if (ringCenter != null && holdProgress > 0f) {
                    val ringRadius = 38.dp.toPx()
                    drawCircle(
                        color = SurfaceWhite.copy(alpha = 0.86f),
                        radius = ringRadius + 4.dp.toPx(),
                        center = ringCenter
                    )
                    drawCircle(
                        color = OceanBlue.copy(alpha = 0.24f),
                        radius = ringRadius,
                        center = ringCenter,
                        style = Stroke(width = 5.dp.toPx())
                    )
                    drawArc(
                        color = AtlasNavy,
                        startAngle = -90f,
                        sweepAngle = 360f * holdProgress,
                        useCenter = false,
                        topLeft = Offset(ringCenter.x - ringRadius, ringCenter.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Reset Zoom Floating Button (48.dp touch target) — hidden while keyboard is open to keep map uncluttered
        if (showResetZoomButton) {
            SmallFloatingActionButton(
                onClick = {
                    SoundEffects.playTap()
                    scope.launch {
                        val startScale = scale
                        val startPan = pan
                        val anim = Animatable(0f)
                        anim.animateTo(1f, spring(stiffness = 380f, dampingRatio = 0.85f)) {
                            scale = startScale + (1f - startScale) * value
                            pan = Offset(
                                x = startPan.x + (0f - startPan.x) * value,
                                y = startPan.y + (0f - startPan.y) * value
                            )
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomOverlayPadding)
                    .size(48.dp)
                    .testTag("reset_zoom_button")
            ) {
                Icon(
                    imageVector = AppIcons.CenterFocusStrong,
                    contentDescription = stringResource(R.string.cd_reset_zoom),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Google Maps-style teardrop location pin whose pointed bottom tip sits exactly on [tip].
 */
private fun DrawScope.drawLocationPin(
    tip: Offset,
    pinHeight: Float,
    fillColor: Color,
    isSelected: Boolean
) {
    val bulbRadius = pinHeight * 0.34f
    val cx = tip.x
    val cy = tip.y - pinHeight + bulbRadius

    // Subtle ground contact shadow right under the tip
    drawOval(
        color = Color.Black.copy(alpha = if (isSelected) 0.28f else 0.20f),
        topLeft = Offset(cx - bulbRadius * 0.56f, tip.y - 1.6.dp.toPx()),
        size = Size(bulbRadius * 1.12f, 3.6.dp.toPx())
    )

    // Smooth teardrop silhouette anchored precisely at tip
    val sinA = 0.5736f // sin(35°)
    val cosA = 0.8192f // cos(35°)
    val dx = bulbRadius * cosA
    val dy = bulbRadius * sinA

    val pinPath = Path().apply {
        arcTo(
            rect = Rect(
                left = cx - bulbRadius,
                top = cy - bulbRadius,
                right = cx + bulbRadius,
                bottom = cy + bulbRadius
            ),
            startAngleDegrees = 145f,
            sweepAngleDegrees = 250f,
            forceMoveTo = true
        )
        cubicTo(
            x1 = cx + dx * 0.86f,
            y1 = cy + bulbRadius * 1.16f,
            x2 = tip.x + bulbRadius * 0.28f,
            y2 = tip.y - pinHeight * 0.14f,
            x3 = tip.x,
            y3 = tip.y
        )
        cubicTo(
            x1 = tip.x - bulbRadius * 0.28f,
            y1 = tip.y - pinHeight * 0.14f,
            x2 = cx - dx * 0.86f,
            y2 = cy + bulbRadius * 1.16f,
            x3 = cx - dx,
            y3 = cy + dy
        )
        close()
    }

    // Crisp outer dark halo for selected pin, then fill & clean white border
    if (isSelected) {
        drawPath(
            path = pinPath,
            color = AtlasNavy.copy(alpha = 0.45f),
            style = Stroke(width = 3.8.dp.toPx(), join = StrokeJoin.Round)
        )
    }
    drawPath(path = pinPath, color = fillColor)
    drawPath(
        path = pinPath,
        color = Color.White,
        style = Stroke(
            width = if (isSelected) 1.9.dp.toPx() else 1.4.dp.toPx(),
            join = StrokeJoin.Round
        )
    )

    // Classic Google Maps white center dot
    drawCircle(
        color = Color.White,
        radius = bulbRadius * 0.40f,
        center = Offset(cx, cy)
    )
}

