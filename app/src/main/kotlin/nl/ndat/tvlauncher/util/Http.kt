package nl.ndat.tvlauncher.util

import java.net.HttpURLConnection
import java.net.URL

private const val TIMEOUT_MS = 3_000
private const val MAX_BYTES = 64 * 1024

/**
 * GETs a small text/JSON resource with short timeouts. Blocking: call from Dispatchers.IO.
 * Throws on a non-200 answer or an absurdly large body (the home screen only reads tiny JSON documents).
 */
fun httpGetText(url: String): String {
	val connection = URL(url).openConnection() as HttpURLConnection
	try {
		connection.connectTimeout = TIMEOUT_MS
		connection.readTimeout = TIMEOUT_MS
		connection.instanceFollowRedirects = false
		check(connection.responseCode == 200) { "HTTP ${connection.responseCode} from $url" }
		connection.inputStream.use { input ->
			val buffer = ByteArray(MAX_BYTES + 1)
			var size = 0
			while (size < buffer.size) {
				val read = input.read(buffer, size, buffer.size - size)
				if (read < 0) break
				size += read
			}
			check(size <= MAX_BYTES) { "Response too large from $url" }
			return buffer.decodeToString(0, size)
		}
	} finally {
		connection.disconnect()
	}
}
