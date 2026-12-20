import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.aistudio.sega32x.emulator"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.retroemudx.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 47
    versionName = "2.0.27"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    externalNativeBuild {
      cmake {
        cppFlags += "-std=c++17"
      }
    }
    ndk {
      abiFilters += listOf("arm64-v8a")
    }
  }

  ndkVersion = "28.2.13676358"

  externalNativeBuild {
    cmake {
      path = file("src/main/cpp/CMakeLists.txt")
      version = "3.22.1"
    }
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  androidResources {
    noCompress += listOf("zip", "mp4")
  }
  packaging {
    jniLibs {
      useLegacyPackaging = true
      keepDebugSymbols += "**/*.so"
    }
  }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
  compilerOptions {
    freeCompilerArgs.add("-Xbackend-threads=4")
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.coil.compose)
  implementation(libs.coil.svg)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
  implementation(libs.commons.compress)
  implementation(libs.tukaani.xz)
  implementation("com.github.luben:zstd-jni:${libs.versions.zstdJni.get()}@aar")
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  testImplementation(libs.zstd.jni)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

val mandatoryLibretroCores = listOf(
  "liba5200_libretro_android.so",
  "libcitra_libretro_android.so",
  "libdolphin_libretro_android.so",
  "libfbneo_libretro_android.so",
  "libfceumm_libretro_android.so",
  "libflycast_libretro_android.so",
  "libgambatte_libretro_android.so",
  "libgearsystem_libretro_android.so",
  "libgenesis_plus_gx_libretro_android.so",
  "libhandy_libretro_android.so",
  "libmednafen_ngp_libretro_android.so",
  "libmednafen_pce_fast_libretro_android.so",
  "libmednafen_supergrafx_libretro_android.so",
  "libmednafen_wswan_libretro_android.so",
  "libmelonds_libretro_android.so",
  "libmgba_libretro_android.so",
  "libmupen64plus_next_gles3_libretro_android.so",
  "libneocd_libretro_android.so",
  "libparallel_n64_libretro_android.so",
  "libpcsx_rearmed_libretro_android.so",
  "libpicodrive_libretro_android.so",
  "libppsspp_libretro_android.so",
  "libprosystem_libretro_android.so",
  "libsnes9x2010_libretro_android.so",
  "libsnes9x_libretro_android.so",
  "libstella2014_libretro_android.so",
  "libswanstation_libretro_android.so",
  "libyabasanshiro_libretro_android.so"
)

@UntrackedTask(because = "Always verify and auto-recover all mandatory Libretro .so cores before every build")
abstract class EnsureLibretroCoresTask : DefaultTask() {

  @get:org.gradle.api.tasks.Internal
  abstract val jniArm64Dir: DirectoryProperty

  @get:org.gradle.api.tasks.Input
  abstract val requiredCores: org.gradle.api.provider.ListProperty<String>

  @TaskAction
  fun verifyAndEnsureCores() {
    val targetDir = jniArm64Dir.get().asFile
    if (!targetDir.exists()) {
      targetDir.mkdirs()
    }
    val required = requiredCores.get()
    val missingBefore = mutableListOf<String>()

    for (coreFileName in required) {
      val coreFile = File(targetDir, coreFileName)
      if (!coreFile.exists() || coreFile.length() < 50_000L) {
        missingBefore.add(coreFileName)
        val buildbotName = coreFileName.removePrefix("lib")
        val downloadUrl = "https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/${buildbotName}.zip"
        logger.lifecycle(">> [CORES GUARD] Missing core detected: $coreFileName. Auto-downloading from $downloadUrl ...")
        try {
          val conn = URI(downloadUrl).toURL().openConnection() as HttpURLConnection
          conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; RetroEmuDeluxeBuildGuard)")
          conn.connectTimeout = 20_000
          conn.readTimeout = 60_000
          conn.instanceFollowRedirects = true
          if (conn.responseCode in 200..299) {
            ZipInputStream(conn.inputStream.buffered()).use { zis ->
              var entry = zis.nextEntry
              while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".so", ignoreCase = true)) {
                  val tmpFile = File(targetDir, "$coreFileName.tmp")
                  tmpFile.outputStream().buffered().use { out -> zis.copyTo(out) }
                  if (tmpFile.exists() && tmpFile.length() >= 50_000L) {
                    if (coreFile.exists()) coreFile.delete()
                    tmpFile.renameTo(coreFile)
                    coreFile.setReadable(true, false)
                    coreFile.setExecutable(true, false)
                    logger.lifecycle(">> [CORES GUARD] Auto-restored $coreFileName (${coreFile.length()} bytes)")
                  } else {
                    tmpFile.delete()
                  }
                  break
                }
                entry = zis.nextEntry
              }
            }
          }
          conn.disconnect()
        } catch (e: Exception) {
          logger.error(">> [CORES GUARD] Failed to auto-download $coreFileName: ${e.message}")
        }
      }
    }

    val stillMissing = required.filter { name ->
      val f = File(targetDir, name)
      !f.exists() || f.length() < 50_000L
    }
    if (stillMissing.isNotEmpty()) {
      throw org.gradle.api.GradleException(
        "ERROR CRÍTICO DE COMPILACIÓN: Faltan núcleos Libretro obligatorios en ${targetDir.absolutePath}: ${stillMissing.joinToString(", ")}"
      )
    }

    val totalBytes = required.sumOf { File(targetDir, it).length() }
    logger.lifecycle(">> [CORES GUARD] Verificados ${required.size}/${required.size} núcleos Libretro en jniLibs/arm64-v8a (${totalBytes / (1024 * 1024)} MB totales).")
  }
}

