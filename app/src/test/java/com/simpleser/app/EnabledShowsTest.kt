package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Test

class EnabledShowsTest {
    private val catalog = Shows.catalog.map { it.id }
    private val defaults = Shows.catalog.filter { it.defaultOn }.map { it.id }.toSet()

    @Test
    fun neverChangedGetsTheDefaults() {
        assertEquals(defaults, enabledShows(catalog, defaults, saved = null, seen = null))
    }

    @Test
    fun upgradeTurnsOnNewDefaultShowButKeepsUserChoices() {
        // Picked before Acontece existed: dropped Hoy por Hoy, added El Larguero.
        val saved = listOf("la_ventana", "hora_25", "el_larguero")
        val result = enabledShows(catalog, defaults, saved, seen = null)
        assertEquals(
            setOf("la_ventana", "hora_25", "el_larguero", "acontece_que_no_es_poco", "sofa_sonoro", "a_las_bravas"),
            result,
        )
    }

    @Test
    fun programmesAddedLaterAreTurnedOnOnce() {
        // Saw the whole catalog before Sofá Sonoro and A las bravas existed, and turned some off.
        val seen = catalog.toSet() - setOf("sofa_sonoro", "a_las_bravas")
        val saved = listOf("hoy_por_hoy", "nadie_sabe_nada")
        assertEquals(
            setOf("hoy_por_hoy", "nadie_sabe_nada", "sofa_sonoro", "a_las_bravas"),
            enabledShows(catalog, defaults, saved, seen),
        )
    }

    @Test
    fun aNewShowTurnedOnStaysOnAtTheNextStart() {
        // What savedEnabled does: the result is saved, and the whole catalog is now seen.
        val seen = catalog.toSet() - "acontece_que_no_es_poco"
        val first = enabledShows(catalog, defaults, listOf("hoy_por_hoy"), seen)
        assertEquals(setOf("hoy_por_hoy", "acontece_que_no_es_poco"), first)
        assertEquals(first, enabledShows(catalog, defaults, first.toList(), catalog.toSet()))
    }

    @Test
    fun aSeenShowTurnedOffStaysOff() {
        val saved = listOf("la_ventana")
        assertEquals(setOf("la_ventana"), enabledShows(catalog, defaults, saved, seen = catalog.toSet()))
    }

    @Test
    fun unknownIdsAreDropped() {
        assertEquals(setOf("la_ventana"), enabledShows(catalog, defaults, listOf("la_ventana", "gone"), catalog.toSet()))
    }
}
