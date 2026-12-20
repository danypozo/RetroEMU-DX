package com.example

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ControlsAlignmentGridOverlay(
    gridSpacingDp: Float = 16f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val stepPx = with(density) { gridSpacingDp.dp.toPx() }
        if (stepPx < 4f) return@Canvas

        val centerX = width / 2f

        val notebookLineColor = Color(0x4D88C0D0)
        val centerAxisColor = Color(0xFF88C0D0)
        val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

        // 1. Clean vertical notebook lines symmetrically positioned outward from centerX
        var xOffset = stepPx
        while (centerX - xOffset > 0f) {
            val leftX = centerX - xOffset
            val rightX = centerX + xOffset
            drawLine(
                color = notebookLineColor,
                start = Offset(leftX, 0f),
                end = Offset(leftX, height),
                strokeWidth = 1f
            )
            drawLine(
                color = notebookLineColor,
                start = Offset(rightX, 0f),
                end = Offset(rightX, height),
                strokeWidth = 1f
            )
            xOffset += stepPx
        }

        // 2. Clean horizontal notebook lines from top to bottom at uniform 16dp intervals
        var yPos = stepPx
        while (yPos < height) {
            drawLine(
                color = notebookLineColor,
                start = Offset(0f, yPos),
                end = Offset(width, yPos),
                strokeWidth = 1f
            )
            yPos += stepPx
        }

        // 3. Single Central Vertical Symmetry Axis (Eje Central de Simetría)
        drawLine(
            color = centerAxisColor,
            start = Offset(centerX, 0f),
            end = Offset(centerX, height),
            strokeWidth = 2.5f,
            pathEffect = dashedEffect
        )
    }
}

