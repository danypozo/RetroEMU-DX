package com.example

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StartupSplashScreen(
    state: EmulatorState,
    onDismiss: () -> Unit = {},
    onToggleContinuePreloadInBackground: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp > configuration.screenHeightDp

    val animatedProgress by animateFloatAsState(
        targetValue = state.startupProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "StartupProgressBar"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "StartupSpin")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "SpinAngle"
    )

    val rawMsg = state.startupStatusMessage.ifBlank { "Iniciando sistema..." }
    // Strip redundant "Fase 1/2:" / "Fase 2/2:" prefix because PhaseBadge already displays the phase once
    val cleanedMsg = rawMsg.replace(Regex("^\\s*Fase\\s+\\d+/\\d+\\s*[:·-]\\s*", RegexOption.IGNORE_CASE), "").trim()
        .ifBlank { rawMsg }
    val actionPhrase = cleanedMsg
    val systemNameParsed = state.startupCurrentSystem.trim()
    val systemProgressParsed = if (state.startupSystemTotal > 0 && state.startupSystemIndex > 0) {
        "${state.startupSystemIndex}/${state.startupSystemTotal}"
    } else ""
    val detailsText = state.startupDetailsMessage.ifEmpty { "Analizando metadatos..." }

    val canEnterLibrary = state.isStartupPhase1Complete || !state.isAppInitializing
    val isPhase2Running = state.isStartupPhase1Complete && state.isBackgroundLibraryPreloadActive
    val isSpinning = state.isAppInitializing && !state.isStartupPreloadStoppedOnDemand && animatedProgress < 0.999f

    val (phaseLabel, phaseColor) = when {
        state.isStartupPreloadStoppedOnDemand -> "CARGA A DEMANDA ACTIVADA" to Color(0xFFD08770)
        !state.isStartupPhase1Complete && state.isAppInitializing -> "FASE 1/2 · CARGANDO GAMELISTS" to Color(0xFF88C0D0)
        isPhase2Running -> "FASE 2/2 · PRECARGANDO BIBLIOTECA" to Color(0xFFEBCB8B)
        else -> "BIBLIOTECA LISTA" to Color(0xFFA3BE8C)
    }

    @Composable
    fun PhaseBadge(compact: Boolean = false) {
        Surface(
            color = phaseColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.65f))
        ) {
            Text(
                text = phaseLabel,
                fontSize = if (compact) 9.5.sp else 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = phaseColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }

    @Composable
    fun BackgroundModeSwitchCard(compact: Boolean = false) {
        Surface(
            color = Color(0xFF1E232E),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                if (state.continuePreloadInBackground) Color(0xFF5E81AC).copy(alpha = 0.7f)
                else Color(0xFFD08770).copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleContinuePreloadInBackground(!state.continuePreloadInBackground) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = if (state.continuePreloadInBackground) {
                            "Precarga en 2.º plano"
                        } else {
                            "Cargar solo a demanda"
                        },
                        fontSize = if (compact) 11.5.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.continuePreloadInBackground) {
                            "Sigue escaneando al entrar."
                        } else {
                            "Cada sistema carga al abrirlo."
                        },
                        fontSize = if (compact) 9.5.sp else 10.sp,
                        lineHeight = 12.sp,
                        color = Color(0xFFD8DEE9).copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = state.continuePreloadInBackground,
                    onCheckedChange = onToggleContinuePreloadInBackground,
                    modifier = Modifier.testTag("startup_background_preload_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFECEFF4),
                        checkedTrackColor = Color(0xFF5E81AC),
                        uncheckedThumbColor = Color(0xFFECEFF4),
                        uncheckedTrackColor = Color(0xFF4C566A)
                    )
                )
            }
        }
    }

    @Composable
    fun EnterLibraryActionArea(compact: Boolean = false) {
        if (canEnterLibrary) {
            val btnLabel = when {
                isPhase2Running && state.continuePreloadInBackground -> "Entrar a la Biblioteca (seguir en 2.º plano)"
                state.isStartupPreloadStoppedOnDemand -> "Entrar a la Biblioteca (a demanda)"
                else -> "Entrar a la Biblioteca"
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("enter_library_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5E81AC),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Entrar a la Biblioteca",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = btnLabel,
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    tint = Color(0xFF88C0D0),
                    modifier = Modifier
                        .size(13.dp)
                        .rotate(rotationAngle)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Preparando entrada a la biblioteca...",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFD8DEE9).copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("startup_splash_screen")
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF161922),
                        Color(0xFF0F1117),
                        Color(0xFF090A0D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    modifier = Modifier
                        .weight(0.88f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141822)),
                    border = BorderStroke(1.dp, Color(0xFF252F48))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GamelistLaserScanAnimation(
                            isFinished = !isSpinning,
                            isLandscape = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "RETRO EMULATOR",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            color = Color(0xFFECEFF4),
                            fontFamily = FontFamily.SansSerif,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "FRONTEND & EMULADOR MULTI-SISTEMA",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFF81A1C1),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "v${com.aistudio.sega32x.emulator.BuildConfig.VERSION_NAME} • ${RetroSystemRegistry.systems.size} SISTEMAS",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = Color(0xFF636E85),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1.12f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181B22)),
                    border = BorderStroke(1.dp, Color(0xFF2B313E))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isSpinning) {
                                        Icon(
                                            imageVector = Icons.Default.Sync,
                                            contentDescription = "Sincronizando",
                                            tint = Color(0xFF88C0D0),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .rotate(rotationAngle)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Storage,
                                            contentDescription = "Sistema",
                                            tint = Color(0xFFA3BE8C),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Progreso de Arranque",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE5E9F0),
                                        softWrap = true
                                    )
                                }

                                Text(
                                    text = "${(animatedProgress * 100).toInt()}%",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF88C0D0),
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            PhaseBadge(compact = true)

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = phaseColor,
                                trackColor = Color(0xFF262C38)
                            )

                            Text(
                                text = actionPhrase,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF88C0D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (systemNameParsed.isNotBlank() || systemProgressParsed.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (systemNameParsed.isNotBlank()) "🕹️ $systemNameParsed" else "📊 Sistemas",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFECEFF4),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (systemProgressParsed.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = systemProgressParsed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFEBCB8B),
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (state.startupTotalGamesFound > 0) {
                                    "🎮 ${state.startupTotalGamesFound} juegos · $detailsText"
                                } else {
                                    "🎮 $detailsText"
                                },
                                fontSize = 10.5.sp,
                                color = Color(0xFFA3BE8C),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                            BackgroundModeSwitchCard(compact = true)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        EnterLibraryActionArea(compact = true)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GamelistLaserScanAnimation(
                    isFinished = !isSpinning,
                    isLandscape = false
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "RETRO EMULATOR",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.5.sp,
                    color = Color(0xFFECEFF4),
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "v${com.aistudio.sega32x.emulator.BuildConfig.VERSION_NAME} • ${RetroSystemRegistry.systems.size} SISTEMAS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = Color(0xFF81A1C1),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF181B22)),
                    border = BorderStroke(1.dp, Color(0xFF2B313E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isSpinning) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = "Sincronizando",
                                        tint = Color(0xFF88C0D0),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .rotate(rotationAngle)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Storage,
                                        contentDescription = "Sistema",
                                        tint = Color(0xFFA3BE8C),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Progreso de Arranque",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE5E9F0)
                                )
                            }

                            Text(
                                text = "${(animatedProgress * 100).toInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF88C0D0),
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        PhaseBadge(compact = false)

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = phaseColor,
                            trackColor = Color(0xFF262C38)
                        )

                        Text(
                            text = actionPhrase,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF88C0D0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (systemNameParsed.isNotBlank() || systemProgressParsed.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (systemNameParsed.isNotBlank()) "🕹️ $systemNameParsed" else "📊 Sistemas",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFECEFF4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (systemProgressParsed.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = systemProgressParsed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEBCB8B),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (state.startupTotalGamesFound > 0) {
                                "🎮 ${state.startupTotalGamesFound} juegos · $detailsText"
                            } else {
                                "🎮 $detailsText"
                            },
                            fontSize = 11.sp,
                            color = Color(0xFFA3BE8C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )

                        BackgroundModeSwitchCard(compact = true)

                        EnterLibraryActionArea(compact = true)
                    }
                }
            }
        }
    }
}
