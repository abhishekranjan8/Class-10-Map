package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AppIcons

enum class PinShape {
    CIRCLE,
    DIAMOND,
    SQUARE,
    TRIANGLE
}

data class SubGroupStyle(
    val color: Color,
    val softColor: Color,
    val shape: PinShape,
    val icon: ImageVector,
    val shortTitle: String
)

/**
 * Rich, distinctive color + marker shape + lightweight inline vector icon per CBSE sub-group.
 */
object SubGroupStyles {
    private val map = mapOf(
        // History
        "Congress Sessions" to SubGroupStyle(
            color = Color(0xFFDC2626), softColor = Color(0xFFFEE2E2),
            shape = PinShape.CIRCLE, icon = AppIcons.AccountBalance, shortTitle = "Congress Sessions"
        ),
        "Satyagraha Movements" to SubGroupStyle(
            color = Color(0xFFD97706), softColor = Color(0xFFFEF3C7),
            shape = PinShape.DIAMOND, icon = AppIcons.Campaign, shortTitle = "Satyagraha"
        ),
        "Jallianwala Bagh" to SubGroupStyle(
            color = Color(0xFF7C3AED), softColor = Color(0xFFEDE9FE),
            shape = PinShape.TRIANGLE, icon = AppIcons.HistoryEdu, shortTitle = "Jallianwala Bagh"
        ),
        "Dandi March" to SubGroupStyle(
            color = Color(0xFF0284C7), softColor = Color(0xFFE0F2FE),
            shape = PinShape.SQUARE, icon = AppIcons.DirectionsWalk, shortTitle = "Dandi March"
        ),

        // Resources & Development
        "Major Soil Types" to SubGroupStyle(
            color = Color(0xFFB45309), softColor = Color(0xFFFEF3C7),
            shape = PinShape.CIRCLE, icon = AppIcons.Layers, shortTitle = "Soil Types"
        ),

        // Water Resources
        "Major Dams" to SubGroupStyle(
            color = Color(0xFF0284C7), softColor = Color(0xFFE0F2FE),
            shape = PinShape.TRIANGLE, icon = AppIcons.Water, shortTitle = "Major Dams"
        ),

        // Agriculture
        "Major Crop Areas" to SubGroupStyle(
            color = Color(0xFF15803D), softColor = Color(0xFFDCFCE7),
            shape = PinShape.CIRCLE, icon = AppIcons.Grass, shortTitle = "Rice & Wheat"
        ),
        "Major Producer States" to SubGroupStyle(
            color = Color(0xFF7C3AED), softColor = Color(0xFFEDE9FE),
            shape = PinShape.SQUARE, icon = AppIcons.Agriculture, shortTitle = "Crop States"
        ),

        // Minerals & Energy Resources
        "Iron Ore Mines" to SubGroupStyle(
            color = Color(0xFFB91C1C), softColor = Color(0xFFFEE2E2),
            shape = PinShape.CIRCLE, icon = AppIcons.Landscape, shortTitle = "Iron Ore Mines"
        ),
        "Coal Mines" to SubGroupStyle(
            color = Color(0xFF334155), softColor = Color(0xFFE2E8F0),
            shape = PinShape.SQUARE, icon = AppIcons.LocalFireDepartment, shortTitle = "Coal Mines"
        ),
        "Oil Fields" to SubGroupStyle(
            color = Color(0xFF7C3AED), softColor = Color(0xFFEDE9FE),
            shape = PinShape.DIAMOND, icon = AppIcons.OilBarrel, shortTitle = "Oil Fields"
        ),
        "Thermal Power Plants" to SubGroupStyle(
            color = Color(0xFFEA580C), softColor = Color(0xFFFFEDD5),
            shape = PinShape.TRIANGLE, icon = AppIcons.Bolt, shortTitle = "Thermal Plants"
        ),
        "Nuclear Power Plants" to SubGroupStyle(
            color = Color(0xFF0891B2), softColor = Color(0xFFCFFAFE),
            shape = PinShape.DIAMOND, icon = AppIcons.Science, shortTitle = "Nuclear Plants"
        ),

        // Manufacturing Industries
        "Cotton Textile Industries" to SubGroupStyle(
            color = Color(0xFF2563EB), softColor = Color(0xFFDBEAFE),
            shape = PinShape.CIRCLE, icon = AppIcons.Checkroom, shortTitle = "Cotton Textiles"
        ),
        "Iron and Steel Plants" to SubGroupStyle(
            color = Color(0xFFBE123C), softColor = Color(0xFFFFE4E6),
            shape = PinShape.SQUARE, icon = AppIcons.Factory, shortTitle = "Steel Plants"
        ),
        "Software Technology Parks" to SubGroupStyle(
            color = Color(0xFF0F766E), softColor = Color(0xFFCCFBF1),
            shape = PinShape.DIAMOND, icon = AppIcons.Computer, shortTitle = "Software Parks"
        ),

        // Lifelines of National Economy
        "Major Sea Ports" to SubGroupStyle(
            color = Color(0xFF0369A1), softColor = Color(0xFFE0F2FE),
            shape = PinShape.TRIANGLE, icon = AppIcons.Anchor, shortTitle = "Sea Ports"
        ),
        "International Airports" to SubGroupStyle(
            color = Color(0xFF9333EA), softColor = Color(0xFFF3E8FF),
            shape = PinShape.SQUARE, icon = AppIcons.FlightTakeoff, shortTitle = "Airports"
        )
    )

    private val defaultStyle = SubGroupStyle(
        color = Color(0xFF0F766E), softColor = Color(0xFFCCFBF1),
        shape = PinShape.CIRCLE, icon = Icons.Rounded.LocationOn, shortTitle = "Locations"
    )

    fun forSubGroup(subGroup: String): SubGroupStyle = map[subGroup] ?: defaultStyle
}