// -------------------------------------------------------------
// EDIT CONTROLS OVERLAY TOOLBAR
// -------------------------------------------------------------
@Composable
fun EditControlsOverlayToolbar(
    systemTag: String,
    isCollapsed: Boolean = false,
    onToggleCollapse: () -> Unit = {},
    selectedCount: Int = 0,
    onClearSelection: () -> Unit = {},
    showGrid: Boolean,
    onToggleGrid: () -> Unit,
    enableSnap: Boolean,
    onToggleSnap: () -> Unit,
    syncGroup: Boolean = true,
    onToggleSyncGroup: () -> Unit = {},
    onSave: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val group = remember(systemTag) { ControlsLayoutManager.getControlStyleGroup(systemTag) }
    val config = LocalConfiguration.current
    val isLandscapeBar = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp > config.screenHeightDp

    if (isCollapsed) {
        // Ultra-compact NDS-style arrow pill at top center so controls underneath are 100% unobstructed
        Surface(
            modifier = modifier
                .padding(top = 2.dp)
                .shadow(10.dp, RoundedCornerShape(50)),
            shape = RoundedCornerShape(50),
            color = Color(0xE62E3440),
            border = BorderStroke(
                1.2.dp,
                if (selectedCount > 0) Color(0xFFFFEA00) else Color(0xFF88C0D0)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onToggleCollapse() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("btn_expand_edit_toolbar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Mostrar barra de ajuste de controles",
                        tint = Color(0xFFEBCB8B),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Editar",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4)
                    )
                }

                if (selectedCount > 0) {
                    Surface(
                        onClick = onClearSelection,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFEA00),
                        modifier = Modifier.testTag("btn_collapsed_clear_selection")
                    ) {
                        Text(
                            text = "$selectedCount sel. ✕",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E222A),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFA3BE8C))
                        .clickable { onSave() }
                        .testTag("btn_collapsed_save_controls"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Guardar posición de controles",
                        tint = Color(0xFF2E3440),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4C566A))
                        .clickable { onClose() }
                        .testTag("btn_collapsed_close_controls"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar editor de controles",
                        tint = Color(0xFFECEFF4),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .widthIn(max = if (isLandscapeBar) 470.dp else 380.dp)
            .shadow(14.dp, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xEB2E3440),
        border = BorderStroke(
            1.2.dp,
            if (selectedCount > 0) Color(0xFFFFEA00) else Color(0xFF88C0D0)
        )
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isLandscapeBar) 10.dp else 12.dp,
                vertical = if (isLandscapeBar) 6.dp else 8.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isLandscapeBar) 5.dp else 6.dp)
        ) {
            // Compact Header with NDS-style Collapse Arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Gamepad, contentDescription = null, tint = Color(0xFF88C0D0), modifier = Modifier.size(15.dp))
                    Text(
                        text = "Ajustar Controles",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color(0xFFECEFF4),
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF3B4252),
                        border = BorderStroke(0.8.dp, Color(0xFF88C0D0).copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${group.badge} ${group.displayName}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD8DEE9),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (selectedCount > 0) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        onClick = onClearSelection,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFEA00),
                        modifier = Modifier.testTag("btn_clear_control_selection")
                    ) {
                        Text(
                            text = "$selectedCount sel. ✕",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E222A),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // NDS-style Up Arrow Button to collapse/hide the toolbar
                Surface(
                    onClick = onToggleCollapse,
                    shape = CircleShape,
                    color = Color(0xFF3B4252),
                    border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("btn_collapse_edit_toolbar")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Ocultar barra de edición",
                            tint = Color(0xFFEBCB8B),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = if (selectedCount > 1) {
                    "Arrastra cualquier botón amarillo para mover los $selectedCount juntos."
                } else {
                    "Mantén pulsado varios botones (amarillo) para moverlos juntos."
                },
                fontSize = 9.5.sp,
                color = if (selectedCount > 0) Color(0xFFFFEA00) else Color(0xFFD8DEE9),
                fontWeight = if (selectedCount > 0) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            // Grid, Magnetic Snap & Group Sync Options Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Toggle Grid Button
                Surface(
                    onClick = onToggleGrid,
                    shape = RoundedCornerShape(8.dp),
                    color = if (showGrid) Color(0xFF3B4252) else Color(0xFF2E3440),
                    border = BorderStroke(1.dp, if (showGrid) Color(0xFF88C0D0) else Color(0xFF4C566A)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                            contentDescription = null,
                            tint = if (showGrid) Color(0xFF88C0D0) else Color(0xFF7E889B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (showGrid) "Cuadrícula ON" else "Cuadrícula OFF",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showGrid) Color(0xFFECEFF4) else Color(0xFF7E889B),
                            maxLines = 1
                        )
                    }
                }

                // Toggle Snap Button
                Surface(
                    onClick = onToggleSnap,
                    shape = RoundedCornerShape(8.dp),
                    color = if (enableSnap) Color(0xFF3B4252) else Color(0xFF2E3440),
                    border = BorderStroke(1.dp, if (enableSnap) Color(0xFFA3BE8C) else Color(0xFF4C566A)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Straighten,
                            contentDescription = null,
                            tint = if (enableSnap) Color(0xFFA3BE8C) else Color(0xFF7E889B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (enableSnap) "Ajuste ON" else "Ajuste OFF",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (enableSnap) Color(0xFFA3BE8C) else Color(0xFF7E889B),
                            maxLines = 1
                        )
                    }
                }

                // Toggle Group Sync
                Surface(
                    onClick = onToggleSyncGroup,
                    shape = RoundedCornerShape(8.dp),
                    color = if (syncGroup) Color(0xFF434C5E) else Color(0xFF2E3440),
                    border = BorderStroke(1.dp, if (syncGroup) Color(0xFFB48EAD) else Color(0xFF4C566A)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (syncGroup) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = null,
                            tint = if (syncGroup) Color(0xFFB48EAD) else Color(0xFF7E889B),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (syncGroup) "Grupo" else "Individual",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (syncGroup) Color(0xFFECEFF4) else Color(0xFF7E889B),
                            maxLines = 1
                        )
                    }
                }
            }

            // Save, Reset, Close buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C), contentColor = Color(0xFF2E3440)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(31.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Guardar", fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }

                OutlinedButton(
                    onClick = onReset,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEBCB8B)),
                    border = BorderStroke(1.dp, Color(0xFFEBCB8B)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(31.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restablecer", fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C566A), contentColor = Color(0xFFECEFF4)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(31.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Cerrar", fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                }
            }
        }
    }
}
