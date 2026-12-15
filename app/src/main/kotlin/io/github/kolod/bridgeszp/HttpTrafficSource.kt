package io.github.kolod.bridgeszp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * One small GET with short timeouts and an ETag, so a busy server answers with an empty 304
 * most of the time and a slow one never blocks the app for long.
 */
class HttpTrafficSource(
    private val url: String = URL_LOCATIONS,
    private val userAgent: String,
) : TrafficSource {

    override suspend fun fetch(etag: String?): FetchResult = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", userAgent)
            if (etag != null) connection.setRequestProperty("If-None-Match", etag)

            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> FetchResult.NotModified
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                    FetchResult.Fresh(body, connection.getHeaderField("ETag"))
                }
                else -> throw IOException("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val URL_LOCATIONS = "https://digital.zp.gov.ua/hub/api/traffic/locations"
    }
}
