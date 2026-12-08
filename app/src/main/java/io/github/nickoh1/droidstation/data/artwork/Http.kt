package io.github.nickoh1.droidstation.data.artwork

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A web server's answer: the status code (200 = OK, 404 = not found...) and the body. */
class HttpResponse(val code: Int, val body: ByteArray) {
    val text: String get() = body.toString(Charsets.UTF_8)
}

/**
 * Downloads [url]. Blocks the thread until done, so only call it from a
 * background thread (Dispatchers.IO).
 *
 * HttpURLConnection is built into Android, so no extra library is needed
 * for simple requests like these.
 *
 * @throws IOException if there's no connection or the server doesn't answer.
 */
@Throws(IOException::class)
fun httpGet(url: String): HttpResponse {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        // GitHub's API refuses requests without a User-Agent (the app's name).
        connection.setRequestProperty("User-Agent", "DroidStation")
        val code = connection.responseCode
        // Error answers come on a different stream than normal ones.
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.use { it.readBytes() } ?: ByteArray(0)
        return HttpResponse(code, body)
    } finally {
        connection.disconnect()
    }
}

/**
 * Downloads [url] as a stream and hands it to [read] while it arrives,
 * instead of collecting the whole body in memory first. For big files, like
 * the 90 MB Switch game list. Returns null if the server didn't answer 200.
 *
 * Android asks for compressed (gzip) data by itself and unpacks it as it
 * reads, so far less than the full size goes over the network.
 *
 * @throws IOException if there's no connection or it breaks off.
 */
@Throws(IOException::class)
fun <T> httpStream(url: String, read: (InputStream) -> T): T? {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "DroidStation")
        if (connection.responseCode != 200) return null
        return connection.inputStream.use(read)
    } finally {
        connection.disconnect()
    }
}

/** Downloads a picture: its bytes, or null if the server doesn't have it. */
@Throws(IOException::class)
fun downloadImage(url: String): ByteArray? = httpGet(url).takeIf { it.code == 200 }?.body

/**
 * Builds "base?a=1&b=two%20words" from name/value pairs. URL-encoding makes
 * spaces, "&" and other special characters safe inside a web address.
 */
internal fun buildUrl(base: String, params: List<Pair<String, String>>): String =
    base + "?" + params.joinToString("&") { (name, value) ->
        URLEncoder.encode(name, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
