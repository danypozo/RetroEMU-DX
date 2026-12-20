package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Procedural Sega 32X Bezel Overlay Composable.
 * Features:
 * - Matte anthracite / black console chassis with bevels and air vents
 * - Signature metallic gold upper band
 * - Official-style Sega 32X badge (white "SEGA", bold red "32X" with white edge, "32-BIT RISC CARTRIDGE SYSTEM")
 * - 4:3 central screen framing with real-time scale and offset calibration support
 * - Red LED power indicator
 */
@Composable
fun Sega32xBezelOverlay(
    screenScale: Float = 1.0f,
    screenOffsetX: Float = 0f,
    screenOffsetY: Float = 0f,
    showBezel: Boolean = true,
    statusMessage: String? = null,
    isGameLoaded: Boolean = true,
    onOpenLibrary: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115)),
        contentAlignment = Alignment.Center
    ) {
        if (showBezel) {
            // Sega 32X Matte Anthracite Chassis
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
                    .testTag("sega_32x_bezel_chassis"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF181B20)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF22262D),
                                    Color(0xFF181B20),
                                    Color(0xFF14161A)
                                )
                            )
                        )
                        .border(1.5.dp, Color(0xFF2E333D), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Serigraphy Header Plate (Matching MegaDrive / Console Bezel style)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(3.dp)
                                    .background(Color(0xFFD31027), RoundedCornerShape(1.dp))
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(3.dp)
                                    .background(Color(0xFFD4AF37), RoundedCornerShape(1.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "32-BIT RISC HIGH DEFINITION GRAPHICS",
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1E222A),
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Power LED Indicator
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color(0xFFFF2E2E), CircleShape)
                                    .border(0.5.dp, Color(0xFF6B0000), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "POWER",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E222A)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Center Screen Display Container (Responsive aspect ratio support)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = screenScale
                                scaleY = screenScale
                                translationX = screenOffsetX
                                translationY = screenOffsetY
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        content()
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Bottom Sega 32X Gold Badge & Header Plate (Positioned at bottom like MegaDrive)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF8A6D2B),
                                        Color(0xFFD4AF37),
                                        Color(0xFFFFF2A8),
                                        Color(0xFFD4AF37),
                                        Color(0xFF8A6D2B)
                                    )
                                )
                            )
                            .border(0.8.dp, Color(0xFF5E4918), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left Brand: SEGA + 32X
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SEGA",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif,
                                    letterSpacing = 1.5.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Red 32X Pill Badge
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = Color(0xFFE50914),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "32X",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            textAlign = TextAlign.Center,
                                            style = androidx.compose.ui.text.TextStyle(
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                            }

                            // Subtitle
                            Text(
                                text = statusMessage ?: "32-BIT RISC CARTRIDGE SYSTEM",
                                color = Color(0xFF2A200B),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }
        } else {
            // Borderless Presentation (Bezel OFF)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = screenScale
                        scaleY = screenScale
                        translationX = screenOffsetX
                        translationY = screenOffsetY
                    },
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}
