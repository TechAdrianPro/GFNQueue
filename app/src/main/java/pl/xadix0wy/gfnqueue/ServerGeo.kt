package pl.xadix0wy.gfnqueue

import android.content.Context
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object ServerGeo {
    private const val POLAND_LAT = 52.2297
    private const val POLAND_LON = 21.0122
    private const val EARTH_RADIUS_KM = 6371.0

    private data class Geo(val region: String, val location: String, val lat: Double, val lon: Double)

    private val servers = mapOf(
        "NP-WAW" to Geo("EU", "Polska", 52.2297, 21.0122),
        "NP-LON" to Geo("EU", "Wielka Brytania", 51.5074, -0.1278),
        "NP-LON-05" to Geo("EU", "Wielka Brytania 2", 51.5074, -0.1278),
        "NP-LON-06" to Geo("EU", "Wielka Brytania 2", 51.5074, -0.1278),
        "NP-LON-07" to Geo("EU", "Wielka Brytania 1", 51.5074, -0.1278),
        "NP-LON-08" to Geo("EU", "Wielka Brytania 1", 51.5074, -0.1278),
        "NP-AMS" to Geo("EU", "Holandia Północna", 52.3676, 4.9041),
        "NP-AMS-05" to Geo("EU", "Holandia Południowa", 52.3676, 4.9041),
        "NP-AMS-07" to Geo("EU", "Holandia Południowa", 52.3676, 4.9041),
        "NP-FRK" to Geo("EU", "Niemcy", 50.1109, 8.6821),
        "NP-PAR" to Geo("EU", "Francja", 48.8566, 2.3522),
        "NP-PAR-04" to Geo("EU", "Francja 2", 48.8566, 2.3522),
        "NP-PAR-05" to Geo("EU", "Francja 1", 48.8566, 2.3522),
        "NP-PAR-06" to Geo("EU", "Francja 1", 48.8566, 2.3522),
        "NP-PAR-07" to Geo("EU", "Francja 1", 48.8566, 2.3522),
        "NP-STH" to Geo("EU", "Szwecja", 59.3293, 18.0686),
        "NP-SOF" to Geo("EU", "Bułgaria", 42.6977, 23.3219),
        "NP-DAL" to Geo("US", "Teksas", 32.7767, -96.7970),
        "NP-ASH" to Geo("US", "Wirginia", 39.0438, -77.4874),
        "NP-CHI" to Geo("US", "Illinois", 41.8781, -87.6298),
        "NP-NWK" to Geo("US", "New Jersey", 40.7357, -74.1724),
        "NP-PDX" to Geo("US", "Oregon", 45.5152, -122.6784),
        "NP-ATL" to Geo("US", "Georgia (USA)", 33.7490, -84.3880),
        "NP-MIA" to Geo("US", "Floryda", 25.7617, -80.1918),
        "NP-LAX" to Geo("US", "Kalifornia Południowa", 34.0522, -118.2437),
        "NP-PHX" to Geo("US", "Arizona", 33.4484, -112.0740),
        "NP-SJC6" to Geo("US", "Kalifornia Północna", 37.3382, -121.8863),
        "NP-YYZ" to Geo("CA", "Ontario", 43.6532, -79.3832),
        "NP-MON" to Geo("CA", "Quebec", 45.5019, -73.5674),
        "NP-TYO" to Geo("JP", "Japonia", 35.6762, 139.6503),
        "NP-BOM" to Geo("IN", "Mumba", 19.0760, 72.8777),
        "NPA-GKR-SEL" to Geo("KR", "Korea Południowa", 37.5665, 126.9780),
        "NPA-BPC-BKK" to Geo("THAI", "Tajlandia", 13.7563, 100.5018),
        "NPA-YES-KUL" to Geo("MY", "Malezja", 3.1390, 101.6869),
    )

    private val locationResources = mapOf(
        "Polska" to R.string.location_poland,
        "Wielka Brytania" to R.string.location_united_kingdom,
        "Wielka Brytania 1" to R.string.location_united_kingdom_1,
        "Wielka Brytania 2" to R.string.location_united_kingdom_2,
        "Holandia Północna" to R.string.location_netherlands_north,
        "Holandia Południowa" to R.string.location_netherlands_south,
        "Niemcy" to R.string.location_germany,
        "Francja" to R.string.location_france,
        "Francja 1" to R.string.location_france_1,
        "Francja 2" to R.string.location_france_2,
        "Szwecja" to R.string.location_sweden,
        "Bułgaria" to R.string.location_bulgaria,
        "Teksas" to R.string.location_texas,
        "Wirginia" to R.string.location_virginia,
        "Illinois" to R.string.location_illinois,
        "New Jersey" to R.string.location_new_jersey,
        "Oregon" to R.string.location_oregon,
        "Georgia (USA)" to R.string.location_georgia_us,
        "Floryda" to R.string.location_florida,
        "Kalifornia Południowa" to R.string.location_california_south,
        "Arizona" to R.string.location_arizona,
        "Kalifornia Północna" to R.string.location_california_north,
        "Ontario" to R.string.location_ontario,
        "Quebec" to R.string.location_quebec,
        "Japonia" to R.string.location_japan,
        "Mumba" to R.string.location_mumbai,
        "Korea Południowa" to R.string.location_south_korea,
        "Tajlandia" to R.string.location_thailand,
        "Malezja" to R.string.location_malaysia,
    )

    fun locationFromServer(context: Context, serverId: String): String {
        val location = servers[serverKey(serverId)]?.location
            ?: return context.getString(R.string.location_unknown)
        val resource = locationResources[location] ?: return context.getString(R.string.location_unknown)
        return context.getString(resource)
    }

    fun distanceFromPoland(serverId: String): Int? {
        val geo = servers[serverKey(serverId)] ?: return null
        return distanceFromPoland(geo.lat, geo.lon)
    }

    fun regionDistanceRange(selectionId: String): Pair<Int, Int>? {
        val option = ServerRegions.find(selectionId)
        val distances = servers.filter { (serverKey, geo) ->
            option.matches(serverKey, geo.region)
        }.values.map { distanceFromPoland(it.lat, it.lon) }
        if (distances.isEmpty()) return null
        val min = distances.minOrNull() ?: return null
        val max = distances.maxOrNull() ?: return null
        return min to max
    }

    private fun serverKey(serverId: String): String = when {
        serverId.startsWith("NP-AMS-05") -> "NP-AMS-05"
        serverId.startsWith("NP-AMS-07") -> "NP-AMS-07"
        serverId.startsWith("NP-LON-05") -> "NP-LON-05"
        serverId.startsWith("NP-LON-06") -> "NP-LON-06"
        serverId.startsWith("NP-LON-07") -> "NP-LON-07"
        serverId.startsWith("NP-LON-08") -> "NP-LON-08"
        serverId.startsWith("NP-PAR-04") -> "NP-PAR-04"
        serverId.startsWith("NP-PAR-05") -> "NP-PAR-05"
        serverId.startsWith("NP-PAR-06") -> "NP-PAR-06"
        serverId.startsWith("NP-PAR-07") -> "NP-PAR-07"
        serverId.startsWith("NPA-BPC") -> "NPA-BPC-BKK"
        serverId.startsWith("NPA-GKR") -> "NPA-GKR-SEL"
        serverId.startsWith("NPA-YES") -> "NPA-YES-KUL"
        else -> serverId.split("-").take(2).joinToString("-")
    }

    private fun distanceFromPoland(lat: Double, lon: Double): Int {
        val lat1 = Math.toRadians(POLAND_LAT)
        val lat2 = Math.toRadians(lat)
        val deltaLat = Math.toRadians(lat - POLAND_LAT)
        val deltaLon = Math.toRadians(lon - POLAND_LON)
        val a = sin(deltaLat / 2) * sin(deltaLat / 2) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        val distance = 2 * EARTH_RADIUS_KM * asin(sqrt(a))
        return kotlin.math.round(distance / 10.0).toInt() * 10
    }
}
