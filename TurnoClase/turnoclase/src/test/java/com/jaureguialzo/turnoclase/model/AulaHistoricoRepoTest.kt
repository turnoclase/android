// Test unitario offline de AulaHistoricoRepo con FakeSharedPreferences (sin red ni Android).
package com.jaureguialzo.turnoclase.model

import com.jaureguialzo.turnoclase.FakeSharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AulaHistoricoRepoTest {

    private lateinit var prefs: FakeSharedPreferences

    @Before
    fun setUp() {
        prefs = FakeSharedPreferences()
    }

    @Test
    fun `cargar devuelve lista vacia si no hay datos`() {
        val lista = AulaHistoricoRepo.cargar(prefs)
        assertEquals(emptyList<AulaHistorico>(), lista)
    }

    @Test
    fun `guardar y cargar hace round-trip`() {
        val aulas = listOf(
            AulaHistorico(codigo = "BE131", etiqueta = "Aula 1"),
            AulaHistorico(codigo = "PLG49", etiqueta = "")
        )
        AulaHistoricoRepo.guardar(aulas, prefs)

        val cargadas = AulaHistoricoRepo.cargar(prefs)
        assertEquals(2, cargadas.size)
        assertEquals("BE131", cargadas[0].codigo)
        assertEquals("Aula 1", cargadas[0].etiqueta)
        assertEquals("PLG49", cargadas[1].codigo)
    }

    @Test
    fun `registrarConexion inserta al principio y mueve el existente`() {
        AulaHistoricoRepo.guardar(listOf(AulaHistorico(codigo = "BE131", etiqueta = "viejo")), prefs)

        val lista = AulaHistoricoRepo.registrarConexion("PLG49", prefs)
        assertEquals(2, lista.size)
        assertEquals("PLG49", lista[0].codigo)
        assertEquals("BE131", lista[1].codigo)

        // Re-registrar BE131: debe moverse al principio conservando etiqueta
        val lista2 = AulaHistoricoRepo.registrarConexion("BE131", prefs)
        assertEquals(2, lista2.size)
        assertEquals("BE131", lista2[0].codigo)
        assertEquals("viejo", lista2[0].etiqueta)
        assertEquals("PLG49", lista2[1].codigo)
    }

    @Test
    fun `actualizarEtiqueta modifica y persiste`() {
        val aulas = AulaHistoricoRepo.registrarConexion("BE131", prefs)
        val id = aulas[0].id

        val lista = AulaHistoricoRepo.actualizarEtiqueta(id, "Aula 2", prefs)
        assertEquals("Aula 2", lista[0].etiqueta)

        val persistida = AulaHistoricoRepo.cargar(prefs)
        assertEquals("Aula 2", persistida[0].etiqueta)
    }

    @Test
    fun `actualizarEtiqueta con id inexistente no modifica la lista`() {
        val lista0 = AulaHistoricoRepo.registrarConexion("BE131", prefs)
        val lista = AulaHistoricoRepo.actualizarEtiqueta("id-inexistente", "x", prefs)
        assertEquals(lista0, lista)
    }

    @Test
    fun `eliminar borra el aula y persiste el resto`() {
        val aulas = AulaHistoricoRepo.registrarConexion("BE131", prefs)
        val aulas2 = AulaHistoricoRepo.registrarConexion("PLG49", prefs)
        val idABorrar = aulas2[0].id

        val restantes = AulaHistoricoRepo.eliminar(idABorrar, prefs)
        assertEquals(1, restantes.size)
        assertTrue(restantes.none { it.id == idABorrar })
        assertEquals(aulas[0].codigo, restantes[0].codigo)
    }

    @Test
    fun `cargar devuelve lista vacia ante JSON corrupto`() {
        prefs.edit().putString("historicoAulas", "esto no es json").apply()
        assertEquals(emptyList<AulaHistorico>(), AulaHistoricoRepo.cargar(prefs))
    }
}
