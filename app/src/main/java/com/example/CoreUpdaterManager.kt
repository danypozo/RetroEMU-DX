package com.example

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class CoreDownloadOption(
    val id: String,
    val displayName: String,
    val description: String,
    val coreFileName: String,
    val isInstalled: Boolean = false,
    val installedPath: String? = null,
    val isRecommended: Boolean = false,
    val isUnstable: Boolean = false,
    val stabilityWarning: String? = null
)

sealed class CoreUpdateStatus {
    object Idle : CoreUpdateStatus()
    data class Checking(val message: String) : CoreUpdateStatus()
    data class Downloading(val coreName: String, val progressPercent: Int) : CoreUpdateStatus()
    data class Success(val message: String, val corePath: String) : CoreUpdateStatus()
    data class Error(val error: String) : CoreUpdateStatus()
}

class CoreUpdaterManager(private val context: Context) {

    private val client: OkHttpClient = createPermissiveOkHttpClient()

    private fun createPermissiveOkHttpClient(): OkHttpClient {
        return try {
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                }
            )

            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())

            OkHttpClient.Builder()
                .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
                .hostnameVerifier { _, _ -> true }
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        } catch (e: Exception) {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }

    private val downloadMutex = Mutex()

    private val _updateStatus = MutableStateFlow<CoreUpdateStatus>(CoreUpdateStatus.Idle)
    val updateStatus: StateFlow<CoreUpdateStatus> = _updateStatus.asStateFlow()

    private val coresDir: File by lazy {
        File(context.codeCacheDir, "cores").apply { mkdirs() }
    }

    private val knownCores = listOf(
        CoreDownloadOption(
            id = "picodrive",
            displayName = "PicoDrive (Sega 32X / Mega Drive ⭐)",
            description = "Núcleo oficial asignado para Sega 32X. Soporte completo para CPUs dual SH-2 y VDP 32X.",
            coreFileName = "picodrive_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "snes9x2010",
            displayName = "Snes9x 2010 (SNES ⭐ Predeterminado)",
            description = "Núcleo oficial preinstalado para Super Nintendo. Máxima fidelidad, rendimiento y compatibilidad.",
            coreFileName = "snes9x2010_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "snes9x",
            displayName = "Snes9x (SNES / MSU-1 ⭐)",
            description = "Última versión oficial de Snes9x con emulación moderna y soporte completo MSU-1 para Super Nintendo.",
            coreFileName = "snes9x_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "bsnes",
            displayName = "bsnes (SNES / MSU-1 Alta Precisión)",
            description = "Emulador de Super Nintendo de máxima precisión y compatibilidad con el estándar MSU-1.",
            coreFileName = "bsnes_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "snes9x2005",
            displayName = "Snes9x 2005 (SNES Rápido)",
            description = "Alternativa ultra-optimizada y ligera para Super Nintendo.",
            coreFileName = "snes9x2005_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "snes9x2005_plus",
            displayName = "Snes9x 2005 Plus (SNES)",
            description = "Versión mejorada de Snes9x 2005.",
            coreFileName = "snes9x2005_plus_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "gambatte",
            displayName = "Gambatte (GB / GBC ⭐)",
            description = "Núcleo de máxima estabilidad y fidelidad para Game Boy y Game Boy Color.",
            coreFileName = "gambatte_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "tgbdual",
            displayName = "TGB Dual (GB Link)",
            description = "Emulador dual Game Boy con soporte para Cable Link.",
            coreFileName = "tgbdual_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "genesis_plus_gx",
            displayName = "Genesis Plus GX (Mega Drive / Master System / Game Gear ⭐)",
            description = "Núcleo de máxima fidelidad y velocidad para Sega Mega Drive, Master System y Game Gear.",
            coreFileName = "genesis_plus_gx_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "gearsystem",
            displayName = "Gearsystem (Master System / Game Gear ⭐)",
            description = "Núcleo preciso especializado en Sega Master System, Game Gear y SG-1000.",
            coreFileName = "gearsystem_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "fceumm",
            displayName = "FCEUmm (Nintendo NES / Famicom ⭐)",
            description = "Núcleo recomendado para NES / Famicom. Excelente compatibilidad, alta velocidad y soporte de mappers.",
            coreFileName = "fceumm_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "nestopia",
            displayName = "Nestopia UE (NES / Famicom Accurate ⭐)",
            description = "Núcleo de alta precisión ciclo a ciclo para Nintendo NES y Famicom Disk System.",
            coreFileName = "nestopia_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "quicknes",
            displayName = "QuickNES (NES Ultra Fast)",
            description = "Núcleo ultra rápido e hiper liviano para Nintendo NES.",
            coreFileName = "quicknes_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mgba",
            displayName = "mGBA (Game Boy Advance ⭐)",
            description = "Núcleo líder para Game Boy Advance. Alta velocidad, excelente sonido, soporte BIOS y guardado perfecto.",
            coreFileName = "mgba_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "gpsp",
            displayName = "gpSP (GBA Fast Dynarec ⭐)",
            description = "Núcleo ultra dinámico para Game Boy Advance. Ideal para juegos pesados.",
            coreFileName = "gpsp_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "vba_next",
            displayName = "VBA-Next (GBA Legacy)",
            description = "Variante optimizada de VisualBoyAdvance para Game Boy Advance.",
            coreFileName = "vba_next_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mednafen_pce_fast",
            displayName = "Beetle / Mednafen PCE Fast (PC Engine / TG-16 ⭐)",
            description = "Núcleo rápido, ligero y de máxima compatibilidad para NEC PC Engine y TurboGrafx-16 (HuCard y CD-ROM).",
            coreFileName = "mednafen_pce_fast_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mednafen_supergrafx",
            displayName = "Mednafen SuperGrafx (PC Engine SGX ⭐)",
            description = "Núcleo especializado de alta fidelidad para NEC PC Engine SuperGrafx y HuCards.",
            coreFileName = "mednafen_supergrafx_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mednafen_ngp",
            displayName = "Mednafen NGP (Neo Geo Pocket / Color ⭐)",
            description = "Núcleo oficial de máxima precisión para SNK Neo Geo Pocket y Neo Geo Pocket Color.",
            coreFileName = "mednafen_ngp_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mednafen_wswan",
            displayName = "Mednafen WonderSwan (WS / WSC ⭐)",
            description = "Núcleo oficial para Bandai WonderSwan, WonderSwan Color y SwanCrystal.",
            coreFileName = "mednafen_wswan_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "fbneo",
            displayName = "FinalBurn Neo (Arcade / Capcom CPS1/2/3 ⭐)",
            description = "Núcleo oficial multi-sistema arcade. Excelente soporte para Capcom CPS1, CPS2, CPS3, Neo Geo y arcade clásica.",
            coreFileName = "fbneo_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mame2015",
            displayName = "MAME 2015 (Arcade / Multi-Console ⭐)",
            description = "Núcleo oficial recomendado para juegos arcade y consolas multi-sistema.",
            coreFileName = "mame2015_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "stella2014",
            displayName = "Stella 2014 (Atari 2600 ⭐)",
            description = "Núcleo oficial rápido y compatible para la consola clásica Atari 2600 VCS (Recomendado).",
            coreFileName = "stella2014_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "stella",
            displayName = "Stella (Atari 2600)",
            description = "Núcleo alternativo para Atari 2600.",
            coreFileName = "stella_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "a5200",
            displayName = "a5200 (Atari 5200 ⭐)",
            description = "Núcleo optimizado para Atari 5200 SuperSystem.",
            coreFileName = "a5200_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "atari800",
            displayName = "Atari800 (Atari 5200 / 800 / XE / XL)",
            description = "Emulador versátil para la familia de sistemas Atari de 8 bits y 5200.",
            coreFileName = "atari800_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "prosystem",
            displayName = "ProSystem (Atari 7800 ⭐)",
            description = "Núcleo oficial recomendado para la consola Atari 7800 ProSystem.",
            coreFileName = "prosystem_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "handy",
            displayName = "Handy (Atari Lynx ⭐)",
            description = "Núcleo de emulación rápido y fiable para la consola portátil Atari Lynx.",
            coreFileName = "handy_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mednafen_lynx",
            displayName = "Beetle Lynx (Atari Lynx Mednafen)",
            description = "Emulación de alta precisión para Atari Lynx basada en Mednafen.",
            coreFileName = "mednafen_lynx_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "parallel_n64",
            displayName = "ParaLLEl N64 (Nintendo 64 ⭐ Recomendado)",
            description = "Núcleo recomendado para Nintendo 64 con plugins de vídeo GLideN64 y Angrylion integrados.",
            coreFileName = "parallel_n64_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mupen64plus_next",
            displayName = "Mupen64Plus-Next GLES3 (Nintendo 64)",
            description = "Núcleo de alto rendimiento para Nintendo 64 con aceleración 3D por hardware OpenGL ES 3.0.",
            coreFileName = "mupen64plus_next_gles3_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mupen64plus_next_gles2",
            displayName = "Mupen64Plus-Next GLES2 (Nintendo 64)",
            description = "Núcleo de Nintendo 64 optimizado para dispositivos con compatibilidad gráfica OpenGL ES 2.0.",
            coreFileName = "mupen64plus_next_gles2_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "mupen64plus_next_libretro",
            displayName = "Mupen64Plus-Next Standard (Nintendo 64)",
            description = "Núcleo estándar Mupen64Plus-Next con emulación multi-hilo y soporte para ROMs N64 (.z64, .n64, .v64).",
            coreFileName = "mupen64plus_next_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "flycast",
            displayName = "Flycast Standard (Dreamcast / NAOMI / NAOMI 2 / Atomiswave ⭐ Recomendado)",
            description = "Núcleo de emulación optimizado para Sega Dreamcast, NAOMI, NAOMI 2 y Sammy Atomiswave con aceleración por hardware (GDI, CDI, CHD, ZIP).",
            coreFileName = "flycast_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "flycast_gles2",
            displayName = "Flycast GLES2 (Sega Dreamcast Alt)",
            description = "Variante de Flycast para Sega Dreamcast optimizada para compatibilidad OpenGL ES 2.0.",
            coreFileName = "flycast_gles2_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "flycast_gles3",
            displayName = "Flycast GLES3 (Sega Dreamcast Alt)",
            description = "Variante de Flycast para Sega Dreamcast con aceleración directa OpenGL ES 3.0.",
            coreFileName = "flycast_gles3_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "pcsx_rearmed",
            displayName = "PCSX ReARMed (PlayStation / PSX ⭐ Recomendado)",
            description = "Núcleo ultra-rápido recomendado para Sony PlayStation (PSX / PS1) optimizado para ARM y compatibilidad masiva.",
            coreFileName = "pcsx_rearmed_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "swanstation",
            displayName = "SwanStation (PlayStation / PSX)",
            description = "Núcleo alternativo para Sony PlayStation (PSX / PS1) con aceleración OpenGL ES por hardware.",
            coreFileName = "swanstation_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "duckstation",
            displayName = "DuckStation (PlayStation / PSX)",
            description = "Núcleo oficial DuckStation para PlayStation.",
            coreFileName = "duckstation_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "beetle_psx",
            displayName = "Beetle PSX HW (PlayStation / PSX)",
            description = "Núcleo de alta precisión basado en Mednafen PSX.",
            coreFileName = "beetle_psx_hw_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "ppsspp",
            displayName = "PPSSPP (Sony PlayStation Portable / PSP ⭐ Recomendado)",
            description = "Núcleo oficial PPSSPP para Sony PSP con aceleración OpenGL ES 3.0 por hardware y soporte completo para .ISO y .CSO.",
            coreFileName = "ppsspp_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "yabasanshiro",
            displayName = "YabaSanshiro (Sega Saturn ⭐ Recomendado)",
            description = "Núcleo recomendado para Sega Saturn en Android. Alta velocidad y renderizado 3D por hardware (GLES / Vulkan).",
            coreFileName = "yabasanshiro_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "beetle_saturn",
            displayName = "Beetle Saturn (Sega Saturn Alta Precisión)",
            description = "Núcleo de máxima fidelidad y precisión ciclo a ciclo para Sega Saturn basado en Mednafen.",
            coreFileName = "beetle_saturn_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "kronos",
            displayName = "Kronos (Sega Saturn Moderno)",
            description = "Fork moderno y optimizado de Yabause con mejoras gráficas y alta compatibilidad para Saturn.",
            coreFileName = "kronos_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "yabause",
            displayName = "Yabause (Sega Saturn Clásico)",
            description = "Núcleo clásico y ligero de emulación para Sega Saturn.",
            coreFileName = "yabause_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        // Nintendo DS (NDS)
        CoreDownloadOption(
            id = "melonds",
            displayName = "melonDS (Nintendo DS Oficial)",
            description = "Núcleo rápido, preciso y altamente compatible para Nintendo DS con soporte de BIOS oficial y FreeBIOS integrado.",
            coreFileName = "melonds_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "melondsds",
            displayName = "melonDS DS (Nintendo DS / DSi Moderno)",
            description = "Reimplementación moderna de melonDS para Libretro con soporte mejorado de DSi, escalado OpenGL y carga rápida.",
            coreFileName = "melondsds_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "desmume",
            displayName = "DeSmuME (Nintendo DS Clásico)",
            description = "Emulador veterano de Nintendo DS con amplia compatibilidad y opciones avanzadas de renderizado.",
            coreFileName = "desmume_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "desmume2015",
            displayName = "DeSmuME 2015 (Nintendo DS Ligero)",
            description = "Versión ligera y rápida de DeSmuME optimizada para dispositivos móviles.",
            coreFileName = "desmume2015_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "neocd",
            displayName = "NeoCD (SNK Neo Geo CD ⭐ Recomendado)",
            description = "Emulador dedicado de alta precisión para SNK Neo Geo CD con soporte nativo para discos .CHD, .CUE, .CCD e .ISO.",
            coreFileName = "neocd_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "dolphin",
            displayName = "Dolphin (GameCube / GameCube HD / Triforce / Wii ⭐ Recomendado)",
            description = "Núcleo oficial Dolphin para Nintendo GameCube, GameCube HD (con inyección de texturas HD), Sega Triforce Arcade y Nintendo Wii.",
            coreFileName = "dolphin_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        // Nintendo 3DS (3DS / N3DS)
        CoreDownloadOption(
            id = "citra",
            displayName = "Citra (Nintendo 3DS ⭐ Preinstalado / Recomendado)",
            description = "Núcleo oficial Citra integrado en la app con soporte para doble pantalla, pantalla táctil inferior, emisión a TV y reescalado HD.",
            coreFileName = "citra_libretro_android.so",
            isRecommended = true,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "azahar",
            displayName = "Azahar (Nintendo 3DS Moderno)",
            description = "Evolución moderna de Citra con mejoras de compatibilidad y rendimiento para juegos de Nintendo 3DS.",
            coreFileName = "azahar_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        ),
        CoreDownloadOption(
            id = "panda3ds",
            displayName = "Panda3DS (Nintendo 3DS Rápido / HLE)",
            description = "Emulador ligero de Nintendo 3DS centrado en arranque rápido HLE sin requerir archivos de sistema.",
            coreFileName = "panda3ds_libretro_android.so",
            isRecommended = false,
            isUnstable = true
        ),
        CoreDownloadOption(
            id = "citra2018",
            displayName = "Citra 2018 (Nintendo 3DS Clásico)",
            description = "Versión ligera clásica de Citra para dispositivos con menor memoria RAM.",
            coreFileName = "citra2018_libretro_android.so",
            isRecommended = false,
            isUnstable = false
        )
    )

    fun getSupportedAbi(): String {
        for (abi in Build.SUPPORTED_ABIS) {
            when (abi) {
                "arm64-v8a" -> return "arm64-v8a"
                "armeabi-v7a" -> return "armeabi-v7a"
                "x86_64" -> return "x86_64"
                "x86" -> return "x86"
            }
        }
        return "arm64-v8a"
    }

    fun getAvailableCores(): List<CoreDownloadOption> {
        val nativeDir = try { File(context.applicationInfo.nativeLibraryDir) } catch (_: Exception) { null }
        return knownCores.map { core ->
            val cleanName = core.coreFileName.removePrefix("lib")
            val withLibName = "lib$cleanName"
            val nativeFile1 = if (nativeDir != null) File(nativeDir, cleanName) else null
            val nativeFile2 = if (nativeDir != null) File(nativeDir, withLibName) else null
            val localFile1 = File(coresDir, cleanName)
            val localFile2 = File(coresDir, withLibName)

            val installedFile = when {
                nativeFile2 != null && nativeFile2.exists() && nativeFile2.length() > 0 -> nativeFile2
                nativeFile1 != null && nativeFile1.exists() && nativeFile1.length() > 0 -> nativeFile1
                localFile1.exists() && localFile1.length() > 0 -> localFile1
                localFile2.exists() && localFile2.length() > 0 -> localFile2
                else -> null
            }

            core.copy(
                isInstalled = installedFile != null,
                installedPath = installedFile?.absolutePath
            )
        }
    }

    suspend fun downloadOrUpdateCore(coreOption: CoreDownloadOption): Result<String> = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            try {
                val abi = getSupportedAbi()
                val baseName = coreOption.coreFileName.removeSuffix(".so")
                val altName = if (baseName.endsWith("_android")) baseName.removeSuffix("_android") else "${baseName}_android"

                val beetleName = if (baseName.startsWith("mednafen_")) baseName.replace("mednafen_", "beetle_") else "beetle_$baseName"
                val beetleAltName = if (beetleName.endsWith("_android")) beetleName.removeSuffix("_android") else "${beetleName}_android"

                val candidateNames = mutableListOf<String>()
                candidateNames.add(baseName)
                candidateNames.add(altName)
                candidateNames.add(beetleName)
                candidateNames.add(beetleAltName)

                if (coreOption.id == "parallel_n64" || baseName.contains("parallel")) {
                    candidateNames.clear()
                    candidateNames.add("parallel_n64_libretro_android")
                    candidateNames.add("parallel_n64_libretro")
                    candidateNames.add("parallel_n64")
                } else if (coreOption.id == "mupen64plus_next" || baseName.contains("gles3")) {
                    candidateNames.clear()
                    candidateNames.add("mupen64plus_next_gles3_libretro_android")
                    candidateNames.add("mupen64plus_next_gles3_libretro")
                    candidateNames.add("mupen64plus_next_gles3")
                    candidateNames.add("mupen64plus_next_libretro_android")
                } else if (coreOption.id == "mupen64plus_next_gles2" || baseName.contains("gles2")) {
                    candidateNames.clear()
                    candidateNames.add("mupen64plus_next_gles2_libretro_android")
                    candidateNames.add("mupen64plus_next_gles2_libretro")
                    candidateNames.add("mupen64plus_next_gles2")
                } else if (coreOption.id == "mupen64plus_next_libretro" || baseName == "mupen64plus_next_libretro_android") {
                    candidateNames.clear()
                    candidateNames.add("mupen64plus_next_libretro_android")
                    candidateNames.add("mupen64plus_next_libretro")
                    candidateNames.add("mupen64plus_next_gles3_libretro_android")
                } else if (baseName.contains("mupen64plus") || baseName.contains("n64") || coreOption.id.contains("n64") || coreOption.id.contains("mupen")) {
                    candidateNames.clear()
                    candidateNames.add("mupen64plus_next_gles3_libretro_android")
                    candidateNames.add("parallel_n64_libretro_android")
                    candidateNames.add("mupen64plus_next_libretro_android")
                } else if (baseName.contains("swanstation") || coreOption.id.contains("swanstation")) {
                    candidateNames.clear()
                    candidateNames.add("swanstation_libretro_android")
                    candidateNames.add("swanstation_libretro")
                    candidateNames.add("swanstation")
                    candidateNames.add("duckstation_libretro_android")
                } else if (baseName.contains("flycast") || coreOption.id.contains("flycast")) {
                    candidateNames.clear()
                    candidateNames.add("flycast_libretro_android")
                    candidateNames.add("flycast_libretro")
                    candidateNames.add("flycast")
                    candidateNames.add("reicast_libretro_android")
                } else if (baseName.contains("pcsx_rearmed") || coreOption.id.contains("pcsx")) {
                    candidateNames.clear()
                    candidateNames.add("pcsx_rearmed_libretro_android")
                    candidateNames.add("pcsx_rearmed_libretro")
                    candidateNames.add("pcsx_rearmed")
                } else if (baseName.contains("duckstation") || coreOption.id.contains("duckstation")) {
                    candidateNames.clear()
                    candidateNames.add("duckstation_libretro_android")
                    candidateNames.add("duckstation_libretro")
                    candidateNames.add("duckstation")
                } else if (baseName.contains("beetle_psx") || baseName.contains("mednafen_psx") || coreOption.id.contains("beetle_psx")) {
                    candidateNames.clear()
                    candidateNames.add("beetle_psx_hw_libretro_android")
                    candidateNames.add("beetle_psx_libretro_android")
                    candidateNames.add("mednafen_psx_libretro_android")
                } else if (baseName.contains("dolphin") || coreOption.id.contains("dolphin") || coreOption.id.contains("gc") || coreOption.id.contains("wii")) {
                    candidateNames.clear()
                    candidateNames.add("dolphin_libretro_android")
                    candidateNames.add("dolphin_libretro")
                    candidateNames.add("dolphin")
                } else if (baseName.contains("ppsspp") || coreOption.id.contains("ppsspp") || coreOption.id.contains("psp")) {
                    candidateNames.clear()
                    candidateNames.add("ppsspp_libretro_android")
                    candidateNames.add("ppsspp_libretro")
                    candidateNames.add("ppsspp")
                } else if (baseName.contains("bsnes") || coreOption.id.contains("bsnes")) {
                    candidateNames.clear()
                    candidateNames.add("bsnes_libretro_android")
                    candidateNames.add("bsnes_libretro")
                    candidateNames.add("bsnes_hd_beta_libretro_android")
                    candidateNames.add("bsnes_mercury_balanced_libretro_android")
                    candidateNames.add("bsnes")
                } else if (baseName.contains("neocd") || coreOption.id.contains("neocd")) {
                    candidateNames.clear()
                    candidateNames.add("neocd_libretro_android")
                    candidateNames.add("neocd_libretro")
                    candidateNames.add("neocd")
                } else if (baseName.contains("fbneo") || coreOption.id.contains("fbneo") || coreOption.id.contains("cps")) {
                    candidateNames.clear()
                    candidateNames.add("fbneo_libretro_android")
                    candidateNames.add("fbneo_libretro")
                    candidateNames.add("fbneo")
                } else if (baseName.contains("yabasanshiro") || coreOption.id.contains("yabasanshiro")) {
                    candidateNames.clear()
                    candidateNames.add("yabasanshiro_libretro_android")
                    candidateNames.add("yabasanshiro_libretro")
                    candidateNames.add("yabasanshiro")
                } else if (baseName.contains("beetle_saturn") || baseName.contains("mednafen_saturn") || coreOption.id.contains("beetle_saturn") || coreOption.id.contains("mednafen_saturn")) {
                    candidateNames.clear()
                    candidateNames.add("mednafen_saturn_libretro_android")
                    candidateNames.add("beetle_saturn_libretro_android")
                    candidateNames.add("mednafen_saturn_libretro")
                    candidateNames.add("mednafen_saturn")
                    candidateNames.add("beetle_saturn")
                } else if (baseName.contains("kronos") || coreOption.id.contains("kronos")) {
                    candidateNames.clear()
                    candidateNames.add("kronos_libretro_android")
                    candidateNames.add("kronos_libretro")
                    candidateNames.add("kronos")
                } else if (baseName.contains("yabause") || coreOption.id.contains("yabause")) {
                    candidateNames.clear()
                    candidateNames.add("yabause_libretro_android")
                    candidateNames.add("yabause_libretro")
                    candidateNames.add("yabause")
                } else if (baseName.contains("saturn") || coreOption.id.contains("saturn")) {
                    candidateNames.clear()
                    candidateNames.add("yabasanshiro_libretro_android")
                    candidateNames.add("beetle_saturn_libretro_android")
                    candidateNames.add("mednafen_saturn_libretro_android")
                    candidateNames.add("kronos_libretro_android")
                    candidateNames.add("yabause_libretro_android")
                } else if (coreOption.id == "melondsds" || baseName.contains("melondsds")) {
                    candidateNames.clear()
                    candidateNames.add("melondsds_libretro_android")
                    candidateNames.add("melondsds_libretro")
                    candidateNames.add("melonds_libretro_android")
                    candidateNames.add("melondsds")
                } else if (coreOption.id == "melonds" || baseName.contains("melonds")) {
                    candidateNames.clear()
                    candidateNames.add("melonds_libretro_android")
                    candidateNames.add("melonds_libretro")
                    candidateNames.add("melondsds_libretro_android")
                    candidateNames.add("melonds")
                } else if (coreOption.id == "desmume2015" || baseName.contains("desmume2015")) {
                    candidateNames.clear()
                    candidateNames.add("desmume2015_libretro_android")
                    candidateNames.add("desmume2015_libretro")
                    candidateNames.add("desmume_libretro_android")
                    candidateNames.add("desmume2015")
                } else if (coreOption.id == "desmume" || baseName.contains("desmume")) {
                    candidateNames.clear()
                    candidateNames.add("desmume_libretro_android")
                    candidateNames.add("desmume_libretro")
                    candidateNames.add("desmume2015_libretro_android")
                    candidateNames.add("desmume")
                } else if (coreOption.id == "azahar" || baseName.contains("azahar")) {
                    candidateNames.clear()
                    candidateNames.add("azahar_libretro")
                    candidateNames.add("azahar_libretro_android")
                    candidateNames.add("citra_libretro_android")
                } else if (coreOption.id == "panda3ds" || baseName.contains("panda3ds")) {
                    candidateNames.clear()
                    candidateNames.add("panda3ds_libretro_android")
                    candidateNames.add("panda3ds_libretro")
                } else if (coreOption.id == "citra2018" || baseName.contains("citra2018")) {
                    candidateNames.clear()
                    candidateNames.add("citra2018_libretro_android")
                    candidateNames.add("citra2018_libretro")
                    candidateNames.add("citra_libretro_android")
                } else if (coreOption.id.contains("citra") || baseName.contains("citra")) {
                    candidateNames.clear()
                    candidateNames.add("citra_libretro_android")
                    candidateNames.add("citra_libretro")
                    candidateNames.add("azahar_libretro")
                    candidateNames.add("citra")
                }

                val abisToTry = if (abi == "x86_64" || abi == "x86") {
                    listOf("x86_64")
                } else {
                    listOf("arm64-v8a")
                }
                val candidateUrls = mutableListOf<String>()
                for (targetAbi in abisToTry) {
                    for (cName in candidateNames.distinct()) {
                        candidateUrls.add("https://buildbot.libretro.com/nightly/android/latest/$targetAbi/${cName}.so.zip")
                        candidateUrls.add("https://buildbot.libretro.com/nightly/android/latest/$targetAbi/${cName}.so")
                    }
                }

                _updateStatus.value = CoreUpdateStatus.Checking("Conectando con Libretro Buildbot ($abi)...")
                TelemetryLogger.log("BUILD_BOT", "Downloading Libretro core ${coreOption.displayName} for ABI $abi...")

                // Always write to a temporary file first so we never write over an active dlopen handle!
                val tempDownloadFile = File(coresDir, "${coreOption.coreFileName}.dl_${System.currentTimeMillis()}.tmp")
                val targetSoFile = File(coresDir, coreOption.coreFileName)
                var downloadSuccess = false
                var lastErrorMessage = "No se pudo descargar de los servidores de Libretro"

                for (downloadUrl in candidateUrls) {
                    try {
                        _updateStatus.value = CoreUpdateStatus.Downloading(coreOption.displayName, 20)
                        val request = Request.Builder()
                            .url(downloadUrl)
                            .header("User-Agent", "Mozilla/5.0 (Android; GameBoyEmulator)")
                            .build()

                        client.newCall(request).execute().use { response ->
                            if (response.isSuccessful && response.body != null) {
                                val body = response.body!!
                                val contentLength = body.contentLength()
                                val inputStream = body.byteStream()

                                val isZipStream = downloadUrl.endsWith(".zip", ignoreCase = true) ||
                                        response.header("Content-Type")?.contains("zip", ignoreCase = true) == true

                                val bufferedIn = inputStream.buffered(65536)
                                bufferedIn.mark(8)
                                val headerBytes = ByteArray(4)
                                val readHdr = bufferedIn.read(headerBytes, 0, 4)
                                bufferedIn.reset()
                                // Zip header signature: PK\x03\x04 (0x50, 0x4B, 0x03, 0x04)
                                val hasZipMagic = readHdr >= 4 &&
                                        headerBytes[0] == 0x50.toByte() &&
                                        headerBytes[1] == 0x4B.toByte() &&
                                        headerBytes[2] == 0x03.toByte() &&
                                        headerBytes[3] == 0x04.toByte()

                                if (isZipStream || hasZipMagic) {
                                    val zipStream = ZipInputStream(bufferedIn)
                                    var entry = zipStream.nextEntry
                                    while (entry != null) {
                                        if (!entry.isDirectory && entry.name.endsWith(".so", ignoreCase = true)) {
                                            FileOutputStream(tempDownloadFile).use { out ->
                                                val buffer = ByteArray(32768)
                                                var bytesRead: Int
                                                var totalRead = 0L
                                                while (zipStream.read(buffer).also { bytesRead = it } != -1) {
                                                    out.write(buffer, 0, bytesRead)
                                                    totalRead += bytesRead
                                                    if (contentLength > 0) {
                                                        val progress = ((totalRead * 100) / contentLength).toInt().coerceIn(20, 95)
                                                        _updateStatus.value = CoreUpdateStatus.Downloading(coreOption.displayName, progress)
                                                    }
                                                }
                                                out.flush()
                                            }
                                            downloadSuccess = tempDownloadFile.exists() && tempDownloadFile.length() > 32768L
                                            break
                                        }
                                        entry = zipStream.nextEntry
                                    }
                                    zipStream.close()
                                } else {
                                    // Direct .so binary
                                    FileOutputStream(tempDownloadFile).use { out ->
                                        val buffer = ByteArray(32768)
                                        var bytesRead: Int
                                        var totalRead = 0L
                                        while (bufferedIn.read(buffer).also { bytesRead = it } != -1) {
                                            out.write(buffer, 0, bytesRead)
                                            totalRead += bytesRead
                                            if (contentLength > 0) {
                                                val progress = ((totalRead * 100) / contentLength).toInt().coerceIn(20, 95)
                                                _updateStatus.value = CoreUpdateStatus.Downloading(coreOption.displayName, progress)
                                            }
                                        }
                                        out.flush()
                                    }
                                    downloadSuccess = tempDownloadFile.exists() && tempDownloadFile.length() > 32768L
                                    if (!downloadSuccess && tempDownloadFile.exists()) {
                                        tempDownloadFile.delete()
                                    }
                                }

                                if (downloadSuccess) {
                                    break
                                }
                            } else {
                                lastErrorMessage = "Respuesta HTTP ${response.code}"
                            }
                        }
                    } catch (e: Exception) {
                        lastErrorMessage = e.localizedMessage ?: "Error de conexión"
                        TelemetryLogger.log("BUILD_BOT", "Candidate URL $downloadUrl failed: ${e.message}")
                    }
                }

                if (downloadSuccess && tempDownloadFile.exists() && tempDownloadFile.length() > 32768L) {
                    // Safely replace the target file
                    if (targetSoFile.exists()) {
                        targetSoFile.delete()
                    }
                    val moved = tempDownloadFile.renameTo(targetSoFile)
                    if (!moved) {
                        tempDownloadFile.inputStream().use { input ->
                            FileOutputStream(targetSoFile).use { out -> input.copyTo(out) }
                        }
                        tempDownloadFile.delete()
                    }

                    targetSoFile.setReadable(true, false)
                    targetSoFile.setExecutable(true, false)

                    // Mirror to external files directory for Shizuku / Android/data accessibility
                    try {
                        val extCoresDir = context.getExternalFilesDir("cores")
                        if (extCoresDir != null) {
                            extCoresDir.mkdirs()
                            val extFile = File(extCoresDir, coreOption.coreFileName)
                            targetSoFile.inputStream().use { input ->
                                FileOutputStream(extFile).use { output ->
                                    input.copyTo(output)
                                    output.flush()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        TelemetryLogger.log("BUILD_BOT", "Could not mirror to external cores: ${e.message}")
                    }

                    val sizeKb = targetSoFile.length() / 1024
                    val successMsg = "Core ${coreOption.displayName} instalado correctamente (${sizeKb} KB)"
                    _updateStatus.value = CoreUpdateStatus.Success(successMsg, targetSoFile.absolutePath)
                    TelemetryLogger.log("BUILD_BOT", successMsg)
                    Result.success(targetSoFile.absolutePath)
                } else {
                    tempDownloadFile.delete()
                    val err = "Error al descargar ${coreOption.displayName}: $lastErrorMessage"
                    _updateStatus.value = CoreUpdateStatus.Error(err)
                    TelemetryLogger.logError("BUILD_BOT", err)
                    Result.failure(Exception(err))
                }
            } catch (e: Exception) {
                val err = "Error inesperado al descargar ${coreOption.displayName}: ${e.localizedMessage ?: "Error desconocido"}"
                _updateStatus.value = CoreUpdateStatus.Error(err)
                TelemetryLogger.logError("BUILD_BOT", err)
                Result.failure(e)
            }
        }
    }

    fun deleteCore(coreFileName: String): Boolean {
        return try {
            val names = listOf(
                coreFileName,
                coreFileName.removePrefix("lib"),
                "lib${coreFileName.removePrefix("lib")}"
            ).distinct()
            var deleted = false
            for (name in names) {
                val f1 = File(coresDir, name)
                if (f1.exists()) deleted = f1.delete() || deleted
                val extDir = context.getExternalFilesDir("cores")
                if (extDir != null) {
                    val f2 = File(extDir, name)
                    if (f2.exists()) deleted = f2.delete() || deleted
                }
            }
            deleted || !File(coresDir, coreFileName).exists()
        } catch (e: Exception) {
            TelemetryLogger.logError("CORE", "Error deleting core file $coreFileName: ${e.message}")
            false
        }
    }
}
