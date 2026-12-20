package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Custom procedural Bezel Overlays for:
 * - PCE: NEC PC Engine / TurboGrafx-16
 * - SGX: NEC PC Engine SuperGrafx
 * - NGPC: SNK Neo Geo Pocket Color
 * - WS: Bandai WonderSwan
 * - WSC: Bandai WonderSwan Color
 */
@Composable
fun RetroSystemBezelOverlay(
    systemTag: String,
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
            .background(Color(0xFF0D0F12)),
        contentAlignment = Alignment.Center
    ) {
        if (showBezel) {
            when (systemTag.uppercase()) {
                "ATARI2600", "A26", "2600", "A2600" -> Atari2600BezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "ATARI5200", "A52", "5200", "A5200" -> Atari5200BezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "ATARI7800", "A78", "7800", "A7800" -> Atari7800BezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "LYNX", "ATARILYNX", "ATARI_LYNX" -> AtariLynxBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SEGACD", "SCD", "MEGACD", "MEGA_CD" -> SegaCdBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "GBA", "GAMEBOYADVANCE", "AGB" -> GbaBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "GBC", "GAMEBOYCOLOR" -> GbcBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SNES", "SFC", "SUPER_NES", "SUPER_FAMICOM", "MSU1", "SNESMSU", "SNES_MSU1" -> SnesBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SATELLAVIEW", "BSX", "BS-X", "NINTENDO_SATELLAVIEW" -> SatellaviewBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SUFAMI", "SUFAMITURBO", "SUFAMI_TURBO", "BANDAI_SUFAMI_TURBO" -> SufamiTurboBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "MEGADRIVE", "GENESIS", "MD", "MEGADRIVE_MSU", "MD_MSU", "MSUMD", "MSU-MD" -> GenesisBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "MASTERSYSTEM", "SMS" -> SmsBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "GAMEGEAR", "GG" -> GgBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "NES", "FC", "FAMICOM" -> NesBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "PCE", "TG16", "PCECD", "PCENGINECD", "PCE-CD", "TGCD", "TG-CD", "TURBOGRAFXCD" -> PceBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SGX" -> SgxBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "NGPC" -> NgpcBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "NGP" -> NgpBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "WSC", "WSWANC" -> WscBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "WS", "WSWAN" -> WsBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "SATURN", "SEGA_SATURN", "SEGA SATURN", "SEGASATURN" -> SaturnBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "N64", "NINTENDO64", "NINTENDO_64" -> N64BezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "PSX", "PS1", "PLAYSTATION", "PS" -> PsxBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "DREAMCAST", "DC", "SEGA_DREAMCAST" -> DreamcastBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "PSP", "PLAYSTATIONPORTABLE" -> PspBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "NDS", "DS", "NINTENDODS", "3DS", "N3DS", "NINTENDO_3DS", "NINTENDO3DS" -> NdsBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "NEOGEO", "NG", "NEOGEOAES", "NEOGEOMVS", "NEOGEOCD", "NEOCD" -> NeoGeoBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                "CPS1", "CPS2", "CPS3", "CPS", "NAOMI", "SEGA_NAOMI", "SEGANAOMI", "NAOMI2", "SEGA_NAOMI_2", "SEGANAOMI2", "ATOMISWAVE", "AWAVE", "SAMMY_ATOMISWAVE", "GC", "GAMECUBE", "GCHD", "GAMECUBEHD", "GAMECUBE_HD", "TRIFORCE", "SEGA_TRIFORCE", "SEGATRIFORCE", "WII", "NINTENDO_WII", "ARCADE", "FBNEO" -> CapcomCpsBezelChassis(
                    systemTag = systemTag,
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
                else -> NesBezelChassis(
                    screenScale = screenScale,
                    screenOffsetX = screenOffsetX,
                    screenOffsetY = screenOffsetY,
                    content = content
                )
            }
        } else {
            // Bezelless clean edge-to-edge frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                    .scale(screenScale),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }

        // Overlay status message if any
        if (statusMessage != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = statusMessage,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Empty state keeps the clean dark chassis without flashing a green standby card on exit
    }
}

// -------------------------------------------------------------------------------------------------
// 1. PCE: NEC PC Engine / TurboGrafx-16 Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun PceBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .testTag("pce_bezel_chassis"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE5E5E3)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFEDECE9),
                            Color(0xFFE2E1DD),
                            Color(0xFFD6D4CF)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFFBFBCB4), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: HuCard slot markings and orange/crimson stripes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .background(Color(0xFFFF5722), RoundedCornerShape(1.dp))
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .background(Color(0xFFC62828), RoundedCornerShape(1.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HuCARD SYSTEM / 16-BIT AUDIO & VIDEO",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF424242),
                        letterSpacing = 0.4.sp
                    )
                }

                // Power & HuCard lock LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFFB71C1C), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF424242)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: NEC and PC Engine logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NEC",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF212121),
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFFF5722), RoundedCornerShape(3.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PC Engine",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = "TURBOGRAFX-16 ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF616161),
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 2. SGX: NEC PC Engine SuperGrafx Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun SgxBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .testTag("sgx_bezel_chassis"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2126)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2B3038),
                            Color(0xFF1E2229),
                            Color(0xFF15171C)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF3B4250), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: Brutalist industrial louvers and cyan/orange stripes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .background(Color(0xFF00E5FF), RoundedCornerShape(1.dp))
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .background(Color(0xFFFF6D00), RoundedCornerShape(1.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SUPERGRAFX 16-BIT MULTI-CHIP ENGINE",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF90A4AE),
                        letterSpacing = 0.4.sp
                    )
                }

                // Dual status LEDs
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF00E676), CircleShape)
                            .border(0.5.dp, Color(0xFF004D40), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFFD600), CircleShape)
                            .border(0.5.dp, Color(0xFFFF6F00), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "READY",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: NEC and SuperGrafx badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NEC",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF00E5FF), RoundedCornerShape(3.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SuperGrafx",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF0F1115)
                        )
                    }
                }

                Text(
                    text = "DUAL VDC-A/B ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C),
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3. NGPC: SNK Neo Geo Pocket Color Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun NgpcBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("ngpc_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2838)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF28354A),
                            Color(0xFF1E2838),
                            Color(0xFF151C28)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF384C6A), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: SNK blue bar and Pocket Color subtext
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1976D2), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "SNK",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "16-BIT COLOR DISPLAY / STEREO SOUND",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF90CAF9),
                        letterSpacing = 0.3.sp
                    )
                }

                // Battery LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFFB71C1C), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "BATTERY",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF90CAF9)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: NEO GEO POCKET COLOR multi-colored typography
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NEO GEO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POCKET",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFB0BEC5),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    // Multi-colored "COLOR"
                    Row {
                        Text(text = "C", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF1744))
                        Text(text = "O", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD600))
                        Text(text = "L", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF00E676))
                        Text(text = "O", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFF2979FF))
                        Text(text = "R", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF4081))
                    }
                }

                Text(
                    text = "NEO·GEO WORLD",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64B5F6),
                    fontStyle = FontStyle.Italic
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3b. NGP: SNK Neo Geo Pocket Monochrome Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun NgpBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("ngp_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF37474F)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF5E6D82),
                            Color(0xFF434E5E),
                            Color(0xFF2C343E)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF78909C), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: SNK blue bar and Pocket Monochrome subtext
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1976D2), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "SNK",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "8-BIT MONOCHROME DISPLAY / STEREO SOUND",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF1),
                        letterSpacing = 0.3.sp
                    )
                }

                // Battery LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFFB71C1C), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "BATTERY",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF1)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: NEO GEO POCKET
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NEO GEO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POCKET",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF1),
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = "NEO·GEO WORLD",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB0BEC5),
                    fontStyle = FontStyle.Italic
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 4. WS: Bandai WonderSwan Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun WsBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("ws_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF252930)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF333842),
                            Color(0xFF252930),
                            Color(0xFF1C1E24)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF454B57), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: Bandai badge and 16-bit sound
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD32F2F), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "BANDAI",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "16-BIT HIGH CONTRAST LCD / COMPACT SYSTEM",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB0BEC5),
                        letterSpacing = 0.3.sp
                    )
                }

                // Battery LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFF8E0000), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: WonderSwan elegant script logo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WonderSwan",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    color = Color.White,
                    letterSpacing = 0.8.sp
                )

                Text(
                    text = "MODEL WS-001",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 5. WSC: Bandai WonderSwan Color Bezel
// -------------------------------------------------------------------------------------------------
@Composable
private fun WscBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("wsc_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2330)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF283042),
                            Color(0xFF1E2330),
                            Color(0xFF151922)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF3B4860), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: Bandai badge and iridescent color stripe
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD32F2F), RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "BANDAI",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "REFLECTIVE COLOR LCD DISPLAY",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF80DEEA),
                        letterSpacing = 0.3.sp
                    )
                }

                // Battery LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFF8E0000), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF80DEEA)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: WonderSwan with holographic-style "COLOR" badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "WonderSwan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        color = Color.White,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF00E5FF), Color(0xFFFF4081))
                                ),
                                RoundedCornerShape(3.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "COLOR",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                Text(
                    text = "MODEL WSC-001",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF80DEEA)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 6. NES: Nintendo Entertainment System Bezel Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun NesBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .testTag("nes_bezel_chassis"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF222428)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF32363E),
                            Color(0xFF23262D),
                            Color(0xFF181A1F)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF4A505C), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header serigraphy: Red Nintendo Entertainment System logo and Power LED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD32F2F), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Nintendo",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ENTERTAINMENT SYSTEM®",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFE0E0E0),
                        letterSpacing = 0.6.sp
                    )
                }

                // Power Status Red LED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                            .border(0.5.dp, Color(0xFFB71C1C), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center Screen Display Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom branding: NES Control Deck model label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NES-001 CONTROL DECK",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFD32F2F),
                    letterSpacing = 0.8.sp
                )

                Text(
                    text = "8-BIT HIGH RESOLUTION ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C),
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 8. ATARI 2600: Woodgrain / Ribbed Black VCS Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun Atari2600BezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(14.dp), clip = false)
            .testTag("atari2600_bezel_chassis"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1A16)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF3E2723), // Woodgrain warm top accent
                            Color(0xFF211714),
                            Color(0xFF121212)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF5D4037), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Atari Rainbow Fuji Logo & VCS serigraphy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Iconic Atari Fuji Logo Stripes (Red / Orange / Yellow)
                    Row(
                        modifier = Modifier
                            .height(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                    ) {
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(Color(0xFFE53935)))
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(Color(0xFFFB8C00)))
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(Color(0xFFFDD835)))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ATARI 2600",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFB74D),
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = "VIDEO COMPUTER SYSTEM™",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBCAAA4),
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Center CRT Frame
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Bottom: Switch controls serigraphy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COLOR / B&W  •  GAME SELECT  •  GAME RESET",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8D6E63),
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "CX-2600",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFCC80)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 9. ATARI 5200: SuperSystem High-Tech Sleek Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun Atari5200BezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("atari5200_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181A1D)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2C3038),
                            Color(0xFF1E2126),
                            Color(0xFF14161A)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF3F4652), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1976D2), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ATARI",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "5200 SUPER SYSTEM",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF64B5F6),
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = "4-PORT ADVANCED ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF90A4AE)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "START  •  PAUSE  •  RESET",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C)
                )
                Text(
                    text = "ANALOG PRECISION CONTROLLER",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64B5F6)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 10. ATARI 7800: ProSystem Rainbow Stripe Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun Atari7800BezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("atari7800_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E2024)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2D3139),
                            Color(0xFF1F2228),
                            Color(0xFF131518)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF454D5A), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ATARI 7800",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF7043),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ProSystem™",
                        fontSize = 8.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFCC80)
                    )
                }

                // 7800 Rainbow Line
                Row(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFE53935)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFB8C00)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFDD835)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF43A047)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF1E88E5)))
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MARIA CUSTOM GRAPHICS PROCESSOR",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF90A4AE)
                )
                Text(
                    text = "2600 COMPATIBLE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF8A65)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 11. ATARI LYNX: 16-Bit Color Handheld Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun AtariLynxBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("atarilynx_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF212328)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF333742),
                            Color(0xFF23262E),
                            Color(0xFF181A20)
                        )
                    )
                )
                .border(2.dp, Color(0xFF474E5D), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE65100), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ATARI",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LYNX™",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF9800),
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = "16-BIT COLOR HANDHELD",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB0BEC5)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FLIP  •  OPTION 1  •  OPTION 2",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C)
                )
                Text(
                    text = "HARDWARE ZOOM & SCALING",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB74D)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 12. SEGA CD / MEGA-CD Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SegaCdBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("segacd_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141820)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1F2838),
                            Color(0xFF151B27),
                            Color(0xFF0D121B)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF2C3B52), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF0D47A1), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SEGA",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "MEGA-CD / SEGA CD",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFD54F),
                        letterSpacing = 0.8.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color(0xFF00E676), CircleShape)
                            .border(0.5.dp, Color(0xFF00B0FF), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ACCESS",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF81D4FA)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "16-BIT CD-ROM MULTIMEDIA SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF90CAF9)
                )
                Text(
                    text = "ROTATION & SCALING DSP",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFE082)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 13. GAME BOY ADVANCE (GBA) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun GbaBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .testTag("gba_bezel_chassis"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF39335A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF4C4478),
                            Color(0xFF383258),
                            Color(0xFF262140)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF5E5494), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Nintendo",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB39DDB)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "GAME BOY ADVANCE",
                        fontSize = 8.5.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFEDE7F6),
                        letterSpacing = 0.8.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF76FF03), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB39DDB)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "32-BIT ARM7TDMI ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9575CD)
                )
                Text(
                    text = "WIDE 3:2 SCREEN",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD1C4E9)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 14. GAME BOY COLOR (GBC) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun GbcBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(18.dp), clip = false)
            .testTag("gbc_bezel_chassis"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF382348)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF4C2F61),
                            Color(0xFF362045),
                            Color(0xFF22132D)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF674084), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "GAME BOY",
                        fontSize = 8.5.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFE1BEE7),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "C",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF5252)
                    )
                    Text(
                        text = "O",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFEB3B)
                    )
                    Text(
                        text = "L",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF69F0AE)
                    )
                    Text(
                        text = "O",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF40C4FF)
                    )
                    Text(
                        text = "R",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFE040FB)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BATTERY",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCE93D8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COLOR TFT DISPLAY",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFBA68C8)
                )
                Text(
                    text = "CGB-001",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFE1BEE7)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 15. SUPER NINTENDO (SNES) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SnesBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("snes_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFD6D6DB)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFE2E2E6),
                            Color(0xFFD0D0D6),
                            Color(0xFFBCBCC4)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFFA2A2B0), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SUPER NINTENDO",
                        fontSize = 9.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF5E35B1),
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ENTERTAINMENT SYSTEM",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF424242)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFE53935), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POWER",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF616161)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "16-BIT STEREO SOUND PROCESSOR",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF5E35B1)
                )
                Text(
                    text = "MODE 7 3D ROTATION",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF757575)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 15B. NINTENDO SATELLAVIEW (BS-X) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SatellaviewBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("satellaview_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2233)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF282C42),
                            Color(0xFF1D2030),
                            Color(0xFF151824)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF7C4DFF), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "NINTENDO SATELLAVIEW",
                        fontSize = 9.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFB388FF),
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BS-X SATELLITE",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCFD8DC)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFF00E5FF), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BS-SIGNAL",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF90A4AE)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ST.GIGA BROADCAST MODEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9575CD)
                )
                Text(
                    text = "SUPER FAMICOM EXPANSION",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF90A4AE)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 15C. BANDAI SUFAMI TURBO Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SufamiTurboBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("sufami_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF23252D)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2D303A),
                            Color(0xFF22242C),
                            Color(0xFF181A20)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFFFF4081), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BANDAI SUFAMI TURBO",
                        fontSize = 9.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFF80AB),
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DUAL MINI-CART",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF80DEEA)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF4081), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "TURBO",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB0BEC5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SLOT A + SLOT B LINK SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF80AB)
                )
                Text(
                    text = "BANDAI 1996 • SFC",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF90A4AE)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 16. SEGA GENESIS / MEGA DRIVE Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun GenesisBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("genesis_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141517)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF23252A),
                            Color(0xFF17181C),
                            Color(0xFF0F1012)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF383C45), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD32F2F), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "16-BIT",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SEGA GENESIS / MEGA DRIVE",
                        fontSize = 8.5.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF1),
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = "HIGH DEFINITION GRAPHICS",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFB300)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STEREO SOUND / HEADPHONE JACK",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C)
                )
                Text(
                    text = "BLAST PROCESSING",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE53935)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 17. SEGA MASTER SYSTEM (SMS) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SmsBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("sms_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1A1A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2C2224),
                            Color(0xFF1C1617),
                            Color(0xFF120E0F)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF4A3438), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFC2185B), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SEGA",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "MASTER SYSTEM",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFF48FB1),
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = "POWER BASE",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFE0E0E0)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CARTRIDGE / SEGA CARD SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFAD1457)
                )
                Text(
                    text = "8-BIT GRAPHICS",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB0BEC5)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 18. SEGA GAME GEAR (GG) Handheld Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun GgBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .testTag("gg_bezel_chassis"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1D22)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF282C34),
                            Color(0xFF1C1E24),
                            Color(0xFF121418)
                        )
                    )
                )
                .border(2.dp, Color(0xFF3F4450), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Sega Tri-Color Stripes (Blue / Yellow / Red)
                    Row(
                        modifier = Modifier
                            .height(14.dp)
                            .clip(RoundedCornerShape(2.dp))
                    ) {
                        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(Color(0xFF1976D2)))
                        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(Color(0xFFFBC02D)))
                        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(Color(0xFFD32F2F)))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "GAME GEAR™",
                        fontSize = 9.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF1),
                        letterSpacing = 0.8.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF1744), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BATTERY",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF90A4AE)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COLOR FULL-ACTION PORTABLE VIDEO GAME SYSTEM",
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF78909C)
                )
                Text(
                    text = "4096 COLORS",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4FC3F7)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// CAPCOM CP SYSTEM (CPS1 / CPS2 / CPS3) ARCADE CABINET CHASSIS
