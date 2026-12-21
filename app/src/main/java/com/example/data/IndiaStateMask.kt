package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.hypot

/**
 * High-definition pixel-accurate 33-region border mask backed by
 * assets/india_state_mask.png (800x943, RGBA lossless R=stateId, A=255).
 *
 * Includes all 28 states + Ladakh (1), Jammu & Kashmir (2), Delhi (7),
 * Andaman & Nicobar Islands (32), and Lakshadweep Islands (33).
 *
 * - For MAJOR PRODUCER STATES:
 *   Sugarcane (Uttar Pradesh), Tea (Assam), Coffee (Karnataka),
 *   Rubber (Kerala), Cotton (Gujarat & Maharashtra), Jute (West Bengal).
 * - For AREA MAP POINTING (Major Soil Types, Major Rice & Wheat Areas):
 *   renders smooth HD organic BRUSH-STYLE belts clipped inside India's landmass.
 */
object IndiaStateMask {
    const val MASK_W = 800
    const val MASK_H = 943

    const val ID_DELHI = 7
    const val ID_ANDAMAN_NICOBAR = 32
    const val ID_LAKSHADWEEP = 33

    val STATE_NAMES: Map<Int, String> = mapOf(
        1 to "Ladakh",
        2 to "Jammu & Kashmir",
        3 to "Himachal Pradesh",
        4 to "Punjab",
        5 to "Uttarakhand",
        6 to "Haryana",
        7 to "Delhi",
        8 to "Rajasthan",
        9 to "Uttar Pradesh",
        10 to "Bihar",
        11 to "Sikkim",
        12 to "Assam",
        13 to "Arunachal Pradesh",
        14 to "Nagaland",
        15 to "Manipur",
        16 to "Mizoram",
        17 to "Tripura",
        18 to "Meghalaya",
        19 to "West Bengal",
        20 to "Jharkhand",
        21 to "Odisha",
        22 to "Chhattisgarh",
        23 to "Madhya Pradesh",
        24 to "Gujarat",
        25 to "Maharashtra",
        26 to "Telangana",
        27 to "Andhra Pradesh",
        28 to "Goa",
        29 to "Karnataka",
        30 to "Kerala",
        31 to "Tamil Nadu",
        32 to "Andaman & Nicobar",
        33 to "Lakshadweep"
    )

    val STATE_SHORT_NAMES: Map<Int, String> = mapOf(
        1 to "Ladakh",
        2 to "J&K",
        3 to "HP",
        4 to "Punjab",
        5 to "UK",
        6 to "Haryana",
        7 to "Delhi",
        8 to "Rajasthan",
        9 to "UP",
        10 to "Bihar",
        11 to "Sikkim",
        12 to "Assam",
        13 to "Arunachal",
        14 to "Nagaland",
        15 to "Manipur",
        16 to "Mizoram",
        17 to "Tripura",
        18 to "Meghalaya",
        19 to "West Bengal",
        20 to "Jharkhand",
        21 to "Odisha",
        22 to "Chhattisgarh",
        23 to "MP",
        24 to "Gujarat",
        25 to "Maharashtra",
        26 to "Telangana",
        27 to "AP",
        28 to "Goa",
        29 to "Karnataka",
        30 to "Kerala",
        31 to "Tamil Nadu",
        32 to "A&N Islands",
        33 to "Lakshadweep"
    )

    // Verified normalized center coordinates (%) for crisp on-map labels
    val STATE_CENTER_COORDS: Map<Int, Pair<Float, Float>> = mapOf(
        1 to (31.2f to 8.1f),
        2 to (24.8f to 12.2f),
        3 to (32.4f to 17.9f),
        4 to (26.4f to 21.3f),
        5 to (38.9f to 23.5f),
        6 to (29.3f to 26.4f),
        7 to (32.1f to 28.4f),
        8 to (20.9f to 34.7f),
        9 to (43.7f to 33.5f),
        10 to (60.4f to 37.2f),
        11 to (69.6f to 30.9f),
        12 to (84.3f to 33.8f),
        13 to (89.9f to 28.1f),
        14 to (89.9f to 34.5f),
        15 to (88.4f to 38.8f),
        16 to (85.3f to 43.4f),
        17 to (81.5f to 42.2f),
        18 to (79.5f to 36.8f),
        19 to (67.8f to 44.5f),
        20 to (60.5f to 43.6f),
        21 to (57.0f to 53.5f),
        22 to (48.7f to 51.4f),
        23 to (35.8f to 44.4f),
        24 to (13.0f to 46.6f),
        25 to (28.2f to 57.1f),
        26 to (38.4f to 62.4f),
        27 to (41.7f to 68.6f),
        28 to (20.9f to 69.8f),
        29 to (28.3f to 71.9f),
        30 to (28.8f to 85.2f),
        31 to (36.3f to 83.5f),
        32 to (89.9f to 84.7f),
        33 to (16.2f to 86.5f)
    )

