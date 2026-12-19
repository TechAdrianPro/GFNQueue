package pl.xadix0wy.gfnqueue

data class ServerRegion(
    val id: String,
    val nameRes: Int,
    val apiRegions: Set<String>,
    val serverPrefixes: Set<String> = emptySet(),
    val preferFastest: Boolean = false,
) {
    constructor(
        id: String,
        nameRes: Int,
        apiRegion: String,
        serverPrefix: String? = null,
        preferFastest: Boolean = false,
    ) : this(
        id,
        nameRes,
        setOf(apiRegion),
        serverPrefix?.let { setOf(it) }.orEmpty(),
        preferFastest,
    )

    fun matches(serverId: String, apiRegion: String): Boolean =
        apiRegion in apiRegions &&
            (serverPrefixes.isEmpty() || serverPrefixes.any { serverId.startsWith(it) })
}

object ServerRegions {
    const val DEFAULT_ID = "EU"

    val options = listOf(
        ServerRegion("EU", R.string.region_eu, "EU", preferFastest = true),
        ServerRegion(
            id = "AMERICAS",
            nameRes = R.string.region_americas,
            apiRegions = setOf("US", "CA"),
            preferFastest = true,
        ),
        ServerRegion(
            id = "ASIA",
            nameRes = R.string.region_asia,
            apiRegions = setOf("JP", "IN", "KR", "THAI", "MY"),
            preferFastest = true,
        ),
        ServerRegion("PL", R.string.country_poland, "EU", "NP-WAW"),
        ServerRegion("DE", R.string.country_germany, "EU", "NP-FRK"),
        ServerRegion("FR", R.string.country_france, "EU", "NP-PAR"),
        ServerRegion("GB", R.string.country_united_kingdom, "EU", "NP-LON"),
        ServerRegion("NL", R.string.country_netherlands, "EU", "NP-AMS"),
        ServerRegion("SE", R.string.country_sweden, "EU", "NP-STH"),
        ServerRegion("BG", R.string.country_bulgaria, "EU", "NP-SOF"),
        ServerRegion("US", R.string.country_usa, "US"),
        ServerRegion("CA", R.string.country_canada, "CA"),
        ServerRegion("JP", R.string.country_japan, "JP"),
        ServerRegion("IN", R.string.country_india, "IN"),
        ServerRegion("KR", R.string.country_south_korea, "KR"),
        ServerRegion("THAI", R.string.country_thailand, "THAI"),
        ServerRegion("MY", R.string.country_malaysia, "MY"),
    )

    fun findByCountryCode(code: String): ServerRegion? {
        val id = when (code.uppercase()) {
            "PL" -> "PL"
            "DE" -> "DE"
            "FR" -> "FR"
            "GB", "UK" -> "GB"
            "NL" -> "NL"
            "SE" -> "SE"
            "BG" -> "BG"
            "US" -> "US"
            "CA" -> "CA"
            "JP" -> "JP"
            "IN" -> "IN"
            "KR" -> "KR"
            "TH" -> "THAI"
            "MY" -> "MY"
            else -> return null
        }
        return options.firstOrNull { it.id == id }
    }

    fun find(id: String): ServerRegion =
        options.firstOrNull { it.id == id } ?: options.first { it.id == DEFAULT_ID }
}
