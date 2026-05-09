package com.media.downloader.feature.pasteurl.domain.service

import dev.zacsweers.metro.Inject
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream

@Inject
class AndroidNewPipeDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doInput = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept-Encoding", "gzip, deflate")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            request.headers().forEach { (key, values) ->
                values.forEach { value ->
                    addRequestProperty(key, value)
                }
            }
            val body = request.dataToSend()
            if (body != null) {
                doOutput = true
                outputStream.use { output ->
                    output.write(body)
                }
            }
        }

        val responseCode = connection.responseCode
        val responseBody = readResponseBytes(connection)
        val responseHeaders = connection.headerFields
            .filterKeys { it != null }
            .mapValues { (_, values) -> values.orEmpty() }
        return Response(
            responseCode,
            connection.responseMessage.orEmpty(),
            responseHeaders,
            responseBody,
            connection.url.toString(),
        )
    }

    private fun readResponseBytes(connection: HttpURLConnection): String {
        val stream = connection.errorStream ?: connection.inputStream ?: return ""
        val decodedStream = when (connection.contentEncoding?.lowercase()) {
            "gzip" -> GZIPInputStream(stream)
            "deflate" -> InflaterInputStream(stream)
            else -> stream
        }
        val charset = connection.contentType
            ?.substringAfter("charset=", "")
            ?.takeIf { it.isNotBlank() }
            ?.let(Charset::forName)
            ?: Charsets.UTF_8
        return decodedStream.use { input ->
            BufferedReader(InputStreamReader(input, charset)).use { reader ->
                reader.readText()
            }
        }
    }

    private companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; MediaDownloader) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Mobile Safari/537.36"
    }
}
