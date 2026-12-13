package com.marzuki.movietv.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.marzuki.movietv.data.Movie
import com.marzuki.movietv.ui.theme.MarzukiTextDim
import java.net.InetAddress
import java.net.ServerSocket

/**
 * Memutar video di dalam aplikasi memakai pemutar embed resmi YouTube (iframe).
 * HTML disajikan dari server lokal 127.0.0.1 supaya YouTube menerima HTTP Referer
 * yang valid (tanpa Referer, embed menolak tampil dengan error 153).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbedPlayerScreen(movie: Movie, onExit: () -> Unit) {
    BackHandler { onExit() }

    val context = LocalContext.current
    val videoId = movie.videoUri.removePrefix("youtube:")
    val server = remember(videoId) { LocalHtmlServer(playerHtml(videoId)) }
    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 11; Smart TV) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36"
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
                    // Jangan pernah menavigasi keluar dari halaman embed.
                    return !url.startsWith("http://127.0.0.1:") &&
                        !url.startsWith("https://www.youtube.com/embed/")
                }

                override fun onPageFinished(view: WebView, url: String) {
                    Log.d("MarzukiTV", "web-loaded: $url")
                    view.evaluateJavascript("document.body.innerText") { text ->
                        Log.d("MarzukiTV", "web-body: $text")
                    }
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

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.destroy()
            }
            server.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        Text(
            text = "Tekan Kembali untuk keluar",
            style = MaterialTheme.typography.labelMedium,
            color = MarzukiTextDim,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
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
      <meta name="viewport" content="width=device-width, initial-scale=1">
      <style>
        html, body { margin: 0; padding: 0; height: 100%; background: #000; overflow: hidden; }
        iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; border: 0; }
      </style>
    </head>
    <body>
      <iframe
        src="https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&controls=1&rel=0&modestbranding=1&enablejsapi=1&fs=1"
        title="Pemutar video"
        allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
        allowfullscreen></iframe>
    </body>
    </html>
""".trimIndent()
