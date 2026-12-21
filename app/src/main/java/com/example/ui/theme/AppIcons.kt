package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight inline Material 24x24 vector icons used only by this app.
 * Replaces the 44 MB material-icons-extended artifact so the APK is ~4x smaller
 * and cold starts significantly faster with far lower memory usage.
 */
object AppIcons {
    private val ink = SolidColor(Color.Black)

    private fun icon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = autoMirror
    ).apply(block).build()

    private fun ImageVector.Builder.fillPath(d: String) =
        path(fill = ink) { parseSvgMini(d) }

    private fun ImageVector.Builder.strokePath(d: String, width: Float = 2f) =
        path(
            stroke = ink,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) { parseSvgMini(d) }

    private fun androidx.compose.ui.graphics.vector.PathBuilder.parseSvgMini(d: String) {
        var i = 0
        val n = d.length
        var cmd = ' '
        var lastX = 0f
        var lastY = 0f
        var startX = 0f
        var startY = 0f

        fun skipWs() {
            while (i < n && (d[i] == ' ' || d[i] == ',' || d[i] == '\n' || d[i] == '\t')) i++
        }

        fun readNum(): Float {
            skipWs()
            val s = i
            if (i < n && (d[i] == '-' || d[i] == '+')) i++
            while (i < n && (d[i].isDigit() || d[i] == '.')) i++
            if (i < n && (d[i] == 'e' || d[i] == 'E')) {
                i++
                if (i < n && (d[i] == '-' || d[i] == '+')) i++
                while (i < n && d[i].isDigit()) i++
            }
            return d.substring(s, i).toFloat()
        }

        fun hasNum(): Boolean {
            skipWs()
            return i < n && (d[i].isDigit() || d[i] == '-' || d[i] == '+' || d[i] == '.')
        }

        while (i < n) {
            skipWs()
            if (i >= n) break
            val ch = d[i]
            if (ch.isLetter()) {
                cmd = ch
                i++
            }
            when (cmd) {
                'M' -> {
                    val x = readNum(); val y = readNum()
                    moveTo(x, y); lastX = x; lastY = y; startX = x; startY = y
                    cmd = 'L'
                }
                'm' -> {
                    val x = lastX + readNum(); val y = lastY + readNum()
                    moveTo(x, y); lastX = x; lastY = y; startX = x; startY = y
                    cmd = 'l'
                }
                'L' -> {
                    while (hasNum()) {
                        val x = readNum(); val y = readNum()
                        lineTo(x, y); lastX = x; lastY = y
                    }
                }
                'l' -> {
                    while (hasNum()) {
                        val x = lastX + readNum(); val y = lastY + readNum()
                        lineTo(x, y); lastX = x; lastY = y
                    }
                }
                'H' -> {
                    while (hasNum()) {
                        val x = readNum(); horizontalLineTo(x); lastX = x
                    }
                }
                'h' -> {
                    while (hasNum()) {
                        val x = lastX + readNum(); horizontalLineTo(x); lastX = x
                    }
                }
                'V' -> {
                    while (hasNum()) {
                        val y = readNum(); verticalLineTo(y); lastY = y
                    }
                }
                'v' -> {
                    while (hasNum()) {
                        val y = lastY + readNum(); verticalLineTo(y); lastY = y
                    }
                }
                'C' -> {
                    while (hasNum()) {
                        val x1 = readNum(); val y1 = readNum()
                        val x2 = readNum(); val y2 = readNum()
                        val x = readNum(); val y = readNum()
                        curveTo(x1, y1, x2, y2, x, y); lastX = x; lastY = y
                    }
                }
                'Q' -> {
                    while (hasNum()) {
                        val x1 = readNum(); val y1 = readNum()
                        val x = readNum(); val y = readNum()
                        quadTo(x1, y1, x, y); lastX = x; lastY = y
                    }
                }
                'Z', 'z' -> {
                    close(); lastX = startX; lastY = startY
                }
                else -> i++
            }
        }
    }

    // Navigation & UI Icons
    val Undo: ImageVector by lazy {
        icon("Undo", autoMirror = true) {
            strokePath("M9 14L4 9L9 4")
            strokePath("M4 9H15C18.3 9 21 11.7 21 15C21 18.3 18.3 21 15 21H11")
        }
    }
    val Map: ImageVector by lazy {
        icon("Map") {
            strokePath("M3 6L9 3L15 6L21 3V18L15 21L9 18L3 21V6Z", 1.9f)
            strokePath("M9 3V18M15 6V21", 1.8f)
        }
    }
    val MapOutlined: ImageVector by lazy {
        icon("MapOutlined") {
            strokePath("M3 6L9 3L15 6L21 3V18L15 21L9 18L3 21V6Z", 1.7f)
            strokePath("M9 3V18M15 6V21", 1.6f)
        }
    }
    val Quiz: ImageVector by lazy {
        icon("Quiz") {
            strokePath("M5 4H19C20.1 4 21 4.9 21 6V18C21 19.1 20.1 20 19 20H5C3.9 20 3 19.1 3 18V6C3 4.9 3.9 4 5 4Z", 2f)
            strokePath("M9.2 9.2C9.4 7.9 10.6 7 12 7C13.6 7 14.8 8 14.8 9.4C14.8 10.6 13.9 11.3 12.8 11.8C12.2 12.1 12 12.5 12 13.2", 1.9f)
            fillPath("M12 16.5C12.6 16.5 13 16.1 13 15.5C13 14.9 12.6 14.5 12 14.5C11.4 14.5 11 14.9 11 15.5C11 16.1 11.4 16.5 12 16.5Z")
        }
    }
    val QuizOutlined: ImageVector by lazy {
        icon("QuizOutlined") {
            strokePath("M5 4H19C20.1 4 21 4.9 21 6V18C21 19.1 20.1 20 19 20H5C3.9 20 3 19.1 3 18V6C3 4.9 3.9 4 5 4Z", 1.7f)
            strokePath("M9.2 9.2C9.4 7.9 10.6 7 12 7C13.6 7 14.8 8 14.8 9.4C14.8 10.6 13.9 11.3 12.8 11.8C12.2 12.1 12 12.5 12 13.2", 1.7f)
            fillPath("M12 16.5C12.5 16.5 12.9 16.1 12.9 15.6C12.9 15.1 12.5 14.7 12 14.7C11.5 14.7 11.1 15.1 11.1 15.6C11.1 16.1 11.5 16.5 12 16.5Z")
        }
    }
    val BookmarkRemove: ImageVector by lazy {
        icon("BookmarkRemove") {
            fillPath("M17 11V19L12 16.8L7 19V5C7 3.9 7.9 3 9 3H14V5H9V16L12 14.7L15 16V11H17Z")
            strokePath("M15.5 6H21", 2.1f)
        }
    }
    val BookmarkRemoveOutlined: ImageVector by lazy {
        icon("BookmarkRemoveOutlined") {
            strokePath("M7 4H13M17 11V19L12 16L7 19V4", 1.7f)
            strokePath("M15.5 6H21", 1.9f)
        }
    }
    val Bookmark: ImageVector by lazy {
        icon("Bookmark") {
            fillPath("M17 3H7C5.9 3 5 3.9 5 5V21L12 18L19 21V5C19 3.9 18.1 3 17 3Z")
        }
    }
    val CollectionsBookmark: ImageVector by lazy {
        icon("CollectionsBookmark") {
            strokePath("M4 6V18C4 19.1 4.9 20 6 20H16", 1.9f)
            strokePath("M8 4H18C19.1 4 20 4.9 20 6V14C20 15.1 19.1 16 18 16H8C6.9 16 6 15.1 6 14V6C6 4.9 6.9 4 8 4Z", 1.9f)
            fillPath("M13 4H17V10L15 8.8L13 10V4Z")
        }
    }
    val MenuBook: ImageVector by lazy {
        icon("MenuBook") {
            strokePath("M2 6C4.5 5 8 5 12 7C16 5 19.5 5 22 6V19C19.5 18 16 18 12 20C8 18 4.5 18 2 19V6Z", 1.9f)
            strokePath("M12 7V20", 1.8f)
        }
    }
    val Description: ImageVector by lazy {
        icon("Description") {
            strokePath("M6 3H14L19 8V19C19 20.1 18.1 21 17 21H6C4.9 21 4 20.1 4 19V5C4 3.9 4.9 3 6 3Z", 1.9f)
            strokePath("M14 3V8H19M8 12H15M8 16H13", 1.8f)
        }
    }
    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", autoMirror = true) { strokePath("M15 6L9 12L15 18", 2.3f) }
    }
    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", autoMirror = true) { strokePath("M9 6L15 12L9 18", 2.3f) }
    }
    val ExpandMore: ImageVector by lazy {
        icon("ExpandMore") { strokePath("M6 9L12 15L18 9", 2.2f) }
    }
    val ExpandLess: ImageVector by lazy {
        icon("ExpandLess") { strokePath("M6 15L12 9L18 15", 2.2f) }
    }
    val Cancel: ImageVector by lazy {
        icon("Cancel") {
            fillPath("M12 2C6.5 2 2 6.5 2 12C2 17.5 6.5 22 12 22C17.5 22 22 17.5 22 12C22 6.5 17.5 2 12 2ZM16.3 14.9L14.9 16.3L12 13.4L9.1 16.3L7.7 14.9L10.6 12L7.7 9.1L9.1 7.7L12 10.6L14.9 7.7L16.3 9.1L13.4 12L16.3 14.9Z")
        }
    }
    val ErrorOutline: ImageVector by lazy {
        icon("ErrorOutline") {
            strokePath("M12 21C17 21 21 17 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21Z", 1.9f)
            strokePath("M12 7.5V12.5", 2f)
            fillPath("M12 16.5C12.6 16.5 13 16.1 13 15.5C13 14.9 12.6 14.5 12 14.5C11.4 14.5 11 14.9 11 15.5C11 16.1 11.4 16.5 12 16.5Z")
        }
    }
    val RadioButtonChecked: ImageVector by lazy {
        icon("RadioButtonChecked") {
            strokePath("M12 21C17 21 21 17 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21Z", 2f)
            fillPath("M12 17C14.8 17 17 14.8 17 12C17 9.2 14.8 7 12 7C9.2 7 7 9.2 7 12C7 14.8 9.2 17 12 17Z")
        }
    }
    val RadioButtonUnchecked: ImageVector by lazy {
        icon("RadioButtonUnchecked") {
            strokePath("M12 21C17 21 21 17 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21Z", 2f)
        }
    }
    val DeleteOutline: ImageVector by lazy {
        icon("DeleteOutline") {
            strokePath("M5 7H19M9 7V5H15V7M7 7L8 19C8 20.1 8.9 21 10 21H14C15.1 21 16 20.1 16 19L17 7", 1.9f)
        }
    }
    val DeleteSweep: ImageVector by lazy {
        icon("DeleteSweep") {
            strokePath("M3 7H14M6 7V5H11V7M5 7L6 18H12L13 7M15 11H21M15 15H19", 1.9f)
        }
    }
    val CenterFocusStrong: ImageVector by lazy {
        icon("CenterFocusStrong") {
            strokePath("M4 8V5C4 4.4 4.4 4 5 4H8M16 4H19C19.6 4 20 4.4 20 5V8M20 16V19C20 19.6 19.6 20 19 20H16M8 20H5C4.4 20 4 19.6 4 19V16", 2f)
            fillPath("M12 15C13.7 15 15 13.7 15 12C15 10.3 13.7 9 12 9C10.3 9 9 10.3 9 12C9 13.7 10.3 15 12 15Z")
        }
    }
    val MyLocation: ImageVector by lazy {
        icon("MyLocation") {
            strokePath("M12 18C15.3 18 18 15.3 18 12C18 8.7 15.3 6 12 6C8.7 6 6 8.7 6 12C6 15.3 8.7 18 12 18Z", 1.9f)
            strokePath("M12 2V5M12 19V22M2 12H5M19 12H22", 1.9f)
            fillPath("M12 14.5C13.4 14.5 14.5 13.4 14.5 12C14.5 10.6 13.4 9.5 12 9.5C10.6 9.5 9.5 10.6 9.5 12C9.5 13.4 10.6 14.5 12 14.5Z")
        }
    }
    val TouchApp: ImageVector by lazy {
        icon("TouchApp") {
            strokePath("M9 11V5.5C9 4.1 10.1 3 11.5 3C12.9 3 14 4.1 14 5.5V11L18.2 12.2C19.3 12.5 20 13.5 19.8 14.6L19 19.3C18.8 20.3 18 21 17 21H10.5C9.5 21 8.5 20.4 8 19.5L5.2 14.7C4.8 14 5.1 13 5.8 12.6C6.5 12.2 7.4 12.4 7.9 13L9 14.2V11Z", 1.8f)
        }
    }
    val Brush: ImageVector by lazy {
        icon("Brush") {
            strokePath("M19.3 4.7C20.1 5.5 20.1 6.7 19.3 7.5L11 15.8L8.2 13L16.5 4.7C17.3 3.9 18.5 3.9 19.3 4.7Z", 1.9f)
            fillPath("M8 14C6.3 14 5 15.3 5 17C5 18.3 3.8 19 3 19C4 20.2 5.7 21 7.5 21C9.4 21 11 19.4 11 17.5C11 15.6 9.7 14 8 14Z")
        }
    }
    val PanTool: ImageVector by lazy {
        icon("PanTool") {
            strokePath("M8 12V6C8 5.2 8.7 4.5 9.5 4.5C10.3 4.5 11 5.2 11 6V11M11 6V4.5C11 3.7 11.7 3 12.5 3C13.3 3 14 3.7 14 4.5V11M14 5.5C14 4.7 14.7 4 15.5 4C16.3 4 17 4.7 17 5.5V13M17 9C17 8.2 17.7 7.5 18.5 7.5C19.3 7.5 20 8.2 20 9V14C20 17.9 16.9 21 13 21H11.5C9.6 21 7.8 20.1 6.7 18.6L4.2 15.2C3.7 14.5 3.9 13.5 4.6 13C5.3 12.5 6.3 12.7 6.8 13.4L8 15V12Z", 1.7f)
        }
    }
    val Lightbulb: ImageVector by lazy {
        icon("Lightbulb") {
            strokePath("M9 18H15M10 21H14M12 3C8.7 3 6 5.7 6 9C6 11.4 7.4 13.5 9.4 14.4L9.5 16H14.5L14.6 14.4C16.6 13.5 18 11.4 18 9C18 5.7 15.3 3 12 3Z", 1.9f)
        }
    }
    val SkipNext: ImageVector by lazy {
        icon("SkipNext") {
            fillPath("M6 18L14.5 12L6 6V18ZM16 6V18H18V6H16Z")
        }
    }
    val LocalFireDepartment: ImageVector by lazy {
        icon("LocalFireDepartment") {
            fillPath("M12 2C12 2 16 6.2 16 10.2C16 11.2 15.7 12.2 15.2 13C16.4 12.4 17.3 11.2 17.6 9.8C19 11.3 19.5 13.2 19.2 15.2C18.6 19.1 15.4 22 11.6 22C7.6 22 4.5 18.9 4.5 14.9C4.5 11.3 6.8 8.3 9.2 6.2C9 7.8 9.6 9.2 10.7 10.1C10.5 7.4 11.3 4.4 12 2Z")
        }
    }
    val Label: ImageVector by lazy {
        icon("Label") {
            fillPath("M17.6 5.8C17.3 5.3 16.7 5 16 5H5C3.9 5 3 5.9 3 7V17C3 18.1 3.9 19 5 19H16C16.7 19 17.3 18.7 17.6 18.2L22 12L17.6 5.8Z")
        }
    }
    val LabelOff: ImageVector by lazy {
        icon("LabelOff") {
            strokePath("M3 3L21 21M9 5H16C16.7 5 17.3 5.3 17.6 5.8L22 12L19.5 15.5M5 5.2C3.9 5.5 3 6.4 3 7.5V17C3 18.1 3.9 19 5 19H16C16.5 19 17 18.8 17.4 18.5", 1.9f)
        }
    }
    val Layers: ImageVector by lazy {
        icon("Layers") {
            strokePath("M12 3L3 8L12 13L21 8L12 3Z", 1.9f)
            strokePath("M3 13L12 18L21 13", 1.9f)
            strokePath("M3 17.5L12 22L21 17.5", 1.7f)
        }
    }
    val LightMode: ImageVector by lazy {
        icon("LightMode") {
            fillPath("M12 16C14.2 16 16 14.2 16 12C16 9.8 14.2 8 12 8C9.8 8 8 9.8 8 12C8 14.2 9.8 16 12 16Z")
            strokePath("M12 2V4.5M12 19.5V22M2 12H4.5M19.5 12H22M4.9 4.9L6.7 6.7M17.3 17.3L19.1 19.1M19.1 4.9L17.3 6.7M6.7 17.3L4.9 19.1", 2f)
        }
    }
    val DarkMode: ImageVector by lazy {
        icon("DarkMode") {
            fillPath("M20.4 14.6C19.3 15.1 18 15.3 16.7 15.2C12.7 14.9 9.5 11.7 9.2 7.7C9.1 6.4 9.3 5.1 9.8 4C6.4 5 4 8.2 4 12C4 16.6 7.8 20.4 12.4 20.4C16.2 20.4 19.4 18 20.4 14.6Z")
        }
    }
    val SettingsBrightness: ImageVector by lazy {
        icon("SettingsBrightness") {
            strokePath("M12 3L14.6 5.6H18.4V9.4L21 12L18.4 14.6V18.4H14.6L12 21L9.4 18.4H5.6V14.6L3 12L5.6 9.4V5.6H9.4L12 3Z", 1.8f)
            fillPath("M12 8C14.2 8 16 9.8 16 12C16 14.2 14.2 16 12 16V8Z")
        }
    }
    val Fullscreen: ImageVector by lazy {
        icon("Fullscreen") {
            strokePath("M4 9V4H9M15 4H20V9M20 15V20H15M9 20H4V15", 2.1f)
        }
    }
    val Timer: ImageVector by lazy {
        icon("Timer") {
            strokePath("M9 3H15M12 13L15.5 9.5M12 21C16.4 21 20 17.4 20 13C20 8.6 16.4 5 12 5C7.6 5 4 8.6 4 13C4 17.4 7.6 21 12 21Z", 1.9f)
        }
    }
    val BugReport: ImageVector by lazy {
        icon("BugReport") {
            strokePath("M9 8C9 6.3 10.3 5 12 5C13.7 5 15 6.3 15 8M7 10H17V14C17 16.8 14.8 19 12 19C9.2 19 7 16.8 7 14V10ZM4 12H7M17 12H20M5 7L7.5 9M19 7L16.5 9M5 18L7.5 16M19 18L16.5 16", 1.8f)
        }
    }
    val Shield: ImageVector by lazy {
        icon("Shield") {
            strokePath("M12 3L4 6.5V12C4 16.8 7.4 20.5 12 22C16.6 20.5 20 16.8 20 12V6.5L12 3Z", 1.9f)
        }
    }
    val RestartAlt: ImageVector by lazy {
        icon("RestartAlt") {
            strokePath("M12 5C15.9 5 19 8.1 19 12C19 15.9 15.9 19 12 19C8.1 19 5 15.9 5 12C5 10.1 5.7 8.4 7 7.1", 2f)
            strokePath("M7 3V7.5H11.5", 2f)
        }
    }
    val Shuffle: ImageVector by lazy {
        icon("Shuffle") {
            strokePath("M3 7H7L16 17H21M3 17H7L10 13.7M14 10.3L16 7H21M18.5 4.5L21 7L18.5 9.5M18.5 14.5L21 17L18.5 19.5", 1.9f)
        }
    }
    val EmojiEvents: ImageVector by lazy {
        icon("EmojiEvents") {
            strokePath("M7 4H17V10C17 12.8 14.8 15 12 15C9.2 15 7 12.8 7 10V4ZM7 6H4V8C4 9.7 5.3 11 7 11M17 6H20V8C20 9.7 18.7 11 17 11M12 15V19M8 20H16", 1.9f)
        }
    }
    val Explore: ImageVector by lazy {
        icon("Explore") {
            strokePath("M12 21C17 21 21 17 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21Z", 1.9f)
            fillPath("M15.5 8.5L13.5 13.5L8.5 15.5L10.5 10.5L15.5 8.5Z")
        }
    }

    // Subject & Sub-group Icons
    val HistoryEdu: ImageVector by lazy {
        icon("HistoryEdu") {
            strokePath("M5 4H17L19 6V20H7L5 18V4ZM5 18H19M9 8H15M9 12H14", 1.8f)
        }
    }
    val Public: ImageVector by lazy {
        icon("Public") {
            strokePath("M12 21C17 21 21 17 21 12C21 7 17 3 12 3C7 3 3 7 3 12C3 17 7 21 12 21Z", 1.9f)
            strokePath("M3.5 12H20.5M12 3C14.5 5.5 15.8 8.7 15.8 12C15.8 15.3 14.5 18.5 12 21C9.5 18.5 8.2 15.3 8.2 12C8.2 8.7 9.5 5.5 12 3Z", 1.6f)
        }
    }
    val AccountBalance: ImageVector by lazy {
        icon("AccountBalance") {
            strokePath("M3 9L12 3L21 9H3ZM5 19H19M6 9V16M10 9V16M14 9V16M18 9V16", 1.9f)
        }
    }
    val Campaign: ImageVector by lazy {
        icon("Campaign") {
            strokePath("M4 11V14C4 14.6 4.4 15 5 15H8L16 19V5L8 9H5C4.4 9 4 9.4 4 10V11ZM19 9.5C20 10.3 20 13.7 19 14.5", 1.9f)
        }
    }
    val DirectionsWalk: ImageVector by lazy {
        icon("DirectionsWalk") {
            fillPath("M13.5 5.5C14.6 5.5 15.5 4.6 15.5 3.5C15.5 2.4 14.6 1.5 13.5 1.5C12.4 1.5 11.5 2.4 11.5 3.5C11.5 4.6 12.4 5.5 13.5 5.5Z")
            strokePath("M12.5 8L10 21M12.5 8L15.5 13L18 14M12.5 8L9 11L7 15M13 13L15.5 21", 2f)
        }
    }
    val Water: ImageVector by lazy {
        icon("Water") {
            strokePath("M3 10C5 8 7 8 9 10C11 12 13 12 15 10C17 8 19 8 21 10M3 15C5 13 7 13 9 15C11 17 13 17 15 15C17 13 19 13 21 15", 2f)
        }
    }
    val Grass: ImageVector by lazy {
        icon("Grass") {
            strokePath("M12 20V7M12 13C12 9 9 6 5 6C5 10 8 13 12 13ZM12 11C12 7 15 4 19 4C19 8 16 11 12 11ZM4 20H20", 1.9f)
        }
    }
    val Agriculture: ImageVector by lazy {
        icon("Agriculture") {
            strokePath("M4 17C4 18.7 5.3 20 7 20C8.7 20 10 18.7 10 17C10 15.3 8.7 14 7 14C5.3 14 4 15.3 4 17ZM16 18C16 19.1 16.9 20 18 20C19.1 20 20 19.1 20 18C20 16.9 19.1 16 18 16C16.9 16 16 16.9 16 18ZM10 17H16M6 14V7H12L15 11H19V16", 1.8f)
        }
    }
    val Landscape: ImageVector by lazy {
        icon("Landscape") {
            strokePath("M3 18L9.5 7L14 14L16.5 10L21 18H3Z", 1.9f)
        }
    }
    val OilBarrel: ImageVector by lazy {
        icon("OilBarrel") {
            strokePath("M6 4H18M6 20H18M7 4V20M17 4V20M6 9H18M6 15H18", 1.9f)
        }
    }
    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            fillPath("M13 2L4 14H11L10 22L20 10H13L13 2Z")
        }
    }
    val Science: ImageVector by lazy {
        icon("Science") {
            strokePath("M9 3H15M10 3V9L5 18C4.4 19 5.1 20.5 6.4 20.5H17.6C18.9 20.5 19.6 19 19 18L14 9V3M7.5 15H16.5", 1.85f)
        }
    }
    val Checkroom: ImageVector by lazy {
        icon("Checkroom") {
            strokePath("M12 7C12 5.9 12.9 5 14 5C15.1 5 16 5.9 16 7C16 8 15.2 8.8 14.2 8.9L12 10L4 16C3.3 16.5 3.7 17.5 4.5 17.5H19.5C20.3 17.5 20.7 16.5 20 16L12 10", 1.9f)
        }
    }
    val Factory: ImageVector by lazy {
        icon("Factory") {
            strokePath("M3 20V10L9 13V10L15 13V4H20V20H3ZM7 17H9M12 17H14M16 17H18", 1.9f)
        }
    }
    val Computer: ImageVector by lazy {
        icon("Computer") {
            strokePath("M4 5H20V15H4V5ZM2 18H22M9 15V18M15 15V18", 1.9f)
        }
    }
    val Anchor: ImageVector by lazy {
        icon("Anchor") {
            strokePath("M12 8C13.1 8 14 7.1 14 6C14 4.9 13.1 4 12 4C10.9 4 10 4.9 10 6C10 7.1 10.9 8 12 8ZM12 8V20M5 13C5 16.9 8.1 20 12 20C15.9 20 19 16.9 19 13M3 13H6M18 13H21", 1.9f)
        }
    }
    val FlightTakeoff: ImageVector by lazy {
        icon("FlightTakeoff") {
            strokePath("M3 19H21M3 14L6 15L20 11C21 10.7 21.3 9.4 20.5 8.8C20 8.4 19.3 8.3 18.7 8.5L14 10L8 5L6.2 5.6L9.5 11.4L5.5 12.6L3.6 11L2.2 11.5L3 14Z", 1.75f)
        }
    }
}
