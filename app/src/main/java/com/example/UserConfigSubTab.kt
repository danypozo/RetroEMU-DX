package com.example

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Subpestaña "💾 Carpeta de Usuario" en Ajustes -> Rutas.
 * Permite configurar una ruta persistente (por defecto /storage/emulated/0/RetroEMU)
 * para almacenar en archivos separados:
 * 1. favorites.json (Juegos favoritos)
 * 2. key_mappings.json (Mapeos físicos y Bluetooth de mandos)
 * 3. controls_layout.json (Posiciones de controles táctiles y overlays)
 *
 * Estos archivos no se borran al desinstalar la aplicación y pueden ser compartidos
 * o cargados en cualquier dispositivo.
 */
@Composable
fun UserConfigSubTab(
    state: EmulatorState,
    userConfigFolderPickerLauncher: ManagedActivityResultLauncher<Uri?, Uri?>,
    onSelectUserConfigFolder: (Uri?) -> Unit,
    onExportUserConfigFavorites: ((Boolean, String) -> Unit) -> Unit,
    onImportUserConfigFavorites: ((Boolean, String) -> Unit) -> Unit,
    onExportUserConfigKeyMappings: ((Boolean, String) -> Unit) -> Unit,
    onImportUserConfigKeyMappings: ((Boolean, String) -> Unit) -> Unit,
    onExportUserConfigControlsLayout: ((Boolean, String) -> Unit) -> Unit,
    onImportUserConfigControlsLayout: ((Boolean, String) -> Unit) -> Unit,
    onExportUserConfigRetroAchievements: ((Boolean, String) -> Unit) -> Unit,
    onImportUserConfigRetroAchievements: ((Boolean, String) -> Unit) -> Unit,
    onExportAllUserConfig: ((Boolean, String) -> Unit) -> Unit,
    onImportAllUserConfig: ((Boolean, String) -> Unit) -> Unit,
    getUserConfigStatus: () -> UserConfigManager.UserConfigFolderStatus,
    onCreateUserConfigShareIntent: () -> Intent?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vm: GameBoyViewModel = viewModel()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var confirmDialogState by remember { mutableStateOf<UserConfigConfirmState?>(null) }

    // Evaluamos el estado de los archivos cada vez que cambia la carpeta o se ejecuta una acción
    val folderStatus = remember(refreshTrigger, state.selectedUserConfigFolderUri) {
        getUserConfigStatus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // =====================================================================
        // TARJETA INFORMATIVA / EXPLICACIÓN
        // =====================================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2E3440)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF88C0D0).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("user_config_info_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF88C0D0),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Almacenamiento Permanente de Usuario",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 14.sp
                    )
                }
                Text(
                    "Esta carpeta reside fuera de la memoria privada de la aplicación para que tus configuraciones NO se borren al desinstalar o reinstalar RetroEMU. Se sincronizan automáticamente:\n\n" +
                    "• app_settings.json: Ajustes generales y por consola (cores, shaders, resolución, overclock, idiomas, tema y opciones de RA).\n" +
                    "• paths_config.json: Rutas de ROMs (principal, secundaria y carpetas personalizadas) y partidas guardadas.\n" +
                    "• recents.json: Historial de juegos jugados recientemente.\n" +
                    "• favorites.json: Tu lista completa de juegos favoritos.\n" +
                    "• key_mappings.json: Mapeos de mandos físicos y Bluetooth (globales y por sistema).\n" +
                    "• controls_layout.json: Posiciones y escala de los botones táctiles y overlays.\n" +
                    "• retroachievements.json: Tu sesión de RetroAchievements.\n" +
                    "• ra_es_translations.json y ra_rom_badge_cache.json: Caché de traducciones al castellano y escaneo MD5 de logros.\n" +
                    "• bios/: Carpeta compartida de archivos BIOS sincronizada automáticamente con el emulador.",
                    fontSize = 11.sp,
                    color = Color(0xFFD8DEE9),
                    lineHeight = 15.sp
                )
            }
        }

        // =====================================================================
        // TARJETA DE RUTA CONFIGURADA
        // =====================================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier.fillMaxWidth().testTag("user_config_path_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            tint = Color(0xFFA3BE8C),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Carpeta de Configuraciones",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFECEFF4),
                                fontSize = 14.sp
                            )
                            Text(
                                if (folderStatus.isCustomSaf) "Ruta personalizada seleccionada (SAF)" else "Ruta estándar en almacenamiento principal",
                                color = Color(0xFFD8DEE9),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { userConfigFolderPickerLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("user_config_pick_folder_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cambiar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        if (state.selectedUserConfigFolderUri != null) {
                            OutlinedButton(
                                onClick = {
                                    onSelectUserConfigFolder(null)
                                    refreshTrigger++
                                    Toast.makeText(context, "Restablecido a /storage/emulated/0/RetroEMU", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEBCB8B)),
                                border = BorderStroke(1.dp, Color(0xFFEBCB8B).copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("user_config_reset_folder_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Por Defecto", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Surface(
                    color = Color(0xFF1E222A),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            "Ruta activa en el dispositivo:",
                            color = Color(0xFF81A1C1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = folderStatus.folderDisplayPath,
                            color = Color(0xFFA3BE8C),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // =====================================================================
        // ACCIONES GLOBALES: GUARDAR TODO / CARGAR TODO / COMPARTIR
        // =====================================================================
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFF4C566A)),
            modifier = Modifier.fillMaxWidth().testTag("user_config_global_actions_card")
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Operaciones Globales",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFECEFF4),
                    fontSize = 13.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Botón Guardar Todo
                    Button(
                        onClick = {
                            confirmDialogState = UserConfigConfirmState(
                                title = "Guardar todo en Carpeta de Usuario",
                                message = "¿Deseas guardar ahora todas las configuraciones actuales (Ajustes, Rutas, Recientes, Favoritos, Mandos, Overlays, RetroAchievements, Cachés de Logros y BIOS) en la Carpeta de Usuario?\n\nSe actualizarán los archivos existentes en el almacenamiento.",
                                confirmButtonText = "Guardar Todo",
                                isSaveOperation = true,
                                onConfirm = {
                                    onExportAllUserConfig { ok, msg ->
                                        refreshTrigger++
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA3BE8C)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("user_config_export_all_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color(0xFF2E3440), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guardar Todo", color = Color(0xFF2E3440), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Botón Cargar Todo
                    Button(
                        onClick = {
                            confirmDialogState = UserConfigConfirmState(
                                title = "Restaurar todas las configuraciones",
                                message = "¿Deseas restaurar todas las configuraciones desde la Carpeta de Usuario?\n\nSe cargarán ajustes, rutas, recientes, favoritos, mandos, overlays, sesión y cachés de RetroAchievements, y archivos BIOS.",
                                confirmButtonText = "Cargar Todo",
                                isSaveOperation = false,
                                onConfirm = {
                                    onImportAllUserConfig { ok, msg ->
                                        refreshTrigger++
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("user_config_import_all_button")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cargar Todo", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Botón Compartir
                    Button(
                        onClick = {
                            val shareIntent = onCreateUserConfigShareIntent()
                            if (shareIntent != null) {
                                val chooser = Intent.createChooser(shareIntent, "Enviar configuraciones de RetroEMU")
                                context.startActivity(chooser)
                            } else {
                                Toast.makeText(context, "No hay archivos guardados aún. Pulsa 'Guardar Todo' primero.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB48EAD)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("user_config_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Compartir", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // =====================================================================
        // ARCHIVOS INDIVIDUALES
        // =====================================================================
        Text(
            "Archivos de Configuración Individuales",
            fontWeight = FontWeight.Bold,
            color = Color(0xFFECEFF4),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
        )

        // 1. favorites.json
        ConfigFileCard(
            fileInfo = folderStatus.favorites,
            icon = Icons.Default.Star,
            iconTint = Color(0xFFEBCB8B),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Favoritos",
                    message = "¿Deseas guardar la lista actual de juegos favoritos en '${folderStatus.favorites.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        onExportUserConfigFavorites { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Favoritos",
                    message = "¿Deseas cargar la lista de favoritos desde '${folderStatus.favorites.fileName}'?\n\nSe actualizarán tus juegos favoritos en la aplicación.",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        onImportUserConfigFavorites { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "favorites"
        )

        // 2. key_mappings.json
        ConfigFileCard(
            fileInfo = folderStatus.keyMappings,
            icon = Icons.Default.Gamepad,
            iconTint = Color(0xFF88C0D0),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Mapeos de Mandos",
                    message = "¿Deseas guardar la configuración de botones de mandos en '${folderStatus.keyMappings.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        onExportUserConfigKeyMappings { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Mapeos de Mandos",
                    message = "¿Deseas cargar los mapeos de mandos desde '${folderStatus.keyMappings.fileName}'?\n\nSe reemplazarán las asignaciones de botones actuales.",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        onImportUserConfigKeyMappings { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "key_mappings"
        )

        // 3. controls_layout.json
        ConfigFileCard(
            fileInfo = folderStatus.controlsLayout,
            icon = Icons.Default.Smartphone,
            iconTint = Color(0xFFB48EAD),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Posición de Overlays",
                    message = "¿Deseas guardar la disposición de botones táctiles y overlays en '${folderStatus.controlsLayout.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        onExportUserConfigControlsLayout { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Posición de Overlays",
                    message = "¿Deseas cargar las posiciones de overlays desde '${folderStatus.controlsLayout.fileName}'?\n\nSe reemplazarán las posiciones actuales en pantalla.",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        onImportUserConfigControlsLayout { ok, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "controls_layout"
        )

        // 4. retroachievements.json
        ConfigFileCard(
            fileInfo = folderStatus.retroAchievements,
            icon = Icons.Default.EmojiEvents,
            iconTint = Color(0xFFEBCB8B),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Sesión RetroAchievements",
                    message = "¿Deseas guardar tus credenciales y ajustes de RetroAchievements en '${folderStatus.retroAchievements.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        onExportUserConfigRetroAchievements { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Sesión RetroAchievements",
                    message = "¿Deseas restaurar tu inicio de sesión de RetroAchievements desde '${folderStatus.retroAchievements.fileName}'?",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        onImportUserConfigRetroAchievements { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "retroachievements"
        )

        // 5. app_settings.json
        ConfigFileCard(
            fileInfo = folderStatus.appSettings,
            icon = Icons.Default.Settings,
            iconTint = Color(0xFF88C0D0),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Ajustes Generales",
                    message = "¿Deseas guardar todos los ajustes generales y por consola (cores, shaders, resolución, idiomas, controles y apariencia) en '${folderStatus.appSettings.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        vm.exportUserConfigAppSettings { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Ajustes Generales",
                    message = "¿Deseas restaurar los ajustes generales y por consola desde '${folderStatus.appSettings.fileName}'?",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        vm.importUserConfigAppSettings { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "app_settings"
        )

        // 6. paths_config.json
        ConfigFileCard(
            fileInfo = folderStatus.pathsConfig,
            icon = Icons.Default.FolderCopy,
            iconTint = Color(0xFFA3BE8C),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Rutas de ROMs y Partidas",
                    message = "¿Deseas guardar las rutas de carpetas de ROMs y partidas guardadas en '${folderStatus.pathsConfig.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        vm.exportUserConfigPaths { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Rutas de ROMs y Partidas",
                    message = "¿Deseas restaurar tus carpetas de ROMs y partidas desde '${folderStatus.pathsConfig.fileName}'?\n\nSe actualizará la biblioteca automáticamente.",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        vm.importUserConfigPaths { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "paths_config"
        )

        // 7. recents.json
        ConfigFileCard(
            fileInfo = folderStatus.recents,
            icon = Icons.Default.History,
            iconTint = Color(0xFFD08770),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Juegos Recientes",
                    message = "¿Deseas guardar tu historial de juegos recientes en '${folderStatus.recents.fileName}'?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        vm.exportUserConfigRecents { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Juegos Recientes",
                    message = "¿Deseas restaurar tu historial de juegos recientes desde '${folderStatus.recents.fileName}'?",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        vm.importUserConfigRecents { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "recents"
        )

        // 8. ra_es_translations.json + ra_rom_badge_cache.json
        ConfigFileCard(
            fileInfo = folderStatus.raCaches,
            icon = Icons.Default.Translate,
            iconTint = Color(0xFF81A1C1),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Guardar Cachés de Logros",
                    message = "¿Deseas guardar la caché de traducciones al castellano y los resultados de escaneo MD5 de RetroAchievements en la Carpeta de Usuario?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        vm.exportUserConfigRaCaches { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Cargar Cachés de Logros",
                    message = "¿Deseas restaurar las traducciones al castellano y la caché de escaneo de logros desde la Carpeta de Usuario?",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        vm.importUserConfigRaCaches { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "ra_caches"
        )

        // 9. bios/
        ConfigFileCard(
            fileInfo = folderStatus.biosFolder,
            icon = Icons.Default.Memory,
            iconTint = Color(0xFFB48EAD),
            onExport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Sincronizar BIOS a Carpeta de Usuario",
                    message = "¿Deseas copiar tus archivos BIOS instalados a la subcarpeta persistente 'bios/' dentro de la Carpeta de Usuario?",
                    confirmButtonText = "Guardar",
                    isSaveOperation = true,
                    onConfirm = {
                        vm.exportUserConfigBios { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            onImport = {
                confirmDialogState = UserConfigConfirmState(
                    title = "Restaurar BIOS desde Carpeta de Usuario",
                    message = "¿Deseas importar todos los archivos BIOS desde 'bios/' al almacenamiento del emulador?",
                    confirmButtonText = "Cargar",
                    isSaveOperation = false,
                    onConfirm = {
                        vm.importUserConfigBios { _, msg ->
                            refreshTrigger++
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            },
            testTagPrefix = "bios_folder"
        )

        // DIÁLOGO MODAL DE CONFIRMACIÓN AL GUARDAR / CARGAR
        if (confirmDialogState != null) {
            val stateData = confirmDialogState!!
            AlertDialog(
                onDismissRequest = { confirmDialogState = null },
                icon = {
                    Icon(
                        if (stateData.isSaveOperation) Icons.Default.Save else Icons.Default.FileDownload,
                        contentDescription = null,
                        tint = if (stateData.isSaveOperation) Color(0xFFA3BE8C) else Color(0xFF88C0D0),
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = {
                    Text(
                        text = stateData.title,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEFF4),
                        fontSize = 15.sp
                    )
                },
                text = {
                    Text(
                        text = stateData.message,
                        color = Color(0xFFD8DEE9),
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val action = stateData.onConfirm
                            confirmDialogState = null
                            action()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (stateData.isSaveOperation) Color(0xFFA3BE8C) else Color(0xFF5E81AC)
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stateData.confirmButtonText,
                            color = if (stateData.isSaveOperation) Color(0xFF2E3440) else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { confirmDialogState = null },
                        border = BorderStroke(1.dp, Color(0xFF4C566A)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("Cancelar", color = Color(0xFFD8DEE9), fontSize = 12.sp)
                    }
                },
                containerColor = Color(0xFF2E3440),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

private data class UserConfigConfirmState(
    val title: String,
    val message: String,
    val confirmButtonText: String,
    val isSaveOperation: Boolean,
    val onConfirm: () -> Unit
)

@Composable
private fun ConfigFileCard(
    fileInfo: UserConfigManager.ConfigFileInfo,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onExport: () -> Unit,
    onImport: () -> Unit,
    testTagPrefix: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF282C37)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (fileInfo.exists) Color(0xFF4C566A) else Color(0xFF3B4252)),
        modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = fileInfo.displayName,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFECEFF4),
                            fontSize = 13.sp
                        )
                        Text(
                            text = fileInfo.fileName,
                            color = Color(0xFF88C0D0),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Estado badge
                Surface(
                    color = if (fileInfo.exists) Color(0xFFA3BE8C).copy(alpha = 0.2f) else Color(0xFFBF616A).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, if (fileInfo.exists) Color(0xFFA3BE8C) else Color(0xFFBF616A))
                ) {
                    Text(
                        text = if (fileInfo.exists) "GUARDADO" else "NO CREADO",
                        color = if (fileInfo.exists) Color(0xFFA3BE8C) else Color(0xFFBF616A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                color = Color(0xFF1E222A),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fileInfo.detailSummary,
                            color = Color(0xFFD8DEE9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Modificado: ${fileInfo.lastModifiedFormatted}",
                            color = Color(0xFF4C566A),
                            fontSize = 9.5.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onExport,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFA3BE8C)),
                            border = BorderStroke(1.dp, Color(0xFFA3BE8C).copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("${testTagPrefix}_save_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onImport,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E81AC)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            enabled = fileInfo.exists,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("${testTagPrefix}_load_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cargar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