// -------------------------------------------------------------
@Composable
fun CapcomCpsBezelChassis(
    systemTag: String,
    screenScale: Float = 1.0f,
    screenOffsetX: Float = 0f,
    screenOffsetY: Float = 0f,
    content: @Composable () -> Unit
) {
    val upperTag = systemTag.uppercase()
    val isNaomi2 = upperTag.contains("NAOMI2") || upperTag.contains("NAOMI 2") || upperTag.contains("NAOMI_2")
    val isNaomi = !isNaomi2 && upperTag.contains("NAOMI")
    val isAtomiswave = upperTag.contains("ATOMISWAVE") || upperTag == "AWAVE"
    val isTriforce = upperTag.contains("TRIFORCE")
    val isGcHd = upperTag == "GCHD" || upperTag.contains("GAMECUBEHD") || upperTag.contains("GAMECUBE_HD") || upperTag.contains("GAMECUBE HD")
    val isGc = !isGcHd && (upperTag == "GC" || upperTag.contains("GAMECUBE"))
    val isWii = upperTag == "WII" || upperTag.contains("NINTENDO_WII")
    val isCps3 = upperTag.contains("CPS3")
    val isCps2 = upperTag.contains("CPS2")

    val accentColor = when {
        isNaomi2 -> Color(0xFFFF8F00)     // Sega NAOMI 2 Gold/Orange
        isNaomi -> Color(0xFF00ACC1)      // Sega NAOMI Cyan
        isAtomiswave -> Color(0xFF43A047) // Sammy Atomiswave Green
        isTriforce -> Color(0xFF1E88E5)   // Sega Triforce Electric Blue
        isGcHd -> Color(0xFFAB47BC)       // GameCube HD Vivid Purple
        isGc -> Color(0xFF5E35B1)         // GameCube Indigo
        isWii -> Color(0xFF29B6F6)        // Nintendo Wii Sky Blue
        isCps3 -> Color(0xFFAB47BC)       // CPS3 Purple
        isCps2 -> Color(0xFF1E88E5)       // CPS2 Blue
        else -> Color(0xFFE53935)         // CPS1 Red
    }

    val systemTitle = when {
        isNaomi2 -> "SEGA NAOMI 2 ARCADE"
        isNaomi -> "SEGA NAOMI ARCADE"
        isAtomiswave -> "SAMMY ATOMISWAVE"
        isTriforce -> "SEGA TRIFORCE"
        isGcHd -> "NINTENDO GAMECUBE HD"
        isGc -> "NINTENDO GAMECUBE"
        isWii -> "NINTENDO WII"
        isCps3 -> "CAPCOM CP SYSTEM III"
        isCps2 -> "CAPCOM CP SYSTEM II"
        else -> "CAPCOM CP SYSTEM"
    }

    val subtitle = when {
        isNaomi2 -> "ELAN T&L + 2x POWERVR2 ARCADE BOARD"
        isNaomi -> "128-BIT POWERVR2 ARCADE BOARD"
        isAtomiswave -> "DREAMCAST-BASED ARCADE SYSTEM"
        isTriforce -> "128-BIT ARCADE SYSTEM"
        isGcHd -> "CUSTOM HI-RES TEXTURES • DOLPHIN ENGINE"
        isGc -> "128-BIT GEKKO + FLIPPER SYSTEM"
        isWii -> "BROADWAY + HOLLYWOOD CONSOLE"
        isCps3 -> "32-BIT CUSTOM ARCADE HARDWARE"
        isCps2 -> "Q-SOUND DIGITAL AUDIO • ARCADE"
        else -> "16-BIT STEREO ARCADE SYSTEM"
    }

    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp)
            .shadow(12.dp, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF14171D))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF232731), Color(0xFF13161C), Color(0xFF0F1116))
                    )
                )
                .border(2.dp, Brush.horizontalGradient(listOf(Color(0xFF3B4252), accentColor.copy(alpha = 0.6f), Color(0xFF3B4252))), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Serigraphy / Arcade Marquee Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(accentColor, CircleShape)
                            .border(0.5.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = systemTitle,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subtitle,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF88C0D0),
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(Color(0xFFA3BE8C), CircleShape)
                            .border(0.5.dp, Color.White, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Center Display CRT Container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Bottom Arcade / Console Badging
            val brandText = when {
                isTriforce -> "SEGA"
                isGcHd || isGc || isWii -> "NINTENDO"
                isNaomi2 || isNaomi -> "SEGA"
                isAtomiswave -> "SAMMY"
                else -> "CAPCOM"
            }
            val brandColor = when {
                isTriforce -> Color(0xFF64B5F6)
                isGcHd -> Color(0xFFE1BEE7)
                isGc -> Color(0xFFB39DDB)
                isWii -> Color(0xFF81D4FA)
                isNaomi2 -> Color(0xFFFFB74D)
                isNaomi -> Color(0xFF4DD0E1)
                isAtomiswave -> Color(0xFF81C784)
                else -> Color(0xFFFFCC00)
            }
            val badgeText = when {
                isTriforce -> "TRIFORCE"
                isGcHd -> "GCHD"
                isGc -> "GAMECUBE"
                isWii -> "WII"
                isNaomi2 -> "NAOMI 2"
                isNaomi -> "NAOMI"
                isAtomiswave -> "ATOMISWAVE"
                isCps3 -> "CPS-3"
                isCps2 -> "CPS-2"
                else -> "CPS-1"
            }
            val rightStatusText = when {
                isTriforce -> "INSERT COIN"
                isGcHd -> "DOL-001 • HI-RES"
                isGc -> "DOL-001 • 128-BIT"
                isWii -> "RVL-001 • OPTICAL"
                else -> "INSERT COIN"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = brandText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = brandColor,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = 1.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(accentColor, RoundedCornerShape(3.dp))
                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = rightStatusText,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFEBCB8B),
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 19. SEGA SATURN Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun SaturnBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("saturn_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13151A)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF222630),
                            Color(0xFF161821),
                            Color(0xFF0F1017)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF3B4252), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD08770), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "32-BIT",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SEGA SATURN",
                        fontSize = 9.sp,
                        fontStyle = FontStyle.Normal,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF4),
                        letterSpacing = 1.2.sp
                    )
                }

                Text(
                    text = "MULTI-BUS ARCHITECTURE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DIRECT MEMORY / DOUBLE SPEED CD-ROM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "POWERED BY YABASANSHIRO",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA3BE8C)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 20. NINTENDO 64 Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun N64BezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("n64_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181A1F)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2A2E37),
                            Color(0xFF1C1E25),
                            Color(0xFF121318)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF434C5E), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF2E3440), RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("N", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFFBF616A))
                        Text("6", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFFA3BE8C))
                        Text("4", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFFEBCB8B))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NINTENDO 64",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF4),
                        letterSpacing = 1.2.sp
                    )
                }

                Text(
                    text = "3D REALITY ENGINE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF81A1C1)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXPANSION PAK READY",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "64-BIT ADVANCED GRAPHICS",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB48EAD)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 21. SONY PLAYSTATION (PSX) Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun PsxBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("psx_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B2E36)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF3B404C),
                            Color(0xFF2D313A),
                            Color(0xFF1E2128)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF4C566A), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF88C0D0), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PS",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF2E3440)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PlayStation",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF4),
                        letterSpacing = 0.8.sp
                    )
                }

                Text(
                    text = "32-BIT DISC SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DUALSHOCK COMPATIBLE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "CD-ROM DIGITAL AUDIO",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA3BE8C)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 22. SEGA DREAMCAST Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun DreamcastBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("dreamcast_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF232832)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF353C4A),
                            Color(0xFF282E3A),
                            Color(0xFF1B1F27)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF81A1C1), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFD08770), CircleShape)
                            .size(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🌀", fontSize = 8.sp)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Dreamcast",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF4),
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = "128-BIT SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "POWERVR 2DC GRAPHICS",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "VMU ACTIVE MEMORY",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEBCB8B)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 23. SONY PSP Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun PspBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("psp_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101216)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF21252F),
                            Color(0xFF151820),
                            Color(0xFF0C0E13)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF434C5E), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PlayStation Portable",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFECEFF4),
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "UMD SYSTEM / 16:9",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF81A1C1)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MEMORY STICK PRO DUO",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "PSP HANDHELD SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA3BE8C)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 24. NINTENDO DS Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun NdsBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("nds_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1E24)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2C323D),
                            Color(0xFF1F232B),
                            Color(0xFF13161C)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF4C566A), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NINTENDO DS",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFECEFF4),
                    letterSpacing = 1.sp
                )
                Text(
                    text = "DUAL SCREEN SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF88C0D0)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOUCH SCREEN ACTIVE",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "STEREO SOUND",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEBCB8B)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 25. SNK NEO GEO Chassis
// -------------------------------------------------------------------------------------------------
@Composable
private fun NeoGeoBezelChassis(
    screenScale: Float,
    screenOffsetX: Float,
    screenOffsetY: Float,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp), clip = false)
            .testTag("neogeo_bezel_chassis"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141518)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF24272F),
                            Color(0xFF181A20),
                            Color(0xFF0E1014)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFFEBCB8B), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFEBCB8B), RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SNK",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF2E3440)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "NEO•GEO",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFECEFF4),
                        letterSpacing = 1.2.sp
                    )
                }

                Text(
                    text = "PRO-GEAR SPEC",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEBCB8B)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = screenOffsetX.dp, y = screenOffsetY.dp)
                        .scale(screenScale),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MAX 330 MEGA PRO-GEAR SPEC",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8DEE9)
                )
                Text(
                    text = "ADVANCED ENTERTAINMENT SYSTEM",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFEBCB8B)
                )
            }
        }
    }
}





