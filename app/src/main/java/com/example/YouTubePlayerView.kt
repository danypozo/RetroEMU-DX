package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Extracts a clean 11-character YouTube video ID from various URL formats:
 * - https://www.youtube.com/watch?v=VIDEO_ID
 * - https://www.youtube.com/embed/VIDEO_ID
 * - https://youtu.be/VIDEO_ID
 * - https://www.youtube-nocookie.com/embed/VIDEO_ID
 * - Plain video ID
 */
fun extractYouTubeVideoId(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.contains("/embed/") -> {
            trimmed.substringAfter("/embed/").substringBefore("?").substringBefore("&").substringBefore("\"").substringBefore("'").trim()
        }
        trimmed.contains("v=") -> {
            trimmed.substringAfter("v=").substringBefore("&").substringBefore("?").substringBefore("\"").trim()
        }
        trimmed.contains("youtu.be/") -> {
            trimmed.substringAfter("youtu.be/").substringBefore("?").substringBefore("&").substringBefore("\"").trim()
        }
        trimmed.length in 10..15 && !trimmed.contains("/") && !trimmed.contains(".") -> {
            trimmed
        }
        else -> trimmed
    }
}

/**
 * Builds HTML with direct 100vw/100vh iframe layout to prevent 0-height collapses
 * and ensure hardware-accelerated video surfaces composite correctly.
 * Uses official youtube-nocookie embed domain which allows clean embedding without Error 152/153.
 */
fun buildYouTubeEmbedHtml(
    videoId: String,
    autoPlay: Boolean = true,
    showControls: Boolean = true,
    startSeconds: Int = 0
): String {
    val playParam = if (autoPlay) "1" else "0"
    val controlsParam = if (showControls) "1" else "0"
    val startParam = if (startSeconds > 0) "&start=$startSeconds" else ""
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * {
                    margin: 0;
                    padding: 0;
                    box-sizing: border-box;
                }
                html, body {
                    width: 100vw;
                    height: 100vh;
                    margin: 0;
                    padding: 0;
                    overflow: hidden;
                    background-color: #000000;
                }
                iframe {
                    display: block;
                    width: 100vw;
                    height: 100vh;
                    border: 0;
                }
            </style>
        </head>
        <body>
            <iframe
                id="ytplayer"
                src="https://www.youtube-nocookie.com/embed/$videoId?autoplay=$playParam$startParam&mute=0&playsinline=1&rel=0&controls=$controlsParam&modestbranding=1&iv_load_policy=3&enablejsapi=1"
                frameborder="0"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                allowfullscreen>
            </iframe>
            <script>
                var frame = document.getElementById('ytplayer');
                window.addEventListener('message', function(event) {
                    try {
                        var data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
                        if (data && data.info && typeof data.info.currentTime === 'number') {
                            if (window.AndroidApp && window.AndroidApp.onVideoProgress) {
                                window.AndroidApp.onVideoProgress(data.info.currentTime);
                            }
                        }
                    } catch (e) {}
                });
                setInterval(function() {
                    try {
                        if (frame && frame.contentWindow) {
                            frame.contentWindow.postMessage(JSON.stringify({event: 'listening'}), '*');
                        }
                    } catch (e) {}
                }, 1000);
            </script>
        </body>
        </html>
    """.trimIndent()
}

class YouTubeWebAppInterface(
    private val onProgress: ((Float) -> Unit)?
) {
    @android.webkit.JavascriptInterface
    fun onVideoProgress(seconds: Float) {
        onProgress?.invoke(seconds)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayerView(
    videoUrlOrId: String,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    showControls: Boolean = true,
    startSeconds: Int = 0,
    onCurrentTimeUpdate: ((Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val videoId = remember(videoUrlOrId) { extractYouTubeVideoId(videoUrlOrId) }
    val initialStart = remember(videoId) { startSeconds }
    val htmlContent = remember(videoId, autoPlay, showControls, initialStart) {
        buildYouTubeEmbedHtml(videoId, autoPlay, showControls, initialStart)
    }
    val playerKey = remember(videoId, autoPlay, showControls) { "$videoId|$autoPlay|$showControls" }
    val webViewRef = remember { arrayOfNulls<WebView>(1) }

    DisposableEffect(videoId) {
        onDispose {
            try {
                webViewRef[0]?.apply {
                    onPause()
                    stopLoading()
                    loadUrl("about:blank")
                    (parent as? ViewGroup)?.removeView(this)
                    destroy()
                }
                webViewRef[0] = null
            } catch (_: Exception) {}
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    webViewRef[0] = this
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    setLayerType(View.LAYER_TYPE_NONE, null)
                    setBackgroundColor(AndroidColor.BLACK)

                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false

                    try {
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                    } catch (_: Exception) {}

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = false
                        allowContentAccess = false
                        useWideViewPort = false
                        loadWithOverviewMode = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

                        val defaultUa = userAgentString
                        if (defaultUa.contains("; wv")) {
                            userAgentString = defaultUa.replace("; wv", "")
                        }
                    }

                    addJavascriptInterface(YouTubeWebAppInterface(onCurrentTimeUpdate), "AndroidApp")

                    webChromeClient = object : WebChromeClient() {
                        override fun getDefaultVideoPoster(): Bitmap? {
                            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url ?: return false
                            val uriStr = uri.toString()
                            // Block any internal WebView navigation to YouTube homepage or channel pages
                            if (!uriStr.startsWith("data:") && !uriStr.contains("youtube-nocookie.com/embed")) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    ctx.startActivity(intent)
                                } catch (_: Exception) {}
                                return true
                            }
                            return false
                        }
                    }
                    tag = playerKey
                    loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        htmlContent,
                        "text/html",
                        "utf-8",
                        null
                    )
                }
            },
            update = { webView ->
                webViewRef[0] = webView
                val loadedKey = webView.tag as? String
                if (loadedKey != playerKey) {
                    webView.tag = playerKey
                    webView.loadDataWithBaseURL(
                        "https://www.youtube-nocookie.com",
                        htmlContent,
                        "text/html",
                        "utf-8",
                        null
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