    // Latest CBSE Class 10 official producer states:
    // Single largest producer state for Sugarcane, Tea, Coffee, Rubber, Jute;
    // Two major states for Cotton (Gujarat & Maharashtra).
    val PRODUCER_STATES_BY_POINT_ID: Map<String, Set<Int>> = mapOf(
        "geo_agri_sugarcane" to setOf(9),      // Uttar Pradesh
        "geo_agri_tea" to setOf(12),           // Assam
        "geo_agri_coffee" to setOf(29),        // Karnataka
        "geo_agri_rubber" to setOf(30),        // Kerala
        "geo_agri_cotton" to setOf(24, 25),    // Gujarat & Maharashtra
        "geo_agri_jute" to setOf(19)           // West Bengal
    )

    fun requiredStateCount(pointId: String): Int =
        PRODUCER_STATES_BY_POINT_ID[pointId]?.size ?: 1

    // Covered states shown strictly on ExploreMapScreen when viewing collective area belts with labels ON
    // (Never shown before answering in Quiz Mode!)
    val COVERED_STATES_BY_BRUSH_ID: Map<String, List<Int>> = mapOf(
        "geo_soil_forest" to listOf(1, 2, 3, 5, 11, 13),
        "geo_soil_alluvial" to listOf(4, 9, 10, 19, 12, 24),
        "geo_soil_red_yellow" to listOf(20, 21, 22, 27, 31),
        "geo_soil_black" to listOf(25, 23, 24),
        "geo_soil_laterite" to listOf(28, 29, 30, 18),
        "geo_soil_arid" to listOf(8),
        "geo_agri_rice" to listOf(19, 10, 21, 22, 12, 27, 31),
        "geo_agri_wheat" to listOf(4, 6, 9, 23)
    )

    data class BrushBeltStroke(
        val widthPct: Float,
        val points: List<Pair<Float, Float>>
    )

