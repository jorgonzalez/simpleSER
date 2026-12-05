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
    /** Shown before the user picks programmes in the settings. */
    val defaultOn: Boolean = true,
) {
    val feedUrl: String
        get() = "https://fapi-top.prisasd.com/podcast/playser/$id/itunestfp/podcast.xml"
}

object Shows {
    /** Triton Digital redirects this to the current stream server (MP3). */
    const val LIVE_URL = "https://playerservices.streamtheworld.com/api/livestream-redirect/CADENASER.mp3"
    const val LIVE_ID = "live"

    /**
     * Every programme the app offers, in the default order. The user picks which ones to
     * show in the settings. Check a feed's real titles with curl before adding it here.
     */
    val catalog = listOf(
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
        // Nieves Concostrina. SER's ids don't match the titles: the feed
        // "cualquier_tiempo_pasado_fue_anterior" is "Todo Concostrina", her two programmes
        // mixed (Acontece que no es poco + Cualquier tiempo pasado fue anterior), and
        // "todo_concostrina" is "Cualquier tiempo pasado fue anterior" alone.
        Show("cualquier_tiempo_pasado_fue_anterior", "Todo Concostrina"),
        Show("acontece_que_no_es_poco", "Acontece que no es poco"),
        Show("todo_concostrina", "Cualquier tiempo pasado fue anterior"),
        Show("sastre_y_maldonado", "Sastre y Maldonado"),
        Show("sofa_sonoro", "Sofá Sonoro"),
        Show("a_las_bravas", "A las bravas"),

        // Off until the user turns them on in the settings.
        Show(
            "el_larguero", "El Larguero",
            Regex("""^El Larguero (completo|a las? \d)""", RegexOption.IGNORE_CASE), defaultOn = false,
        ),
        Show(
            "a_vivir_que_son_dos_dias", "A vivir que son dos días",
            Regex("""^A Vivir a las \d|Programa completo""", RegexOption.IGNORE_CASE), defaultOn = false,
        ),
        Show(
            "carrusel_deportivo", "Carrusel Deportivo",
            Regex("""^Carrusel .* a las \d|^Los Partidos de la Jornada""", RegexOption.IGNORE_CASE),
            defaultOn = false,
        ),
        Show("el_faro", "El Faro", Regex("""^El Faro \|""", RegexOption.IGNORE_CASE), defaultOn = false),
        Show("nadie_sabe_nada", "Nadie Sabe Nada", defaultOn = false),
        Show("punto_de_fuga", "Punto de fuga", defaultOn = false),
        Show(
            "la_hora_extra", "La Hora Extra",
            Regex("""^La Hora Extra \|""", RegexOption.IGNORE_CASE), defaultOn = false,
        ),
        Show(
            "hoy_por_hoy_madrid", "Hoy por Hoy Madrid",
            Regex("""^Hoy por Hoy Madrid \(""", RegexOption.IGNORE_CASE), defaultOn = false,
        ),
        Show(
            "matinal_ser", "Matinal SER",
            Regex("""^Matinal SER \(""", RegexOption.IGNORE_CASE), defaultOn = false,
        ),
    )
}

/**
 * [title] as shown in the app: without the programme's name at its start when a "|" follows
 * it ("Nadie Sabe Nada | 14x13 | Silbidos" → "14x13 | Silbidos"), because the programme's
 * name is already shown above (list) or below (player). Only that first "|" goes. Any other
 * title, or one that would end up empty, is left as it is. Downloads, the notification and
 * the lock screen keep the full title.
 */
fun shortTitle(title: String, showTitle: String): String {
    if (showTitle.isEmpty() || !title.startsWith(showTitle, ignoreCase = true)) return title
    val rest = title.substring(showTitle.length).trimStart()
    if (!rest.startsWith("|")) return title
    return rest.substring(1).trim().ifEmpty { title }
}
