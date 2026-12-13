package com.marzuki.movietv.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object Http {
    fun get(url: String, timeoutMs: Int = 20000): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MarzukiTV/1.0 (Android TV)")
                setRequestProperty(
                    "Accept",
                    "application/json, application/xml, text/xml;q=0.9, */*;q=0.8",
                )
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use(BufferedReader::readText)
            } ?: ""
            if (code !in 200..299) throw IllegalStateException("HTTP $code dari server")
            return body
        } finally {
            connection?.disconnect()
        }
    }
}
