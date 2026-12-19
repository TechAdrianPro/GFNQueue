package pl.xadix0wy.gfnqueue

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class QueueSnapshot(
    val region: String,
    val serverId: String,
    val queuePosition: Int,
    val etaSeconds: Long,
    val updatedAt: Long,
    val distanceKm: Int?,
)

class QueueRepository {
    fun fetch(region: String): QueueSnapshot = synchronized(cacheLock) {
        val option = ServerRegions.find(region)
        val cacheKey = option.id
        val now = System.currentTimeMillis()
        val cached = cache[cacheKey]
        if (cached != null && now - cached.cachedAt < CACHE_TTL_MS) {
            return@synchronized cached.snapshot
        }
        val snapshot = fetchFromApi(option)
        cache[cacheKey] = CachedSnapshot(snapshot, System.currentTimeMillis())
        snapshot
    }

    private fun fetchFromApi(option: ServerRegion): QueueSnapshot {
        val connection = URL(API_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (responseCode !in 200..299) throw IOException("HTTP $responseCode")

            val root = JSONObject(response)
            if (!root.optBoolean("status", false)) throw IOException("API returned an error")
            val data = root.optJSONObject("data") ?: throw IOException("Missing queue data")
            val now = System.currentTimeMillis() / 1000L
            val keys = data.keys()
            val candidates = mutableListOf<QueueSnapshot>()

            while (keys.hasNext()) {
                val serverId = keys.next()
                val item = data.optJSONObject(serverId) ?: continue
                if (!option.matches(serverId, item.optString("Region"))) continue
                val updatedAt = item.optLong("Last Updated", 0L)
                if (updatedAt <= 0L || now - updatedAt > FRESH_WINDOW_SECONDS || updatedAt > now + 300L) continue
                val position = item.optInt("QueuePosition", -1)
                if (position < 0) continue
                val rawEta = item.optLong("eta", -1L)
                val etaSeconds = if (rawEta >= 0L) rawEta / 1000L else estimateEta(position)
                candidates += QueueSnapshot(
                    region = option.id,
                    serverId = serverId,
                    queuePosition = position,
                    etaSeconds = etaSeconds,
                    updatedAt = updatedAt,
                    distanceKm = ServerGeo.distanceFromPoland(serverId),
                )
            }

            return selectBestServer(candidates, option)
                ?: throw IOException("No fresh servers for ${option.id}")
        } finally {
            connection.disconnect()
        }
    }

    private fun selectBestServer(candidates: List<QueueSnapshot>, option: ServerRegion): QueueSnapshot? {
        if (candidates.isEmpty()) return null
        if (option.preferFastest) {
            return candidates.minWithOrNull(
                compareBy<QueueSnapshot> { it.etaSeconds }
                    .thenBy { it.queuePosition }
                    .thenBy { it.distanceKm ?: Int.MAX_VALUE }
            )
        }
        val minQueue = candidates.minOf { it.queuePosition }
        val tolerance = maxOf(3, minQueue / 10)
        val nearBest = candidates.filter { it.queuePosition <= minQueue + tolerance }
        return nearBest.minWithOrNull(
            compareBy<QueueSnapshot> { it.distanceKm ?: Int.MAX_VALUE }
                .thenBy { it.queuePosition }
        )
    }

    private fun estimateEta(position: Int): Long =
        120L + if (position < 100) 6L * position else 25L * position

    private data class CachedSnapshot(val snapshot: QueueSnapshot, val cachedAt: Long)

    private companion object {
        const val API_URL = "https://api.printedwaste.com/gfn/queue/"
        const val FRESH_WINDOW_SECONDS = 30L * 60L
        const val CACHE_TTL_MS = 10_000L
        val cacheLock = Any()
        val cache = mutableMapOf<String, CachedSnapshot>()
    }
}
