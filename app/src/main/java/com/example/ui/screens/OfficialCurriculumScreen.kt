package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * In-app Official CBSE Class X Map Work Curriculum viewer (no external PDF app needed).
 * Renders the exact content of pages 7 (starting from "CLASS X (2025-26)") and 8
 * from the uploaded syllabus PDF as crisp, fast, zero-bloat native layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialCurriculumScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    val paperBg = if (isDark) Color(0xFF141E2B) else Color.White
    val inkColor = if (isDark) Color(0xFFE8EEF5) else Color(0xFF111827)
    val lineColor = if (isDark) Color(0xFF475569) else Color(0xFF1F2937)
    val headerFill = if (isDark) Color(0xFF5A3434) else Color(0xFFE6B8AF)
    val headerInk = if (isDark) Color(0xFFFFEAEA) else Color(0xFF111827)
    val subText = MaterialTheme.colorScheme.onSurfaceVariant

    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Official Curriculum",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Class X (2025-26) • Map Work (Pages 7–8)",
                            style = MaterialTheme.typography.labelSmall,
                            color = subText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("official_curriculum_back_button")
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(PaddingValues(horizontal = 12.dp, vertical = 12.dp)),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // === PAGE 7 (cropped from "CLASS X (2025-26)" downward) ===
                CurriculumPageSheet(
                    pageLabel = "Page 7",
                    paperBg = paperBg,
                    lineColor = lineColor
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "CLASS X (2025-26)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = inkColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "MAP WORK",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = inkColor,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Table Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .background(headerFill)
                            .border(0.8.dp, lineColor)
                    ) {
                        TableCell(
                            modifier = Modifier.weight(0.20f),
                            borderRight = true,
                            lineColor = lineColor,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Subject",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = headerInk,
                                textAlign = TextAlign.Center
                            )
                        }
                        TableCell(
                            modifier = Modifier.weight(0.27f),
                            borderRight = true,
                            lineColor = lineColor,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Name of the\nChapter",
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = headerInk,
                                textAlign = TextAlign.Center
                            )
                        }
                        TableCell(
                            modifier = Modifier.weight(0.53f),
                            borderRight = false,
                            lineColor = lineColor,
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "List of areas to be located/ labeled/ identified on the map",
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = headerInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Row 1: History — Nationalism in India
                    CurriculumTableRow(
                        subject = "History",
                        chapter = "Nationalism in India",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        BoldDocText("I. Congress sessions:", inkColor)
                        BulletDocText("1920 Calcutta", inkColor)
                        BulletDocText("1920 Nagpur", inkColor)
                        BulletDocText("1927 Madras session", inkColor)
                        Spacer(Modifier.height(4.dp))
                        BoldDocText("II. 3 Satyagraha movements:", inkColor)
                        BulletDocText("Kheda", inkColor)
                        BulletDocText("Champaran", inkColor)
                        BulletDocText("Ahmedabad mill workers", inkColor)
                        Spacer(Modifier.height(4.dp))
                        BoldDocText("III. Jallianwala Bagh", inkColor)
                        BoldDocText("IV. Dandi March", inkColor)
                    }

                    // Row 2: Geography — Resources and Development
                    CurriculumTableRow(
                        subject = "Geography",
                        chapter = "Resources and Development",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        DocText("Identify Major Soil Types", inkColor)
                    }

                    // Row 3: Water Resources
                    CurriculumTableRow(
                        subject = "",
                        chapter = "Water Resources",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        BoldDocText("Locating and Labeling:", inkColor)
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.7.dp, lineColor)
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BulletDocText("Salal", inkColor)
                                BulletDocText("Bhakra Nangal", inkColor)
                                BulletDocText("Tehri", inkColor)
                                BulletDocText("Rana Pratap Sagar", inkColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                BulletDocText("Sardar Sarovar", inkColor)
                                BulletDocText("Hirakund", inkColor)
                                BulletDocText("Nagarjun Sagar", inkColor)
                                BulletDocText("Tungabhadra", inkColor)
                            }
                        }
                    }

                    // Row 4: Agriculture
                    CurriculumTableRow(
                        subject = "",
                        chapter = "Agriculture",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        BoldDocText("Identify:", inkColor)
                        BulletDocText("Major areas of Rice and Wheat", inkColor)
                        BulletDocText("Largest/Major producer states of Sugarcane, Tea, Coffee,", inkColor)
                        BulletDocText("Rubber, Cotton and Jute", inkColor)
                    }

                    // Row 5: Minerals and Energy Resources (Part 1)
                    CurriculumTableRow(
                        subject = "",
                        chapter = "Minerals and Energy Resources",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        BoldDocText("Identify:", inkColor)
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.7.dp, lineColor)
                                .padding(horizontal = 5.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BoldDocText("Iron Ore Mines", inkColor, 10.sp)
                                DocText("Mayurbhanj", inkColor, 10.sp)
                                DocText("Durg", inkColor, 10.sp)
                                DocText("Bailadila", inkColor, 10.sp)
                                DocText("Bellary", inkColor, 10.sp)
                                DocText("Kudremukh", inkColor, 10.sp)
                            }
                            Column(modifier = Modifier.weight(0.9f)) {
                                BoldDocText("Coal Mines", inkColor, 10.sp)
                                DocText("Raniganj", inkColor, 10.sp)
                                DocText("Bokaro", inkColor, 10.sp)
                                DocText("Talcher", inkColor, 10.sp)
                                DocText("Neyveli", inkColor, 10.sp)
                            }
                            Column(modifier = Modifier.weight(1.1f)) {
                                BoldDocText("Oil Fields", inkColor, 10.sp)
                                DocText("Digboi Naharkatia", inkColor, 10.sp)
                                DocText("Mumbai High", inkColor, 10.sp)
                                DocText("Bassien", inkColor, 10.sp)
                                DocText("Kalol", inkColor, 10.sp)
                                DocText("Ankaleshwar", inkColor, 10.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "7",
                        fontSize = 11.sp,
                        color = subText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // === PAGE 8 ===
                CurriculumPageSheet(
                    pageLabel = "Page 8",
                    paperBg = paperBg,
                    lineColor = lineColor
                ) {
                    // Top continuation row: Power Plants
                    CurriculumTableRow(
                        subject = "",
                        chapter = "",
                        lineColor = lineColor,
                        inkColor = inkColor,
                        borderTop = true
                    ) {
                        BoldDocText("Locate and label: Power Plants", inkColor)
                        Spacer(Modifier.height(3.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.7.dp, lineColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(0.5.dp, lineColor)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    BoldDocText("Thermal", inkColor, 10.5.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(0.5.dp, lineColor)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    BoldDocText("Nuclear", inkColor, 10.5.sp)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(0.5.dp, lineColor)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    BulletDocText("Namrup", inkColor, 10.5.sp)
                                    BulletDocText("Singrauli", inkColor, 10.5.sp)
                                    BulletDocText("Ramagundam", inkColor, 10.5.sp)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(0.5.dp, lineColor)
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    BulletDocText("Narora", inkColor, 10.5.sp)
                                    BulletDocText("Kakrapara", inkColor, 10.5.sp)
                                    BulletDocText("Tarapur", inkColor, 10.5.sp)
                                    BulletDocText("Kalpakkam", inkColor, 10.5.sp)
                                }
                            }
                        }
                    }

                    // Row: Manufacturing Industries
                    CurriculumTableRow(
                        subject = "",
                        chapter = "Manufacturing Industries",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        BulletDocText("Manufacturing Industries (Locating and labeling only)", inkColor)
                        BulletDocText("Cotton textile Industries: a. Mumbai, b. Indore, c. Surat, d. Kanpur, e. Coimbatore", inkColor)
                        BulletDocText("Iron and Steel Plants: a. Durgapur, b. Bokaro, c. Jamshedpur, d. Bhilai, e. Vijayanagar, f. Salem", inkColor)
                        BulletDocText("Software technology Parks: a. Noida, b. Gandhi-nagar, c. Mumbai, d. Pune, e. Hyderabad, f. Bengaluru, g. Chennai, h. Thiruvananthapuram", inkColor)
                    }

                    // Row: Lifelines of National Economy
                    CurriculumTableRow(
                        subject = "",
                        chapter = "Lifelines of National Economy",
                        lineColor = lineColor,
                        inkColor = inkColor
                    ) {
                        DocText("Locating and Labeling", inkColor)
                        Spacer(Modifier.height(3.dp))
                        BoldDocText("a. Major Sea Ports", inkColor)
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.7.dp, lineColor)
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BulletDocText("Kandla", inkColor)
                                BulletDocText("Mumbai", inkColor)
                                BulletDocText("Marmagao", inkColor)
                                BulletDocText("New Mangalore", inkColor)
                                BulletDocText("Kochi", inkColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                BulletDocText("Tuticorin", inkColor)
                                BulletDocText("Chennai", inkColor)
                                BulletDocText("Visakhapatnam", inkColor)
                                BulletDocText("Paradip", inkColor)
                                BulletDocText("Haldia", inkColor)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        BoldDocText("b. International Airports", inkColor)
                        BulletDocText("Amritsar (Raja Sansi-Sri Guru Ram Das ji)", inkColor)
                        BulletDocText("Delhi (Indira Gandhi)", inkColor)
                        BulletDocText("Mumbai (Chhatrapati Shivaji)", inkColor)
                        BulletDocText("Chennai (Meenambakkam)", inkColor)
                        BulletDocText("Kolkata (Netaji Subhash Chandra Bose)", inkColor)
                        BulletDocText("Hyderabad (Rajiv Gandhi)", inkColor)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Note Block
                    BoldDocText("Note", inkColor, 11.5.sp)
                    Spacer(Modifier.height(2.dp))
                    DocText("1.  Items of Locating and Labelling may also be given for Identification.", inkColor, 11.sp)
                    DocText("2.  The Maps available in the website of Govt. of India may be used.", inkColor, 11.sp)

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "8",
                        fontSize = 11.sp,
                        color = subText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CurriculumPageSheet(
    pageLabel: String,
    paperBg: Color,
    lineColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = paperBg,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = pageLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun CurriculumTableRow(
    subject: String,
    chapter: String,
    lineColor: Color,
    inkColor: Color,
    borderTop: Boolean = false,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(0.8.dp, lineColor)
    ) {
        TableCell(
            modifier = Modifier.weight(0.20f),
            borderRight = true,
            lineColor = lineColor,
            contentAlignment = Alignment.TopCenter
        ) {
            if (subject.isNotEmpty()) {
                Text(
                    text = subject,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = inkColor,
                    textAlign = TextAlign.Center
                )
            }
        }
        TableCell(
            modifier = Modifier.weight(0.27f),
            borderRight = true,
            lineColor = lineColor,
            contentAlignment = Alignment.TopCenter
        ) {
            if (chapter.isNotEmpty()) {
                Text(
                    text = chapter,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    color = inkColor,
                    textAlign = TextAlign.Center
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(0.53f)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun TableCell(
    modifier: Modifier = Modifier,
    borderRight: Boolean,
    lineColor: Color,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .then(
                if (borderRight) {
                    Modifier.border(
                        width = 0.4.dp,
                        color = lineColor
                    )
                } else Modifier
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = contentAlignment
    ) {
        content()
    }
}

@Composable
private fun BoldDocText(text: String, color: Color, fontSize: androidx.compose.ui.unit.TextUnit = 10.5.sp) {
    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = (fontSize.value + 3.5f).sp,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

@Composable
private fun DocText(text: String, color: Color, fontSize: androidx.compose.ui.unit.TextUnit = 10.5.sp) {
    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = (fontSize.value + 3.5f).sp,
        color = color
    )
}

@Composable
private fun BulletDocText(text: String, color: Color, fontSize: androidx.compose.ui.unit.TextUnit = 10.5.sp) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "• ",
            fontSize = fontSize,
            lineHeight = (fontSize.value + 3.5f).sp,
            color = color
        )
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = (fontSize.value + 3.5f).sp,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}