val ensureLibretroCores = tasks.register<EnsureLibretroCoresTask>("ensureLibretroCores") {
  description = "Verifies that all ${mandatoryLibretroCores.size} mandatory Libretro cores are present in jniLibs/arm64-v8a before building"
  jniArm64Dir.set(layout.projectDirectory.dir("src/main/jniLibs/arm64-v8a"))
  requiredCores.set(mandatoryLibretroCores)
}

tasks.matching {
  it.name == "preBuild" ||
    it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") ||
    it.name.startsWith("strip") && it.name.endsWith("DebugSymbols")
}.configureEach {
  dependsOn(ensureLibretroCores)
}

@UntrackedTask(because = "Always syncs the freshly built debug APK to the project root as retroemu.apk on every build")
abstract class CopyApkTask : DefaultTask() {

  @get:InputDirectory
  abstract val inputDir: DirectoryProperty

  @get:org.gradle.api.tasks.Internal
  abstract val rootProjectDir: DirectoryProperty

  @get:OutputFile
  abstract val targetFile: RegularFileProperty

  @get:org.gradle.api.tasks.Optional
  @get:org.gradle.api.tasks.OutputFile
  abstract val mirrorTargetFile: RegularFileProperty

  private fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
      val buffer = ByteArray(64 * 1024)
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  @TaskAction
  fun executeCopy() {
    val srcDir = inputDir.get().asFile
    val metadataFile = File(srcDir, "output-metadata.json")
    val metadataApkName = if (metadataFile.exists()) {
      Regex("\"outputFile\"\\s*:\\s*\"([^\"]+\\.apk)\"")
        .find(metadataFile.readText())
        ?.groupValues
        ?.getOrNull(1)
    } else null

    val apk = metadataApkName?.let { File(srcDir, it) }?.takeIf { it.exists() }
      ?: srcDir.listFiles()?.firstOrNull { it.name.endsWith(".apk") }
      ?: throw org.gradle.api.GradleException(
        "ERROR CRÍTICO: No se encontró ningún APK compilado en ${srcDir.absolutePath} para copiar a la raíz."
      )

    if (!apk.exists() || apk.length() < 1_000_000L) {
      throw org.gradle.api.GradleException(
        "ERROR CRÍTICO: El APK compilado ${apk.absolutePath} no existe o está vacío/incompleto (${apk.length()} bytes)."
      )
    }

    val dest = targetFile.get().asFile
    dest.parentFile?.let { parent ->
      if (!parent.exists()) parent.mkdirs()
      File(parent, ".${dest.name}.tmp").delete()
      File(parent, "${dest.name}.tmp").delete()
    }
    val rootDir = rootProjectDir.get().asFile
    if (rootDir.exists()) {
      File(rootDir, "SNES.apk").delete()
      File(rootDir, "Gameboy.apk").delete()
      File(rootDir, "app-debug.apk").delete()
      File(rootDir, "app-debug.apk.tmp").delete()
      File(rootDir, "retroemu.apk.tmp").delete()
      File(rootDir, ".retroemu.apk.tmp").delete()
    }

    val expectedSize = apk.length()
    val expectedSha256 = sha256Hex(apk)
    val tmpDest = File(dest.parentFile, ".${dest.name}.tmp")
    try {
      apk.copyTo(tmpDest, overwrite = true)
      if (!tmpDest.exists() || tmpDest.length() != expectedSize) {
        throw org.gradle.api.GradleException(
          "ERROR CRÍTICO DE COPIA: El archivo temporal ${tmpDest.name} no coincide en tamaño (${tmpDest.length()} vs $expectedSize bytes)."
        )
      }
      try {
        Files.move(
          tmpDest.toPath(),
          dest.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE
        )
      } catch (_: AtomicMoveNotSupportedException) {
        Files.move(tmpDest.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
      }
    } finally {
      if (tmpDest.exists()) tmpDest.delete()
    }

    if (!dest.exists() || dest.length() != expectedSize || sha256Hex(dest) != expectedSha256) {
      throw org.gradle.api.GradleException(
        "ERROR CRÍTICO DE SINCRONIZACIÓN: ${dest.absolutePath} no coincide exactamente con ${apk.absolutePath}."
      )
    }

    val mirror = mirrorTargetFile.orNull?.asFile
    if (mirror != null) {
      mirror.parentFile?.let { parent ->
        if (!parent.exists()) parent.mkdirs()
        File(parent, ".${mirror.name}.tmp").delete()
        File(parent, "${mirror.name}.tmp").delete()
      }
      val tmpMirror = File(mirror.parentFile, ".${mirror.name}.tmp")
      try {
        apk.copyTo(tmpMirror, overwrite = true)
        try {
          Files.move(
            tmpMirror.toPath(),
            mirror.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE
          )
        } catch (_: AtomicMoveNotSupportedException) {
          Files.move(tmpMirror.toPath(), mirror.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
      } finally {
        if (tmpMirror.exists()) tmpMirror.delete()
      }
      if (!mirror.exists() || mirror.length() != expectedSize || sha256Hex(mirror) != expectedSha256) {
        throw org.gradle.api.GradleException(
          "ERROR CRÍTICO DE SINCRONIZACIÓN: ${mirror.absolutePath} no coincide exactamente con ${apk.absolutePath}."
        )
      }
      logger.lifecycle(
        ">> [OUTPUT APK SYNC] Copiado ${apk.name} -> ${mirror.absolutePath} (${mirror.length()} bytes, SHA-256=${expectedSha256.take(12)}...)"
      )
    }

    logger.lifecycle(
      ">> [DOWNLOAD APK SYNC] Copiado ${apk.name} -> ${dest.absolutePath} (${dest.length()} bytes, SHA-256=${expectedSha256.take(12)}...)"
    )
  }
}

@UntrackedTask(because = "Certifies after every build that retroemu.apk exists in root, matches the latest built APK and version, and contains all required cores and systems")
abstract class CertifyRootApkTask : DefaultTask() {

  @get:InputDirectory
  abstract val inputDir: DirectoryProperty

  @get:org.gradle.api.tasks.Internal
  abstract val targetFile: RegularFileProperty

  @get:org.gradle.api.tasks.Input
  abstract val requiredCores: org.gradle.api.provider.ListProperty<String>

  @get:org.gradle.api.tasks.Input
  abstract val expectedApplicationId: org.gradle.api.provider.Property<String>

  @get:org.gradle.api.tasks.Input
  abstract val expectedVersionCode: org.gradle.api.provider.Property<Int>

  @get:org.gradle.api.tasks.Input
  abstract val expectedVersionName: org.gradle.api.provider.Property<String>

  private fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
      val buffer = ByteArray(64 * 1024)
      while (true) {
        val read = input.read(buffer)
        if (read <= 0) break
        digest.update(buffer, 0, read)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  private fun containsBytes(haystack: ByteArray, needle: ByteArray): Boolean {
    if (needle.isEmpty() || haystack.size < needle.size) return false
    outer@ for (i in 0..(haystack.size - needle.size)) {
      for (j in needle.indices) {
        if (haystack[i + j] != needle[j]) continue@outer
      }
      return true
    }
    return false
  }

  @TaskAction
  fun certify() {
    val srcDir = inputDir.get().asFile
    val rootApk = targetFile.get().asFile
    val expAppId = expectedApplicationId.get()
    val expVersionCode = expectedVersionCode.get()
    val expVersionName = expectedVersionName.get()

    // 1. Certify retroemu.apk exists in project root
    if (!rootApk.exists() || !rootApk.isFile || !rootApk.canRead() || rootApk.length() < 1_000_000L) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: No existe un APK válido en la raíz (${rootApk.absolutePath}, size=${if (rootApk.exists()) rootApk.length() else -1})."
      )
    }

    // 2. Certify output-metadata.json matches the latest Gradle versionCode, versionName and applicationId
    val metadataFile = File(srcDir, "output-metadata.json")
    if (!metadataFile.exists()) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: Falta ${metadataFile.absolutePath} para certificar la versión compilada."
      )
    }
    val metadataText = metadataFile.readText()
    val builtAppId = Regex("\"applicationId\"\\s*:\\s*\"([^\"]+)\"").find(metadataText)?.groupValues?.getOrNull(1)
    val builtVersionCode = Regex("\"versionCode\"\\s*:\\s*(\\d+)").find(metadataText)?.groupValues?.getOrNull(1)?.toIntOrNull()
    val builtVersionName = Regex("\"versionName\"\\s*:\\s*\"([^\"]+)\"").find(metadataText)?.groupValues?.getOrNull(1)
    val builtApkName = Regex("\"outputFile\"\\s*:\\s*\"([^\"]+\\.apk)\"").find(metadataText)?.groupValues?.getOrNull(1)
      ?: "app-debug.apk"

    if (builtAppId != expAppId || builtVersionCode != expVersionCode || builtVersionName != expVersionName) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: Versión desfasada en output-metadata.json. " +
          "Esperado: $expAppId v$expVersionName (code $expVersionCode), " +
          "Encontrado: $builtAppId v$builtVersionName (code $builtVersionCode)."
      )
    }

    // 3. Certify byte-for-byte SHA-256 and size parity between root APK and freshly compiled APK
    val builtApk = File(srcDir, builtApkName)
    if (!builtApk.exists()) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: No se encontró el APK fuente ${builtApk.absolutePath}."
      )
    }
    val builtSha256 = sha256Hex(builtApk)
    val rootSha256 = sha256Hex(rootApk)
    if (rootApk.length() != builtApk.length() || rootSha256 != builtSha256) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: ${rootApk.name} en la raíz NO coincide con la última compilación " +
          "(root=${rootApk.length()}B/${rootSha256.take(12)} vs build=${builtApk.length()}B/${builtSha256.take(12)})."
      )
    }
    if (rootApk.lastModified() + 2_000L < builtApk.lastModified()) {
      throw org.gradle.api.GradleException(
        "CERTIFICACIÓN FALLIDA: ${rootApk.name} en la raíz es anterior al último APK compilado."
      )
    }

    // 4. Inspect the actual retroemu.apk in root: binary AndroidManifest.xml, cores, DEX systems, and assets
    val required = requiredCores.get()
    ZipFile(rootApk).use { zip ->
      val manifestEntry = zip.getEntry("AndroidManifest.xml")
        ?: throw org.gradle.api.GradleException("CERTIFICACIÓN FALLIDA: ${rootApk.name} no contiene AndroidManifest.xml.")
      val manifestBytes = zip.getInputStream(manifestEntry).use { it.readBytes() }
      val hasVersionNameInManifest =
        containsBytes(manifestBytes, expVersionName.toByteArray(Charsets.UTF_8)) ||
          containsBytes(manifestBytes, expVersionName.toByteArray(Charsets.UTF_16LE))
      val hasAppIdInManifest =
        containsBytes(manifestBytes, expAppId.toByteArray(Charsets.UTF_8)) ||
          containsBytes(manifestBytes, expAppId.toByteArray(Charsets.UTF_16LE))
      if (!hasVersionNameInManifest || !hasAppIdInManifest) {
        throw org.gradle.api.GradleException(
          "CERTIFICACIÓN FALLIDA: AndroidManifest.xml dentro de ${rootApk.name} no certifica $expAppId v$expVersionName."
        )
      }

      val missingInApk = required.filter { coreName ->
        val entry = zip.getEntry("lib/arm64-v8a/$coreName")
        entry == null || entry.size < 50_000L
      }
      if (missingInApk.isNotEmpty()) {
        throw org.gradle.api.GradleException(
          "CERTIFICACIÓN FALLIDA: ${rootApk.name} no incluye los núcleos obligatorios: ${missingInApk.joinToString(", ")}"
        )
      }

      val requiredSystemsInDex = listOf(
        "Mega Drive MSU (CD Audio)",
        "Nintendo Satellaview",
        "Sufami Turbo",
        "PC Engine CD / TurboGrafx-CD"
      )
      val foundSystems = mutableSetOf<String>()
      val dexEntries = zip.entries().asSequence().filter { it.name.endsWith(".dex") }.toList()
      if (dexEntries.isEmpty()) {
        throw org.gradle.api.GradleException("CERTIFICACIÓN FALLIDA: ${rootApk.name} no contiene archivos .dex.")
      }
      for (dexEntry in dexEntries) {
        val bytes = zip.getInputStream(dexEntry).use { it.readBytes() }
        val text = String(bytes, Charsets.ISO_8859_1)
        for (sysName in requiredSystemsInDex) {
          if (text.contains(sysName)) {
            foundSystems.add(sysName)
          }
        }
        if (foundSystems.size == requiredSystemsInDex.size) break
      }
      val missingSystemsInDex = requiredSystemsInDex.filterNot { it in foundSystems }
      if (missingSystemsInDex.isNotEmpty()) {
        throw org.gradle.api.GradleException(
          "CERTIFICACIÓN FALLIDA: ${rootApk.name} no incluye los sistemas obligatorios en DEX: ${missingSystemsInDex.joinToString(", ")}"
        )
      }

      if (zip.getEntry("assets/sufami_bezels.txt") == null) {
        throw org.gradle.api.GradleException(
          "CERTIFICACIÓN FALLIDA: Falta assets/sufami_bezels.txt dentro de ${rootApk.name}."
        )
      }
    }

    val spainTime = ZonedDateTime.now(ZoneId.of("Europe/Madrid"))
    val formattedTime = spainTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss 'CEST/CET'"))
    logger.lifecycle(
      ">> [ROOT APK CERTIFIED - v$expVersionName (code $expVersionCode) - Hora España: $formattedTime] " +
        "OK: ${rootApk.absolutePath} (${rootApk.length()} bytes | SHA-256=${rootSha256.take(16)}... | " +
        "appId=$expAppId | ${required.size}/${required.size} cores)"
    )
  }
}

