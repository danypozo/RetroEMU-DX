package com.example

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File

@Composable
internal fun RetroAppBackground(
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D14),
                        Color(0xFF05070A)
                    )
                )
            )
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val width = size.width
            val height = size.height

            // Soft atmospheric radial neon glow centered at the bottom horizon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.04f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(width / 2f, height * 0.65f),
                    radius = width.coerceAtLeast(height) * 0.45f
                )
            )

            // Perspective Grid Settings
            val horizonY = height * 0.55f
            val gridColor = primaryColor.copy(alpha = 0.16f)
            val gridStroke = 1.dp.toPx()

            // 1. Horizontal perspective grid lines (quadratic spacing)
            val numHorizontalLines = 16
            for (i in 0..numHorizontalLines) {
                val t = i.toFloat() / numHorizontalLines
                val y = horizonY + (height - horizonY) * (t * t)
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(width, y),
                    strokeWidth = gridStroke * (0.5f + t * 1.5f)
                )
            }

            // 2. Vertical perspective grid lines converging to center of the horizon
            val numVerticalLines = 18
            val centerXPx = width / 2f
            for (i in -numVerticalLines..numVerticalLines) {
                val t = i.toFloat() / numVerticalLines
                val startX = centerXPx + (t * width * 0.12f)
                val endX = centerXPx + (t * width * 1.4f)

                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(startX, horizonY),
                    end = androidx.compose.ui.geometry.Offset(endX, height),
                    strokeWidth = gridStroke * 0.7f
                )
            }
        }
    }
}

@Composable
internal fun LoopingVideoBackground(
    videoFile: File,
    modifier: Modifier = Modifier,
    enableAudio: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val mediaPlayerRef = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceRef = remember { arrayOfNulls<Surface>(1) }
    val isDisposedRef = remember { booleanArrayOf(false) }
    val vol = if (enableAudio) 1f else 0f

    fun releaseActivePlayer() {
        try {
            mediaPlayerRef[0]?.let { mp ->
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.setSurface(null) }
                runCatching { mp.release() }
            }
        } catch (_: Exception) {}
        mediaPlayerRef[0] = null
        try {
            surfaceRef[0]?.release()
        } catch (_: Exception) {}
        surfaceRef[0] = null
    }

    DisposableEffect(lifecycleOwner, videoFile.absolutePath) {
        isDisposedRef[0] = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    try {
                        mediaPlayerRef[0]?.let { if (it.isPlaying) it.pause() }
                    } catch (_: Exception) {}
                }
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    try {
                        if (!isDisposedRef[0]) {
                            mediaPlayerRef[0]?.start()
                        }
                    } catch (_: Exception) {}
                }
                androidx.lifecycle.Lifecycle.Event.ON_DESTROY -> {
                    isDisposedRef[0] = true
                    releaseActivePlayer()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            isDisposedRef[0] = true
            lifecycleOwner.lifecycle.removeObserver(observer)
            releaseActivePlayer()
        }
    }

    AndroidView(
        factory = { ctx ->
            val textureView = TextureView(ctx)
            textureView.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                    if (isDisposedRef[0]) return
                    try {
                        releaseActivePlayer()
                        val surf = Surface(surfaceTexture)
                        surfaceRef[0] = surf
                        val mp = MediaPlayer().apply {
                            setSurface(surf)
                            setDataSource(ctx, Uri.fromFile(videoFile))
                            isLooping = true
                            setVolume(vol, vol)
                            setOnVideoSizeChangedListener { _, vWidth, vHeight ->
                                if (!isDisposedRef[0] && vWidth > 0 && vHeight > 0) {
                                    adjustTextureCrop(textureView, width, height, vWidth, vHeight)
                                }
                            }
                            setOnPreparedListener { preparedMp ->
                                if (isDisposedRef[0]) {
                                    runCatching { preparedMp.release() }
                                    return@setOnPreparedListener
                                }
                                try {
                                    preparedMp.start()
                                    if (preparedMp.videoWidth > 0 && preparedMp.videoHeight > 0) {
                                        adjustTextureCrop(textureView, width, height, preparedMp.videoWidth, preparedMp.videoHeight)
                                    }
                                } catch (_: Exception) {}
                            }
                            setOnErrorListener { _, _, _ -> true }
                            prepareAsync()
                        }
                        mediaPlayerRef[0] = mp
                    } catch (e: Exception) {
                        TelemetryLogger.log("VIDEO_BG", "Error al iniciar video de fondo: ${e.message}")
                    }
                }

                override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                    try {
                        mediaPlayerRef[0]?.let { mp ->
                            if (!isDisposedRef[0] && mp.videoWidth > 0 && mp.videoHeight > 0) {
                                adjustTextureCrop(textureView, width, height, mp.videoWidth, mp.videoHeight)
                            }
                        }
                    } catch (_: Exception) {}
                }

                override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                    releaseActivePlayer()
                    return true
                }

                override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {}
            }
            textureView
        },
        update = { textureView ->
            val oldTag = textureView.tag as? String
            if (oldTag != videoFile.absolutePath) {
                textureView.tag = videoFile.absolutePath
                if (textureView.isAvailable && !isDisposedRef[0]) {
                    try {
                        releaseActivePlayer()
                        val surf = Surface(textureView.surfaceTexture)
                        surfaceRef[0] = surf
                        val mp = MediaPlayer().apply {
                            setSurface(surf)
                            setDataSource(context, Uri.fromFile(videoFile))
                            isLooping = true
                            setVolume(vol, vol)
                            setOnVideoSizeChangedListener { _, vWidth, vHeight ->
                                if (!isDisposedRef[0] && vWidth > 0 && vHeight > 0) {
                                    adjustTextureCrop(textureView, textureView.width, textureView.height, vWidth, vHeight)
                                }
                            }
                            setOnPreparedListener { preparedMp ->
                                if (isDisposedRef[0]) {
                                    runCatching { preparedMp.release() }
                                    return@setOnPreparedListener
                                }
                                try {
                                    preparedMp.start()
                                    if (preparedMp.videoWidth > 0 && preparedMp.videoHeight > 0) {
                                        adjustTextureCrop(textureView, textureView.width, textureView.height, preparedMp.videoWidth, preparedMp.videoHeight)
                                    }
                                } catch (_: Exception) {}
                            }
                            setOnErrorListener { _, _, _ -> true }
                            prepareAsync()
                        }
                        mediaPlayerRef[0] = mp
                    } catch (e: Exception) {
                        TelemetryLogger.log("VIDEO_BG", "Error actualizando video de fondo: ${e.message}")
                    }
                }
            }
        },
        modifier = modifier
    )
}

