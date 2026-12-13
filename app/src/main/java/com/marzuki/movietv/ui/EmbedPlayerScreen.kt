package com.marzuki.movietv.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.marzuki.movietv.data.AppSettings
import com.marzuki.movietv.data.CatalogRepository
import com.marzuki.movietv.data.CognitiveEngine
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.ui.theme.MarzukiText
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import kotlinx.coroutines.delay
import java.net.InetAddress
import java.net.ServerSocket

/**
 * Memutar video di dalam aplikasi memakai IFrame API resmi YouTube.
 * HTML disajikan dari server lokal 127.0.0.1 supaya YouTube menerima HTTP Referer
 * yang valid (tanpa Referer, embed menolak tampil dengan error 153).
 *
 * Saat satu video selesai (event ENDED), video berikutnya dari antrean kategori
 * yang sama diputar otomatis tanpa keluar dari layar penuh.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbedPlayerScreen(
    movie: Movie,
    upNext: List<Movie> = emptyList(),
    onExit: (Movie) -> Unit,
) {
    val context = LocalContext.current
    val initialId = remember(movie.id) { movie.videoUri.removePrefix("youtube:") }
    var current by remember(movie.id) { mutableStateOf(movie) }
    var queue by remember(movie.id) { mutableStateOf<List<Movie>>(emptyList()) }

    // Antrean autoplay: dari baris/kategori yang diputar, atau dihitung dari
    // kategori film yang sedang dimainkan bila pemanggil tidak memberi antrean.
    LaunchedEffect(movie.id) {
        CognitiveEngine.markWatched(context, movie)
        val provided = upNext.filter {
            it.id != movie.id && it.source == Movie.Source.YOUTUBE
        }
        queue = if (provided.isNotEmpty()) {
            CognitiveEngine.dedupe(provided)
        } else {
            val rows = runCatching {
                CatalogRepository(context).loadCatalog(
                    includeLocal = false,
                    onlyRecent = AppSettings(context).onlyRecent,
                )
            }.getOrDefault(emptyList())
            CognitiveEngine.rankedByCategory(
                context,
                movie,
                rows.flatMap { it.items }.filter { it.source == Movie.Source.YOUTUBE },
            )
        }
    }

    val server = remember(initialId) { LocalHtmlServer(playerHtml(initialId)) }

    // Jembatan JS -> Kotlin: dipanggil saat video selesai, lalu lompat ke antrean.
    val advanceHolder = remember { AdvanceHolder() }
    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 11; Smart TV) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
            addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun onEnded() {
                        post { advanceHolder.fn() }
                    }
                },
                "AndroidBridge",
            )
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                    Log.d("MarzukiTV", "web-console: ${message.message()} @${message.lineNumber()}")
                    return true
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val url = request.url.toString()
                    // Jangan pernah menavigasi keluar dari halaman pemutar.
                    return !url.startsWith("http://127.0.0.1:") &&
                        !url.startsWith("https://www.youtube.com/embed/")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    Log.d("MarzukiTV", "web-loaded: $url")
                }

                override fun onReceivedError(
                    view: WebView,
                    request: WebResourceRequest,
                    error: WebResourceError,
                ) {
                    Log.e(
                        "MarzukiTV",
                        "web-error: ${error.errorCode} ${error.description} ${request.url}",
                    )
                }
            }
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            loadUrl("http://127.0.0.1:${server.port}/")
            requestFocus()
        }
    }

    // Diperbarui tiap recompose supaya jembatan JS selalu memakai antrean terbaru.
    advanceHolder.fn = {
        val next = queue.firstOrNull()
        if (next != null) {
            queue = queue.drop(1)
            current = next
            CognitiveEngine.markWatched(context, next)
            val nextId = next.videoUri.removePrefix("youtube:")
            webView.evaluateJavascript("loadNext('$nextId')", null)
        }
    }

    // Cadangan: bila IFrame API gagal dimuat, suntikkan iframe embed biasa.
    LaunchedEffect(Unit) {
        delay(6000)
        webView.evaluateJavascript("window.__ytReady ? 'ok' : 'no'") { result ->
            if (result != "\"ok\"") {
                val id = initialId
                webView.evaluateJavascript(
                    "document.body.innerHTML='<iframe src=\"https://www.youtube.com/embed/" +
                        id +
                        "?autoplay=1&playsinline=1&controls=1&rel=0&modestbranding=1&fs=1\" " +
                        "allow=\"autoplay; encrypted-media; picture-in-picture; fullscreen\" " +
                        "allowfullscreen style=\"position:absolute;inset:0;width:100%;height:100%;border:0\"></iframe>'",
                    null,
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webView.removeJavascriptInterface("AndroidBridge")
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
            server.close()
        }
    }

    BackHandler { onExit(current) }

    Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(start = 28.dp, top = 22.dp),
        ) {
            Text(
                text = current.title,
                style = MaterialTheme.typography.titleMedium,
                color = MarzukiText,
                maxLines = 1,
            )
            val nextTitle = queue.firstOrNull()?.title
            if (nextTitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Berikutnya: $nextTitle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MarzukiTextDim,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = "Tekan Kembali untuk keluar",
            style = MaterialTheme.typography.labelMedium,
            color = MarzukiTextDim,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )

        // Watermark mengambang pojok kanan atas, margin aman dari tepi layar.
        FloatingBrandMark(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20.dp, end = 24.dp),
        )
    }
}

private class AdvanceHolder {
    var fn: () -> Unit = {}
}

/** Server HTTP kecil di 127.0.0.1: menyajikan satu halaman HTML pemutar. */
private class LocalHtmlServer(private val html: String) {
    private val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
    val port: Int = socket.localPort

