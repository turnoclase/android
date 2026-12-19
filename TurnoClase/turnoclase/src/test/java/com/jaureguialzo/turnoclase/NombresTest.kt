// Test unitario offline de Nombres (sin red ni emulación de Android).
package com.jaureguialzo.turnoclase

import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class NombresTest {

    @Test
    fun `aleatorio devuelve un nombre no vacio`() {
        repeat(50) {
            val nombre = Nombres().aleatorio()
            assertTrue("Nombre vacío", nombre.isNotBlank())
        }
    }

    @Test
    fun `aleatorio en es devuelve nombre de la lista de es`() {
        val previo = Locale.getDefault()
        try {
            Locale.setDefault(Locale("es"))
            val esperado = Nombres().nombres_es.toSet()
            repeat(25) {
                assertTrue("Nombre no es de la lista es: ${Nombres().aleatorio()}", Nombres().aleatorio() in esperado)
            }
        } finally {
            Locale.setDefault(previo)
        }
    }

    @Test
    fun `aleatorio en en devuelve nombre de la lista de en`() {
        val previo = Locale.getDefault()
        try {
            Locale.setDefault(Locale("en"))
            val esperado = Nombres().nombres_en.toSet()
            repeat(25) {
                assertTrue("Nombre no es de la lista en: ${Nombres().aleatorio()}", Nombres().aleatorio() in esperado)
            }
        } finally {
            Locale.setDefault(previo)
        }
    }

    @Test
    fun `aleatorio en eu devuelve nombre de la lista de eu`() {
        val previo = Locale.getDefault()
        try {
            Locale.setDefault(Locale("eu"))
            val esperado = Nombres().nombres_eu.toSet()
            repeat(25) {
                assertTrue("Nombre no es de la lista eu: ${Nombres().aleatorio()}", Nombres().aleatorio() in esperado)
            }
        } finally {
            Locale.setDefault(previo)
        }
    }
}
