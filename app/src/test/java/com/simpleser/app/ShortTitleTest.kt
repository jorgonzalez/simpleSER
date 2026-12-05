package com.simpleser.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortTitleTest {

    @Test
    fun dropsTheProgrammeNameAndTheFirstBar() {
        assertEquals("14x13 | Silbidos chiflados", shortTitle("Nadie Sabe Nada | 14x13 | Silbidos chiflados", "Nadie Sabe Nada"))
        assertEquals("Manzanas traigo", shortTitle("Acontece que no es poco | Manzanas traigo", "Acontece que no es poco"))
        assertEquals("Quiero volver a", shortTitle("El Faro | Quiero volver a", "El Faro"))
    }

    @Test
    fun ignoresCaseAndSpaces() {
        assertEquals("La IA toma el control", shortTitle("Punto de Fuga | La IA toma el control", "Punto de fuga"))
        assertEquals("X", shortTitle("La Hora Extra|   X ", "La Hora Extra"))
    }

    @Test
    fun keepsOtherTitles() {
        // The name is not at the start.
        val hoy = "Las 7 de Hoy por Hoy | Edmundo González regresa a Venezuela"
        assertEquals(hoy, shortTitle(hoy, "Hoy por Hoy"))
        // No "|" after the name.
        assertEquals("Hora 25 (04/12/2026) - Programa completo", shortTitle("Hora 25 (04/12/2026) - Programa completo", "Hora 25"))
        assertEquals("El Larguero completo | Lamine", shortTitle("El Larguero completo | Lamine", "El Larguero"))
        // Todo Concostrina mixes two programmes: each title keeps the name of its own.
        val mixed = "Acontece que no es poco | Manzanas traigo"
        assertEquals(mixed, shortTitle(mixed, "Todo Concostrina"))
        // Nothing would be left.
        assertEquals("Farolillos |", shortTitle("Farolillos |", "Farolillos"))
        assertEquals("Hoy por Hoy", shortTitle("Hoy por Hoy", ""))
    }
}