private fun adjustTextureCrop(textureView: TextureView, viewWidth: Int, viewHeight: Int, videoWidth: Int, videoHeight: Int) {
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
    val sx = viewWidth.toFloat() / videoWidth.toFloat()
    val sy = viewHeight.toFloat() / videoHeight.toFloat()
    val scale = maxOf(sx, sy)
    val scaledWidth = videoWidth * scale
    val scaledHeight = videoHeight * scale
    val matrix = Matrix()
    matrix.setScale(scaledWidth / viewWidth, scaledHeight / viewHeight, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}

@Composable
internal fun ScrapingTaskRow(
    title: String,
    status: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = when (status) {
                    "IN_PROGRESS" -> Color(0xFF88C0D0)
                    "SUCCESS" -> Color(0xFFA3BE8C)
                    "FAILED" -> Color(0xFFBF616A)
                    "SKIPPED" -> Color(0xFFEBCB8B)
                    else -> Color(0xFF4C566A)
                },
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = if (status == "IN_PROGRESS") FontWeight.Bold else FontWeight.Medium,
                color = when (status) {
                    "IN_PROGRESS" -> Color.White
                    "SUCCESS" -> Color(0xFFECEFF4)
                    "FAILED" -> Color(0xFFD8DEE9).copy(alpha = 0.8f)
                    "SKIPPED" -> Color(0xFFEBCB8B).copy(alpha = 0.9f)
                    else -> Color(0xFF4C566A)
                }
            )
        }

        when (status) {
            "IN_PROGRESS" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        color = Color(0xFF88C0D0),
                        strokeWidth = 1.8.dp
                    )
                    Text("Procesando...", fontSize = 10.sp, color = Color(0xFF88C0D0), fontWeight = FontWeight.Bold)
                }
            }
            "SUCCESS" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFA3BE8C).copy(alpha = 0.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Completado",
                            tint = Color(0xFFA3BE8C),
                            modifier = Modifier.size(12.dp).padding(1.dp)
                        )
                    }
                    Text("✓ Sí", fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFA3BE8C))
                }
            }
            "FAILED" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFBF616A).copy(alpha = 0.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "No encontrado",
                            tint = Color(0xFFBF616A),
                            modifier = Modifier.size(12.dp).padding(1.dp)
                        )
                    }
                    Text("✕ No", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBF616A))
                }
            }
            "SKIPPED" -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFEBCB8B).copy(alpha = 0.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Saltado",
                            tint = Color(0xFFEBCB8B),
                            modifier = Modifier.size(12.dp).padding(1.dp)
                        )
                    }
                    Text("Saltado", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEBCB8B))
                }
            }
            else -> {
                Text("En espera", fontSize = 10.sp, color = Color(0xFF4C566A))
            }
        }
    }
}