    // Soft organic brush belts clipped to India's landmass (calibrated to verified WGS84 projection & CBSE PDF pp. 6, 8, 9)
    val AREA_BRUSH_BELTS_BY_POINT_ID: Map<String, List<BrushBeltStroke>> = mapOf(
        "geo_soil_forest" to listOf(
            BrushBeltStroke(9.5f, listOf(22.5f to 8.5f, 30.0f to 10.5f, 34.5f to 17.5f, 38.8f to 23.2f)),
            BrushBeltStroke(7.5f, listOf(25.2f to 12.8f, 32.0f to 18.0f)),
            BrushBeltStroke(4.2f, listOf(69.5f to 30.5f, 69.8f to 32.0f)),
            BrushBeltStroke(5.8f, listOf(81.5f to 29.8f, 88.5f to 27.2f, 94.8f to 26.5f))
        ),
        "geo_soil_alluvial" to listOf(
            BrushBeltStroke(9.0f, listOf(24.0f to 21.0f, 32.0f to 27.8f, 43.0f to 33.5f, 58.0f to 36.8f, 68.0f to 40.5f, 69.5f to 47.0f)),
            BrushBeltStroke(5.0f, listOf(75.5f to 34.2f, 84.0f to 33.2f, 92.2f to 30.5f)),
            BrushBeltStroke(5.2f, listOf(16.8f to 44.8f, 17.5f to 51.2f)),
            BrushBeltStroke(4.2f, listOf(63.5f to 54.0f, 51.5f to 63.0f, 43.0f to 76.0f, 40.0f to 85.0f))
        ),
        "geo_soil_red_yellow" to listOf(
            BrushBeltStroke(9.5f, listOf(58.0f to 46.5f, 53.0f to 52.5f, 48.0f to 57.5f)),
            BrushBeltStroke(8.0f, listOf(42.0f to 68.0f, 37.0f to 78.0f, 34.5f to 86.0f)),
            BrushBeltStroke(6.5f, listOf(79.0f to 37.5f, 86.5f to 39.5f, 86.0f to 45.5f))
        ),
        "geo_soil_black" to listOf(
            BrushBeltStroke(11.0f, listOf(21.5f to 56.5f, 29.5f to 56.5f, 36.0f to 55.2f)),
            BrushBeltStroke(8.5f, listOf(24.5f to 62.5f, 31.0f to 63.0f)),
            BrushBeltStroke(7.5f, listOf(26.5f to 46.0f, 34.5f to 46.5f)),
            BrushBeltStroke(6.0f, listOf(9.8f to 48.5f, 14.5f to 49.0f))
        ),
        "geo_soil_laterite" to listOf(
            BrushBeltStroke(4.6f, listOf(19.5f to 65.0f, 22.0f to 71.5f, 25.6f to 78.0f, 29.5f to 86.0f)),
            BrushBeltStroke(4.2f, listOf(76.2f to 36.8f, 81.5f to 36.8f)),
            BrushBeltStroke(4.5f, listOf(60.5f to 51.5f, 56.5f to 55.5f))
        ),
        "geo_soil_arid" to listOf(
            BrushBeltStroke(9.2f, listOf(9.5f to 32.0f, 15.2f to 32.0f, 15.0f to 37.8f, 10.5f to 37.5f))
        ),
        "geo_agri_rice" to listOf(
            BrushBeltStroke(9.5f, listOf(51.5f to 35.5f, 60.0f to 37.5f, 67.5f to 42.0f, 68.5f to 47.5f)),
            BrushBeltStroke(10.0f, listOf(59.5f to 49.0f, 53.0f to 52.5f, 47.5f to 56.5f)),
            BrushBeltStroke(5.8f, listOf(53.0f to 61.5f, 45.0f to 67.5f, 42.0f to 79.0f, 39.0f to 86.0f)),
            BrushBeltStroke(5.2f, listOf(75.5f to 34.2f, 84.0f to 33.2f, 92.2f to 30.5f))
        ),
        "geo_agri_wheat" to listOf(
            BrushBeltStroke(8.5f, listOf(24.8f to 20.5f, 29.0f to 25.5f, 34.5f to 29.8f, 40.5f to 34.2f)),
            BrushBeltStroke(9.0f, listOf(32.5f to 37.0f, 38.5f to 38.5f, 36.0f to 43.0f))
        )
    )

    // Display color (ARGB) for Soil / Crop / Producer overlays
    val AREA_COLOR_BY_POINT_ID: Map<String, Int> = mapOf(
        "geo_soil_forest" to 0xA82E7D32.toInt(),
        "geo_soil_alluvial" to 0xA80D9488.toInt(),
        "geo_soil_red_yellow" to 0xA8EA580C.toInt(),
        "geo_soil_black" to 0xA8334155.toInt(),
        "geo_soil_laterite" to 0xA8DB2777.toInt(),
        "geo_soil_arid" to 0xB8EAB308.toInt(),
        "geo_agri_rice" to 0xA8F97316.toInt(),
        "geo_agri_wheat" to 0xA816A34A.toInt(),
        "geo_agri_sugarcane" to 0x997C3AED.toInt(),
        "geo_agri_tea" to 0x999F1239.toInt(),
        "geo_agri_coffee" to 0x99D97706.toInt(),
        "geo_agri_rubber" to 0x9916A34A.toInt(),
        "geo_agri_cotton" to 0x99CA8A04.toInt(),
        "geo_agri_jute" to 0x990F766E.toInt()
    )

    @Volatile
    private var stateIdGrid: ByteArray? = null

