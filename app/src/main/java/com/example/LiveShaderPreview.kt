package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun LiveShaderPreview(
    selectedFilter: DisplayFilterMode,
    selectedPaletteIndex: Int = 0,
    selectedPaletteName: String = "Game Boy LCD Original",
    isLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    var animTick by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(50L)
            animTick++
        }
    }

    val paletteColors = remember(selectedPaletteIndex) {
        getDmgPaletteColors(selectedPaletteIndex)
    }

    val previewBitmap = remember(selectedFilter, selectedPaletteIndex, animTick / 2L) {
        generateShaderPreviewBitmap(selectedFilter, selectedPaletteIndex, animTick)
    }

    val filterQuality = if (selectedFilter == DisplayFilterMode.BILINEAR_SMOOTH) {
        FilterQuality.Medium
    } else {
        FilterQuality.None
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = androidx.compose.ui.graphics.Color(0xFF1E222A),
        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFF88C0D0).copy(alpha = 0.45f)),
        tonalElevation = 4.dp
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(86.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(androidx.compose.ui.graphics.Color.Black)
                        .border(1.dp, androidx.compose.ui.graphics.Color(0xFF4C566A), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Previsualización Live Shader: ${selectedFilter.displayName}",
                        contentScale = ContentScale.FillBounds,
                        filterQuality = filterQuality,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎬 Previsualización Fija en Vivo (Shaders y Paletas)",
                            color = androidx.compose.ui.graphics.Color(0xFF88C0D0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PaletteSwatchesRow(paletteColors)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreviewBadge(
                            label = "Filtro: ${selectedFilter.displayName}",
                            accentColor = androidx.compose.ui.graphics.Color(0xFF88C0D0),
                            modifier = Modifier.weight(1f)
                        )
                        PreviewBadge(
                            label = "Paleta: $selectedPaletteName",
                            accentColor = androidx.compose.ui.graphics.Color(0xFFA3BE8C),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎬 Previsualización en Vivo (Shaders y Paletas)",
                        color = androidx.compose.ui.graphics.Color(0xFF88C0D0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    PaletteSwatchesRow(paletteColors)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(androidx.compose.ui.graphics.Color.Black)
                        .border(1.dp, androidx.compose.ui.graphics.Color(0xFF4C566A), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Previsualización Live Shader: ${selectedFilter.displayName}",
                        contentScale = ContentScale.FillBounds,
                        filterQuality = filterQuality,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewBadge(
                        label = "📺 ${selectedFilter.displayName}",
                        accentColor = androidx.compose.ui.graphics.Color(0xFF88C0D0),
                        modifier = Modifier.weight(1f)
                    )
                    PreviewBadge(
                        label = "🎨 $selectedPaletteName",
                        accentColor = androidx.compose.ui.graphics.Color(0xFFA3BE8C),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatchesRow(colors: IntArray) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colors.forEach { argb ->
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Color(argb))
                    .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.5f), CircleShape)
            )
        }
    }
}

@Composable
private fun PreviewBadge(
    label: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = androidx.compose.ui.graphics.Color(0xFF282C37),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            color = androidx.compose.ui.graphics.Color(0xFFECEFF4),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun getDmgPaletteColors(paletteIndex: Int): IntArray {
    return when (paletteIndex) {
        0 -> intArrayOf(
            Color.rgb(155, 188, 15),
            Color.rgb(139, 172, 15),
            Color.rgb(48, 98, 48),
            Color.rgb(15, 56, 15)
        ) // Game Boy LCD Original (Verde DMG)
        1 -> intArrayOf(
            Color.rgb(224, 248, 208),
            Color.rgb(136, 192, 112),
            Color.rgb(52, 104, 86),
            Color.rgb(8, 24, 32)
        ) // Verde BGB Clásico
        2 -> intArrayOf(
            Color.rgb(232, 232, 232),
            Color.rgb(160, 160, 160),
            Color.rgb(88, 88, 88),
            Color.rgb(24, 24, 24)
        ) // Pocket Grayscale (Gris)
        3 -> intArrayOf(
            Color.rgb(244, 226, 198),
            Color.rgb(206, 166, 118),
            Color.rgb(138, 92, 54),
            Color.rgb(56, 32, 16)
        ) // Warm Sepia (Sepia)
        4 -> intArrayOf(
            Color.rgb(188, 244, 238),
            Color.rgb(100, 204, 196),
            Color.rgb(36, 128, 128),
            Color.rgb(10, 48, 56)
        ) // Game Boy Light (Teal)
        5 -> intArrayOf(
            Color.rgb(42, 18, 68),
            Color.rgb(255, 42, 133),
            Color.rgb(0, 240, 255),
            Color.rgb(250, 240, 100)
        ) // Cyberpunk Neon
        else -> intArrayOf(
            Color.rgb(155, 188, 15),
            Color.rgb(139, 172, 15),
            Color.rgb(48, 98, 48),
            Color.rgb(15, 56, 15)
        )
    }
}

private fun generateShaderPreviewBitmap(
    filter: DisplayFilterMode,
    paletteIndex: Int,
    animTick: Long
): Bitmap {
    val w = 360
    val h = 140
    val midX = w / 2
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val p = Paint().apply { isAntiAlias = false }

    val dmgPalette = getDmgPaletteColors(paletteIndex)

    // =========================================================================
    // MITAD IZQUIERDA: ESCENA 16-BIT RGB (MUESTRA SHADERS MULTI-SISTEMA)
    // =========================================================================
    canvas.save()
    canvas.clipRect(0, 0, midX, h)

    val rgbSky = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[0] else Color.rgb(24, 34, 68)
    val rgbHills = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[1] else Color.rgb(42, 115, 178)
    val rgbGround = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[2] else Color.rgb(46, 168, 92)
    val rgbGroundDark = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[3] else Color.rgb(28, 112, 58)
    val rgbHero = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[3] else Color.rgb(244, 67, 54)
    val rgbAccent = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[2] else Color.rgb(255, 214, 0)

    p.color = rgbSky
    canvas.drawRect(0f, 0f, midX.toFloat(), h.toFloat(), p)

    // Estrellas / nubes pixeladas
    p.color = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[2] else Color.rgb(200, 225, 255)
    canvas.drawRect(24f, 22f, 48f, 30f, p)
    canvas.drawRect(30f, 18f, 42f, 22f, p)
    canvas.drawRect(110f, 28f, 138f, 36f, p)

    // Colinas 16-bit
    val leftHills = Path().apply {
        moveTo(0f, 102f)
        lineTo(45f, 64f)
        lineTo(95f, 102f)
        lineTo(140f, 68f)
        lineTo(midX.toFloat(), 102f)
        close()
    }
    p.color = rgbHills
    canvas.drawPath(leftHills, p)

    // Suelo con patrón de bloques retro
    p.color = rgbGround
    canvas.drawRect(0f, 102f, midX.toFloat(), h.toFloat(), p)
    p.color = rgbGroundDark
    for (bx in 0 until midX step 16) {
        canvas.drawRect(bx.toFloat(), 108f, (bx + 12).toFloat(), 116f, p)
        canvas.drawRect((bx + 6).toFloat(), 122f, (bx + 18).toFloat(), 130f, p)
    }

    // Bloques flotantes y monedas animadas
    val bounceY = (Math.sin(animTick * 0.25).toFloat() * 4f)
    p.color = if (filter == DisplayFilterMode.DMG_GHOSTING) dmgPalette[2] else Color.rgb(216, 122, 40)
    canvas.drawRect(68f, 52f, 84f, 68f, p)
    canvas.drawRect(86f, 52f, 102f, 68f, p)
    p.color = rgbAccent
    canvas.drawCircle(124f, 56f + bounceY, 6f, p)
    canvas.drawCircle(144f, 48f - bounceY, 6f, p)

    // Héroe animado izquierda
    val heroLeftX = 16f + ((animTick * 3) % (midX - 42))
    val heroLeftY = 82f - if ((animTick % 8) < 4) 8f else 0f
    if (filter == DisplayFilterMode.DMG_GHOSTING) {
        p.color = Color.argb(95, Color.red(dmgPalette[3]), Color.green(dmgPalette[3]), Color.blue(dmgPalette[3]))
        canvas.drawRect((heroLeftX - 7f).coerceAtLeast(4f), heroLeftY, heroLeftX + 9f, heroLeftY + 20f, p)
    }
    p.color = rgbHero
    canvas.drawRect(heroLeftX, heroLeftY, heroLeftX + 16f, heroLeftY + 20f, p)
    p.color = rgbAccent
    canvas.drawRect(heroLeftX + 3f, heroLeftY + 4f, heroLeftX + 13f, heroLeftY + 9f, p)

    // Etiqueta superior izquierda
    p.color = Color.argb(175, 0, 0, 0)
    canvas.drawRect(4f, 4f, 76f, 18f, p)
    p.color = Color.WHITE
    p.textSize = 9.5f
    p.isFakeBoldText = true
    canvas.drawText("16-BIT RGB", 9f, 14f, p)

    canvas.restore()

    // =========================================================================
    // MITAD DERECHA: ESCENA GAME BOY DMG (MUESTRA LA PALETA SELECCIONADA)
    // =========================================================================
    canvas.save()
    canvas.clipRect(midX, 0, w, h)

    p.color = dmgPalette[0]
    canvas.drawRect(midX.toFloat(), 0f, w.toFloat(), h.toFloat(), p)

    // Nubes DMG
    p.color = dmgPalette[1]
    canvas.drawRect(midX + 22f, 24f, midX + 50f, 32f, p)
    canvas.drawRect(midX + 108f, 20f, midX + 140f, 28f, p)

    // Colinas DMG
    val rightHills = Path().apply {
        moveTo(midX.toFloat(), 102f)
        lineTo(midX + 42f, 66f)
        lineTo(midX + 90f, 102f)
        lineTo(midX + 138f, 62f)
        lineTo(w.toFloat(), 102f)
        close()
    }
    p.color = dmgPalette[1]
    canvas.drawPath(rightHills, p)

    // Suelo DMG
    p.color = dmgPalette[2]
    canvas.drawRect(midX.toFloat(), 102f, w.toFloat(), h.toFloat(), p)
    p.color = dmgPalette[3]
    for (bx in midX until w step 16) {
        canvas.drawRect(bx.toFloat(), 108f, (bx + 12).toFloat(), 116f, p)
        canvas.drawRect((bx + 6).toFloat(), 122f, (bx + 18).toFloat(), 130f, p)
    }

    // Bloques y monedas DMG
    p.color = dmgPalette[2]
    canvas.drawRect(midX + 64f, 52f, midX + 80f, 68f, p)
    p.color = dmgPalette[3]
    canvas.drawCircle(midX + 112f, 56f + bounceY, 6f, p)
    canvas.drawCircle(midX + 134f, 48f - bounceY, 6f, p)

    // Héroe animado derecha (DMG)
    val heroRightX = midX + 16f + ((animTick * 3) % (midX - 42))
    val heroRightY = 82f - if ((animTick % 8) < 4) 8f else 0f
    if (filter == DisplayFilterMode.DMG_GHOSTING) {
        p.color = Color.argb(110, Color.red(dmgPalette[3]), Color.green(dmgPalette[3]), Color.blue(dmgPalette[3]))
        canvas.drawRect((heroRightX - 7f).coerceAtLeast(midX + 4f), heroRightY, heroRightX + 9f, heroRightY + 20f, p)
    }
    p.color = dmgPalette[3]
    canvas.drawRect(heroRightX, heroRightY, heroRightX + 16f, heroRightY + 20f, p)
    p.color = dmgPalette[0]
    canvas.drawRect(heroRightX + 3f, heroRightY + 4f, heroRightX + 13f, heroRightY + 9f, p)

    // Etiqueta superior derecha
    p.color = Color.argb(175, 0, 0, 0)
    canvas.drawRect(midX + 4f, 4f, midX + 82f, 18f, p)
    p.color = Color.WHITE
    p.textSize = 9.5f
    p.isFakeBoldText = true
    canvas.drawText("PALETA DMG", midX + 9f, 14f, p)

    canvas.restore()

    // Línea divisoria central entre 16-Bit RGB y Paleta DMG
    p.color = Color.argb(200, 136, 192, 208)
    p.strokeWidth = 2f
    canvas.drawLine(midX.toFloat(), 0f, midX.toFloat(), h.toFloat(), p)

    // =========================================================================
    // APLICAR EFECTO DE FILTRO / SHADER SOBRE TODA LA PANTALLA
    // =========================================================================
    when (filter) {
        DisplayFilterMode.CRT_SCANLINES -> {
            p.color = Color.argb(105, 0, 0, 0)
            p.strokeWidth = 1f
            for (y in 0 until h step 3) {
                canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
            }
        }
        DisplayFilterMode.CRT_CURVED -> {
            p.color = Color.argb(120, 0, 0, 0)
            p.strokeWidth = 1.4f
            for (y in 0 until h step 3) {
                canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
            }
            val borderP = Paint().apply {
                color = Color.argb(180, 0, 0, 0)
                style = Paint.Style.STROKE
                strokeWidth = 12f
                isAntiAlias = true
            }
            canvas.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 22f, 22f, borderP)
        }
        DisplayFilterMode.LCD_GRID -> {
            p.color = Color.argb(65, 0, 0, 0)
            p.strokeWidth = 1f
            for (x in 0 until w step 3) {
                canvas.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), p)
            }
            for (y in 0 until h step 3) {
                canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
            }
        }
        DisplayFilterMode.DMG_GHOSTING -> {
            p.color = Color.argb(35, Color.red(dmgPalette[1]), Color.green(dmgPalette[1]), Color.blue(dmgPalette[1]))
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        }
        DisplayFilterMode.BILINEAR_SMOOTH -> {
            p.color = Color.argb(28, 255, 255, 255)
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        }
        DisplayFilterMode.CRISP_PIXEL -> {
            // Píxel nítido original sin máscara adicional
        }
    }

    return bmp
}
