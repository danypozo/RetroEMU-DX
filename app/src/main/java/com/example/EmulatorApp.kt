package com.example

import android.app.Application
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import okhttp3.OkHttpClient
import java.io.File
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class EmulatorApp : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        try {
            TelemetryLogger.init(this)
        } catch (e: Exception) {
            Log.e("EmulatorApp", "Failed to initialize TelemetryLogger", e)
        }

        try {
            val logosDir = File(filesDir, "logos")
            if (!logosDir.exists()) logosDir.mkdirs()
            val fondosDir = File(filesDir, "fondos")
            if (!fondosDir.exists()) fondosDir.mkdirs()
        } catch (e: Exception) {
            Log.e("RetroEMU", "Error al crear carpetas de medios", e)
        }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClientBuilder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val orig = chain.request()
                val host = orig.url.host.lowercase()
                val reqBuilder = orig.newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                    )
                    .header(
                        "Accept",
                        "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8"
                    )
                if (host.contains("wikimedia.org") || host.contains("wikipedia.org")) {
                    reqBuilder.header("Referer", "https://en.wikipedia.org/")
                }
                var currentReq = reqBuilder.build()
                var resp = chain.proceed(currentReq)
                var hops = 0
                while (hops < 2 && currentReq.url.host.equals("raw.githubusercontent.com", ignoreCase = true) && resp.isSuccessful) {
                    val ct = resp.header("Content-Type")?.lowercase() ?: ""
                    val cl = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (!ct.contains("text/plain") || (cl > 512L)) break
                    val pointer = try {
                        resp.peekBody(512L).string().trim()
                    } catch (_: Exception) {
                        ""
                    }
                    if (pointer.isBlank() || pointer.contains('\n') || pointer.contains('<') ||
                        (!pointer.endsWith(".png", true) && !pointer.endsWith(".jpg", true) &&
                            !pointer.endsWith(".jpeg", true) && !pointer.endsWith(".webp", true))
                    ) {
                        break
                    }
                    val currentUrlStr = currentReq.url.toString()
                    val encodedTarget = pointer.split("/").joinToString("/") { seg ->
                        if (seg == "." || seg == "..") seg else BoxartManager.encodeUrlPath(seg)
                    }
                    val resolvedStr = if (pointer.contains('/')) {
                        try {
                            java.net.URI(currentUrlStr).resolve(encodedTarget).toString()
                        } catch (_: Exception) {
                            "${currentUrlStr.substringBeforeLast('/')}/${BoxartManager.encodeUrlPath(pointer.substringAfterLast('/'))}"
                        }
                    } else {
                        "${currentUrlStr.substringBeforeLast('/')}/$encodedTarget"
                    }
                    if (resolvedStr == currentUrlStr) break
                    resp.close()
                    currentReq = currentReq.newBuilder().url(resolvedStr).build()
                    resp = chain.proceed(currentReq)
                    hops++
                }
                resp
            }

        try {
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                }
            )
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())
            okHttpClientBuilder.sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            okHttpClientBuilder.hostnameVerifier { _, _ -> true }
        } catch (_: Exception) {}

        val okHttpClient = okHttpClientBuilder.build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .components {
                add(coil.decode.SvgDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(100 * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .allowHardware(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }
}