    private val overlayCache = object : LinkedHashMap<String, ImageBitmap>(6, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 4
    }
    private val brushBeltCache = object : LinkedHashMap<String, ImageBitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 6
    }

    fun ensureLoaded(context: Context): ByteArray {
        stateIdGrid?.let { return it }
        return synchronized(this) {
            stateIdGrid?.let { return it }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inPremultiplied = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = context.assets.open("india_state_mask.png").use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            val grid = ByteArray(MASK_W * MASK_H)
            if (bmp != null) {
                val w = bmp.width.coerceAtMost(MASK_W)
                val h = bmp.height.coerceAtMost(MASK_H)
                val srcW = bmp.width
                val pixels = IntArray(srcW * bmp.height)
                bmp.getPixels(pixels, 0, srcW, 0, 0, srcW, bmp.height)
                bmp.recycle()
                for (y in 0 until h) {
                    val rowOff = y * srcW
                    val outOff = y * MASK_W
                    for (x in 0 until w) {
                        val c = pixels[rowOff + x]
                        if ((c ushr 24) > 128) {
                            val sid = (c ushr 16) and 0xFF
                            if (sid in 1..33) {
                                grid[outOff + x] = sid.toByte()
                            }
                        }
                    }
                }
            }
            stateIdGrid = grid
            grid
        }
    }

    /**
     * Exact pixel lookup with forgiving thumb-tap regions for tiny UTs & island groups
     * (Delhi, Andaman & Nicobar Islands, Lakshadweep Islands).
     */
    fun stateIdAt(normX: Float, normY: Float): Int {
        // Forgiving hit-zone for Lakshadweep inset box
        if (normX in 11.4f..21.2f && normY in 80.0f..93.2f) return ID_LAKSHADWEEP
        // Forgiving hit-zone for Andaman & Nicobar Islands chain
        if (normX in 85.8f..95.0f && normY in 76.2f..95.5f) return ID_ANDAMAN_NICOBAR
        // Forgiving hit-zone for tiny Delhi enclave (exact verified spot on india_political_map.png)
        if (hypot(normX - 32.1f, normY - 28.4f) <= 2.1f) return ID_DELHI

        val grid = stateIdGrid ?: return 0
        val x = ((normX / 100f) * MASK_W).toInt().coerceIn(0, MASK_W - 1)
        val y = ((normY / 100f) * MASK_H).toInt().coerceIn(0, MASK_H - 1)
        return grid[y * MASK_W + x].toInt() and 0xFF
    }

    /**
     * Renders crisp HD state shading (800x943) with darkened 2px borders around every shaded state
     * or island group so boundaries pop cleanly even at high zoom.
     */
    fun buildOverlayBitmap(stateColors: Map<Int, Int>): ImageBitmap? {
        val grid = stateIdGrid ?: return null
        if (stateColors.isEmpty()) return null
        val cacheKey = stateColors.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        synchronized(overlayCache) { overlayCache[cacheKey]?.let { return it } }
        val borderColors = stateColors.mapValues { (_, argb) ->
            val r = (Color.red(argb) * 0.52f).toInt().coerceIn(0, 255)
            val g = (Color.green(argb) * 0.52f).toInt().coerceIn(0, 255)
            val b = (Color.blue(argb) * 0.52f).toInt().coerceIn(0, 255)
            Color.argb(235, r, g, b)
        }
        val out = IntArray(MASK_W * MASK_H)
        for (y in 0 until MASK_H) {
            val rowOff = y * MASK_W
            for (x in 0 until MASK_W) {
                val sid = grid[rowOff + x].toInt() and 0xFF
                val fill = stateColors[sid] ?: continue
                var isEdge = false
                if (x <= 1 || x >= MASK_W - 2 || y <= 1 || y >= MASK_H - 2) {
                    isEdge = true
                } else {
                    if ((grid[rowOff + x - 1].toInt() and 0xFF) != sid ||
                        (grid[rowOff + x + 1].toInt() and 0xFF) != sid ||
                        (grid[rowOff - MASK_W + x].toInt() and 0xFF) != sid ||
                        (grid[rowOff + MASK_W + x].toInt() and 0xFF) != sid ||
                        (grid[rowOff + x - 2].toInt() and 0xFF) != sid ||
                        (grid[rowOff + x + 2].toInt() and 0xFF) != sid ||
                        (grid[rowOff - MASK_W * 2 + x].toInt() and 0xFF) != sid ||
                        (grid[rowOff + MASK_W * 2 + x].toInt() and 0xFF) != sid
                    ) {
                        isEdge = true
                    }
                }
                out[rowOff + x] = if (isEdge) borderColors.getValue(sid) else fill
            }
        }
        val bmp = Bitmap.createBitmap(out, MASK_W, MASK_H, Bitmap.Config.ARGB_8888).asImageBitmap()
        synchronized(overlayCache) { overlayCache[cacheKey] = bmp }
        return bmp
    }

    /**
     * Renders soft organic HD brush-stroke belt(s) (800x943) for Soil Types / Rice / Wheat,
     * clipped pixel-perfectly inside India's landmass so paint never leaks into the ocean!
     */
    fun buildClippedBrushBeltBitmap(pointId: String, overrideColorArgb: Int? = null): ImageBitmap? {
        val grid = stateIdGrid ?: return null
        val belts = AREA_BRUSH_BELTS_BY_POINT_ID[pointId] ?: return null
        val colorArgb = overrideColorArgb ?: AREA_COLOR_BY_POINT_ID[pointId] ?: return null
        val cacheKey = "$pointId:$colorArgb"
        synchronized(brushBeltCache) { brushBeltCache[cacheKey]?.let { return it } }

        val bmp = Bitmap.createBitmap(MASK_W, MASK_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = colorArgb
        }
        for (belt in belts) {
            if (belt.points.isEmpty()) continue
            paint.strokeWidth = (belt.widthPct / 100f) * MASK_W
            if (belt.points.size == 1) {
                val (nx, ny) = belt.points.first()
                canvas.drawPoint((nx / 100f) * MASK_W, (ny / 100f) * MASK_H, paint)
            } else {
                val path = Path()
                belt.points.forEachIndexed { idx, (nx, ny) ->
                    val px = (nx / 100f) * MASK_W
                    val py = (ny / 100f) * MASK_H
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, paint)
            }
        }

        // Clip strictly to mainland + island pixels (never leak into the ocean or neighboring countries!)
        val pixels = IntArray(MASK_W * MASK_H)
        bmp.getPixels(pixels, 0, MASK_W, 0, 0, MASK_W, MASK_H)
        for (i in pixels.indices) {
            val sid = grid[i].toInt() and 0xFF
            if (sid == 0 || sid == ID_LAKSHADWEEP) pixels[i] = 0
        }
        bmp.setPixels(pixels, 0, MASK_W, 0, 0, MASK_W, MASK_H)
        val result = bmp.asImageBitmap()
        synchronized(brushBeltCache) { brushBeltCache[cacheKey] = result }
        return result
    }

    /**
     * Evaluates user's hand-brushed strokes directly against the ORGANIC brush belt.
     */
    fun evaluateBrushPoints(
        paintedNormPoints: List<Pair<Float, Float>>,
        pointId: String
    ): Pair<Boolean, Int> {
        val belts = AREA_BRUSH_BELTS_BY_POINT_ID[pointId] ?: return false to 0
        if (paintedNormPoints.size < 4) return false to 0
        var insideCount = 0
        for ((px, py) in paintedNormPoints) {
            if (isPointNearAnyBelt(px, py, belts, forgivingMarginPct = 2.8f)) {
                insideCount++
            }
        }
        val insidePct = (insideCount * 100) / paintedNormPoints.size
        return (insidePct >= 52) to insidePct
    }

    private fun isPointNearAnyBelt(
        px: Float,
        py: Float,
        belts: List<BrushBeltStroke>,
        forgivingMarginPct: Float
    ): Boolean {
        for (belt in belts) {
            val maxDist = (belt.widthPct * 0.5f) + forgivingMarginPct
            val pts = belt.points
            if (pts.size == 1) {
                if (hypot(px - pts[0].first, py - pts[0].second) <= maxDist) return true
            } else {
                for (i in 0 until pts.lastIndex) {
                    val d = distToSegment(px, py, pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second)
                    if (d <= maxDist) return true
                }
            }
        }
        return false
    }

    private fun distToSegment(
        px: Float, py: Float,
        ax: Float, ay: Float,
        bx: Float, by: Float
    ): Float {
        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-5f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot(px - projX, py - projY)
    }

    /**
     * Exact CBSE match:
     * - Single-state crops (Sugarcane/UP, Tea/Assam, Coffee/Karnataka, Rubber/Kerala, Jute/WB):
     *   exact single state match.
     * - Cotton (Gujarat & Maharashtra): both states selected, no wrong states.
     */
    fun evaluateSelectedStates(selectedStateIds: Set<Int>, pointId: String): Boolean {
        val valid = PRODUCER_STATES_BY_POINT_ID[pointId] ?: return false
        return selectedStateIds == valid
    }
}