val copyApkToRoot = tasks.register<CopyApkTask>("copyApkToRoot") {
  description = "Copies the freshly built debug APK atomically to download/retroemu.apk and output/retroemu.apk"
  inputDir.set(layout.buildDirectory.dir("outputs/apk/debug"))
  rootProjectDir.set(rootProject.layout.projectDirectory)
  targetFile.set(rootProject.layout.projectDirectory.file("download/retroemu.apk"))
  mirrorTargetFile.set(rootProject.layout.projectDirectory.file("output/retroemu.apk"))
  mustRunAfter("packageDebug", "createDebugApkListingFileRedirect", "assembleDebug")
}

val certifyRootApk = tasks.register<CertifyRootApkTask>("certifyRootApk") {
  description = "Certifies that download/retroemu.apk exists, matches the latest build SHA-256 and version, and contains all cores"
  inputDir.set(layout.buildDirectory.dir("outputs/apk/debug"))
  targetFile.set(rootProject.layout.projectDirectory.file("download/retroemu.apk"))
  requiredCores.set(mandatoryLibretroCores)
  expectedApplicationId.set(android.defaultConfig.applicationId ?: "com.retroemudx.app")
  expectedVersionCode.set(android.defaultConfig.versionCode ?: 1)
  expectedVersionName.set(android.defaultConfig.versionName ?: "1.0.0")
  dependsOn(copyApkToRoot)
  mustRunAfter("packageDebug", "createDebugApkListingFileRedirect", "assembleDebug", copyApkToRoot)
}

tasks.register("syncRootApk") {
  description = "Builds debug APK, syncs download/retroemu.apk, and certifies it matches the latest version"
  dependsOn("assembleDebug", certifyRootApk)
}

tasks.matching {
  it.name in setOf("assembleDebug", "packageDebug", "assemble", "build")
}.configureEach {
  finalizedBy(certifyRootApk)
}





