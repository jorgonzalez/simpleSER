package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser

class FeedParserTest {

    private val parser = FeedParser { KXmlParser() }

    private fun item(n: Int, title: String = "Hora 25 ($n) - Programa completo") = """
        <item>
          <title>$title</title>
          <guid>guid-$n</guid>
          <enclosure url="https://example.com/$n.mp3" length="1" type="audio/mpeg"/>
          <pubDate>Thu, 03 Dec 2026 00:10:00 +0100</pubDate>
          <itunes:duration>02:28:23</itunes:duration>
          <itunes:image href="https://example.com/$n.png" />
        </item>
    """

    private fun feed(vararg items: String) = """<?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
        <channel>
          <title>Hora 25</title>
          <itunes:image href="https://example.com/show.jpeg" />
          ${items.joinToString("")}
        </channel></rss>""".byteInputStream()

    @Test
    fun readsChannelImageAndEpisodes() {
        val result = parser.parse(feed(item(1), item(2)))
        assertEquals("https://example.com/show.jpeg", result.imageUrl)
        assertEquals(2, result.episodes.size)
        val e = result.episodes[0]
        assertEquals("guid-1", e.id)
        assertEquals("Hora 25 (1) - Programa completo", e.title)
        assertEquals("https://example.com/1.mp3", e.url)
        assertEquals(2L * 3600 + 28 * 60 + 23, e.durationSec)
        assertEquals("https://example.com/1.png", e.imageUrl)
        assertEquals(1796253000000L, e.published)
    }

    @Test
    fun stopsAtLimit() {
        val result = parser.parse(feed(*Array(10) { item(it) }), limit = 3)
        assertEquals(3, result.episodes.size)
    }

    @Test
    fun parsesDurations() {
        assertEquals(1703L, FeedParser.parseDuration("28:23"))
        assertEquals(3600L, FeedParser.parseDuration("3600"))
        assertNull(FeedParser.parseDuration("abc"))
    }

    @Test
    fun fullProgrammePatterns() {
        val (hoy, ventana, hora25) = Shows.catalog.take(3).map { it.fullPattern!! }
        assertTrue(hoy.containsMatchIn("Las 7 de Hoy por Hoy | La Fiscalía decide"))
        assertTrue(!hoy.containsMatchIn("El primer análisis | La UCO apunta"))
        assertTrue(ventana.containsMatchIn("La Ventana a las 16h | Los agujeros"))
        assertTrue(ventana.containsMatchIn("La Ventana de 18 a 20h | Luz y Compañía"))
        assertTrue(!ventana.containsMatchIn("La Ventana del Cine | Fatherland"))
        assertTrue(hora25.containsMatchIn("Hora 25 (02/12/2026) - Programa completo"))
    }

    @Test
    fun catalogPatterns() {
        fun pattern(id: String) = Shows.catalog.first { it.id == id }.fullPattern!!
        val larguero = pattern("el_larguero")
        assertTrue(larguero.containsMatchIn("El Larguero completo | El Barça tumba al Atlético"))
        assertTrue(larguero.containsMatchIn("El Larguero a las 23.30 | Análisis y reacciones"))
        assertTrue(larguero.containsMatchIn("El Larguero a la 01.00 | Mourinho vuelve"))
        assertTrue(!larguero.containsMatchIn("El Sanedrín | Las claves"))
        assertTrue(!larguero.containsMatchIn("Noticias El Larguero | El CTA explica"))
        val carrusel = pattern("carrusel_deportivo")
        assertTrue(carrusel.containsMatchIn("Carrusel Canalla a las 23:30 | El Barça golea"))
        assertTrue(carrusel.containsMatchIn("Los Partidos de la Jornada | Real Sociedad - Real Madrid | 1ª parte"))
        assertTrue(!carrusel.containsMatchIn("Los goles de Carrusel | Los goles del FC Barcelona 2-1"))
        assertTrue(pattern("el_faro").containsMatchIn("El Faro | Conectar"))
        assertTrue(!pattern("el_faro").containsMatchIn("Gatopard@ | José Corbacho"))
        assertTrue(pattern("matinal_ser").containsMatchIn("Matinal SER (29/11/2026)"))
        assertTrue(!pattern("matinal_ser").containsMatchIn("El 29N entra en su recta final"))
    }

    @Test
    fun defaultShowsAreTheOriginalSeven() {
        assertEquals(7, Shows.catalog.count { it.defaultOn })
        assertEquals(Shows.catalog.size, Shows.catalog.map { it.id }.toSet().size)
    }
}
