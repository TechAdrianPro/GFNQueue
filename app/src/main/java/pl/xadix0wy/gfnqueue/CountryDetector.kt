package pl.xadix0wy.gfnqueue

import android.content.res.Resources
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class CountryDetector {
    fun detect(): List<String> {
        val countries = mutableListOf<String>()
        detectIpCountry()?.let { countries += it }
        val systemCountry = Resources.getSystem().configuration.locales.get(0).country
            .takeIf { it.length == 2 }
            ?.uppercase(Locale.ROOT)
        if (systemCountry != null && systemCountry !in countries) countries += systemCountry
        return countries
    }

    private fun detectIpCountry(): String? {
        val connection = URL(IP_GEOLOCATION_URL).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() } ?: return null
            if (responseCode !in 200..299) return null
            val root = JSONObject(response)
            if (!root.optBoolean("success", false)) return null
            root.optString("country_code")
                .takeIf { it.length == 2 }
                ?.uppercase(Locale.ROOT)
        } catch (error: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val IP_GEOLOCATION_URL = "https://ipwho.is/"
    }
}
