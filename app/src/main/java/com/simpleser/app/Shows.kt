package com.simpleser.app

/** A Cadena SER podcast. [id] is the programme's slug in Prisa's feed URLs. */
data class Show(
    val id: String,
    val title: String,
    /**
     * Matches titles of whole programmes or whole hours (not the short sections).
     * Null: every episode is a whole one, the "Solo programas completos" filter doesn't apply.
     */
    val fullPattern: Regex? = null,
    /** How many of the latest episodes to list. */
    val maxEpisodes: Int = 20,
) {
    val feedUrl: String
        get() = "https://fapi-top.prisasd.com/podcast/playser/$id/itunestfp/podcast.xml"
}

object Shows {
    /** Triton Digital redirects this to the current stream server (MP3). */
    const val LIVE_URL = "https://playerservices.streamtheworld.com/api/livestream-redirect/CADENASER.mp3"
    const val LIVE_ID = "live"

    /** The shows the app offers. Add or remove entries here. */
    val podcasts = listOf(
        Show(
            "hoy_por_hoy", "Hoy por Hoy",
            Regex("""^Las \d+ de Hoy por Hoy|Programa completo""", RegexOption.IGNORE_CASE),
        ),
        Show(
            "la_ventana", "La Ventana",
            Regex("""^La Ventana (a las|de) \d+|Programa completo""", RegexOption.IGNORE_CASE),
        ),
        Show(
            "hora_25", "Hora 25",
            Regex("""Programa completo""", RegexOption.IGNORE_CASE),
        ),
        // Hourly news bulletins: "Las noticias de la SER, 07:00 (03/12/2026)".
        Show("boletines", "Las noticias de la SER", maxEpisodes = 5),
        // The ids of these two are swapped on SER's side; the titles are right.
        Show("cualquier_tiempo_pasado_fue_anterior", "Todo Concostrina"),
        Show("todo_concostrina", "Cualquier tiempo pasado fue anterior"),
        Show("sastre_y_maldonado", "Sastre y Maldonado"),
    )
}
