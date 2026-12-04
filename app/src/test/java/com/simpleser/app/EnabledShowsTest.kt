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
        assertEquals(setOf("la_ventana", "hora_25", "el_larguero", "acontece_que_no_es_poco"), result)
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