    private val thread = Thread {
        try {
            while (!socket.isClosed) {
                val client = socket.accept()
                client.use {
                    val body = html.toByteArray(Charsets.UTF_8)
                    val header = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: text/html; charset=utf-8\r\n")
                        append("Content-Length: ${body.size}\r\n")
                        append("Cache-Control: no-store\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    val out = it.getOutputStream()
                    out.write(header.toByteArray(Charsets.US_ASCII))
                    out.write(body)
                    out.flush()
                }
            }
        } catch (error: Exception) {
            Log.d("MarzukiTV", "local-server-stop: ${error.message}")
        }
    }.apply {
        isDaemon = true
        start()
    }

    fun close() {
        runCatching { socket.close() }
        runCatching { thread.interrupt() }
    }
}

private fun playerHtml(videoId: String): String = """
    <!DOCTYPE html>
    <html>
    <head>
      <meta charset="utf-8">
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html, body { margin: 0; padding: 0; height: 100%; background: #000; overflow: hidden; }
        #player { position: absolute; top: 0; left: 0; width: 100%; height: 100%; }
        #player iframe { width: 100% !important; height: 100% !important; border: 0; }
      </style>
      <script src="https://www.youtube.com/iframe_api"></script>
    </head>
    <body>
      <div id="player"></div>
      <script>
        var player = null;
        function onYouTubeIframeAPIReady() {
          player = new YT.Player('player', {
            videoId: '$videoId',
            playerVars: {
              autoplay: 1, playsinline: 1, controls: 1, rel: 0,
              modestbranding: 1, enablejsapi: 1, fs: 1, hl: 'id'
            },
            events: {
              onReady: function(e) {
                window.__ytReady = true;
                e.target.playVideo();
              },
              onStateChange: function(e) {
                if (e.data === 0 && window.AndroidBridge) { AndroidBridge.onEnded(); }
              }
            }
          });
        }
        function loadNext(id) {
          if (player && player.loadVideoById) { player.loadVideoById(id); }
        }
      </script>
    </body>
    </html>
""".trimIndent()