// -------------------------------------------------------------
// ADVANCED ROM SEARCH UTILITIES (FUZZY & SIMILARITY MATCHING)
// -------------------------------------------------------------
fun matchesSearchQuery(rom: RomItem, query: String, cleanRomTitles: Boolean): Boolean {
    val q = query.trim()
    if (q.isBlank()) return true

    fun normalize(text: String): String {
        if (text.isBlank()) return ""
        val temp = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        val noAccents = temp.replace(Regex("\\p{M}"), "")
        val spaced = noAccents.replace(Regex("[^a-zA-Z0-9]+"), " ")
        return spaced.lowercase().trim().replace(Regex("\\s+"), " ")
    }

    val normQuery = normalize(q)
    if (normQuery.isBlank()) return true

    val rawFileName = normalize(rom.fileName)
    val internalTitle = normalize(rom.internalTitle)
    val cleanedTitle = normalize(BoxartManager.cleanTitle(rom.internalTitle.ifBlank { rom.fileName }, cleanRomTitles))

    // 1. Direct or Substring Match
    if (rawFileName.contains(normQuery) || internalTitle.contains(normQuery) || cleanedTitle.contains(normQuery)) {
        return true
    }

    // 2. Token / Word Based Similarity
    val queryTokens = normQuery.split(" ").filter { it.isNotBlank() }
    val candidateTokens = (rawFileName.split(" ") + internalTitle.split(" ") + cleanedTitle.split(" "))
        .filter { it.isNotBlank() }
        .distinct()

    val allTokensMatch = queryTokens.all { qToken ->
        candidateTokens.any { cToken ->
            cToken.contains(qToken) || qToken.contains(cToken) ||
                (qToken.length >= 4 && cToken.length >= 4 && levenshteinDistance(qToken, cToken) <= 1)
        }
    }
    if (allTokensMatch) return true

    // 3. Spaced Digits Check (e.g. "sonic2" -> "sonic 2")
    val queryWithSpacedNumbers = normQuery
        .replace(Regex("([a-zA-Z])([0-9])"), "$1 $2")
        .replace(Regex("([0-9])([a-zA-Z])"), "$1 $2")

    if (queryWithSpacedNumbers != normQuery) {
        val spacedTokens = queryWithSpacedNumbers.split(" ").filter { it.isNotBlank() }
        val spacedTokensMatch = spacedTokens.all { qToken ->
            candidateTokens.any { cToken ->
                cToken.contains(qToken) || qToken.contains(cToken) ||
                    (qToken.length >= 4 && cToken.length >= 4 && levenshteinDistance(qToken, cToken) <= 1)
            }
        }
        if (spacedTokensMatch) return true
    }

    return false
}

private fun levenshteinDistance(s1: String, s2: String): Int {
    if (s1 == s2) return 0
    if (s1.isEmpty()) return s2.length
    if (s2.isEmpty()) return s1.length

    val dp = IntArray(s2.length + 1) { it }
    for (i in 1..s1.length) {
        var prev = i
        for (j in 1..s2.length) {
            val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
            val current = minOf(dp[j] + 1, prev + 1, dp[j - 1] + cost)
            dp[j - 1] = prev
            prev = current
        }
        dp[s2.length] = prev
    }
    return dp[s2.length]
}
