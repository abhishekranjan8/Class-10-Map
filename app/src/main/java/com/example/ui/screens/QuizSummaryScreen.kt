package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InteractionMode
import com.example.data.MapPoint
import com.example.data.QuizSummary
import com.example.data.SubGroupStyles
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AtlasNavy
import com.example.ui.theme.AtlasNavyLight
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectGreenSoft
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueSoft
import com.example.ui.theme.WrongRed
import com.example.ui.theme.WrongRedSoft

@Composable
fun QuizSummaryScreen(
    summary: QuizSummary,
    onReviseMissed: (List<MapPoint>) -> Unit,
    onReviseSkipped: (List<MapPoint>) -> Unit,
    onViewMissedOnMap: (MapPoint) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val missedPoints = summary.missedResults.map { it.point }
    val skippedPoints = summary.skippedPoints

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (missedPoints.isNotEmpty()) {
                        Button(
                            onClick = { onReviseMissed(missedPoints) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WrongRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .height(50.dp)
                                .testTag("revise_missed_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Revise Missed (${missedPoints.size})")
                        }
                    }
                    if (skippedPoints.isNotEmpty()) {
                        Button(
                            onClick = { onReviseSkipped(skippedPoints) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OceanBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .height(50.dp)
                                .testTag("revise_skipped_button")
                        ) {
                            Icon(AppIcons.SkipNext, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Practice Skipped (${skippedPoints.size})")
                        }
                    }
                    OutlinedButton(
                        onClick = onBackToHome,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(48.dp)
                            .testTag("summary_home_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Back to Home", color = MaterialTheme.colorScheme.primary)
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
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(AtlasNavy, AtlasNavyLight)))
                            .padding(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (summary.totalCount > 0 && summary.accuracyPercent >= 80) {
                                    AppIcons.EmojiEvents
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (summary.totalCount > 0 && summary.accuracyPercent >= 80) AmberAccent else Color.White,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Session Complete",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = summary.mode.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = OceanBlueSoft
                            )
                            if (summary.bestStreak >= 2) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = AmberAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Best streak: ${summary.bestStreak}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                SummaryStatBlock("${summary.correctCount}/${summary.totalCount}", "Score")
                                SummaryStatBlock("${summary.accuracyPercent}%", "Accuracy")
                                if (summary.skippedCount > 0) {
                                    SummaryStatBlock("${summary.skippedCount}", "Skipped")
                                }
                                SummaryStatBlock(formatTimer(summary.elapsedSeconds), "Time")
                            }
                        }
                    }
                }

                if (missedPoints.isEmpty() && skippedPoints.isEmpty() && summary.totalCount > 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CorrectGreenSoft),
                            border = BorderStroke(1.dp, CorrectGreen)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Flawless 100% Run!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CorrectGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "You nailed every single map point in this session.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AtlasNavy
                                )
                            }
                        }
                    }
                }

                if (missedPoints.isNotEmpty()) {
                    item {
                        Text(
                            text = "Missed Points (${missedPoints.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(missedPoints, key = { "missed_${it.id}" }) { pt ->
                        SummaryPointCard(
                            point = pt,
                            badgeColor = WrongRed,
                            badgeBg = WrongRedSoft,
                            onClick = { onViewMissedOnMap(pt) }
                        )
                    }
                }

                if (skippedPoints.isNotEmpty()) {
                    item {
                        Text(
                            text = "Skipped Points (${skippedPoints.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(skippedPoints, key = { "skipped_${it.id}" }) { pt ->
                        SummaryPointCard(
                            point = pt,
                            badgeColor = OceanBlue,
                            badgeBg = OceanBlueSoft,
                            onClick = { onViewMissedOnMap(pt) }
                        )
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}

@Composable
private fun SummaryPointCard(
    point: MapPoint,
    badgeColor: Color,
    badgeBg: Color,
    onClick: () -> Unit
) {
    val sgStyle = SubGroupStyles.forSubGroup(point.subGroup)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = sgStyle.icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = point.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${point.chapter} • ${point.subGroup}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (point.interactionMode != InteractionMode.BRUSH_AREA) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = point.state,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }
}

@Composable
private fun SummaryStatBlock(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OceanBlueSoft
        )
    }
}
