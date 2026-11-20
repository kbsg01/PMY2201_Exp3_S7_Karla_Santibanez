package com.example.pizzeriaapp.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilidadesTest {

    @Test
    fun formateaPesosChilenos() {
        assertEquals("\$12.990", formatearPesos(12990))
        assertEquals("\$990", formatearPesos(990))
    }

    @Test
    fun normalizaTelefonosChilenos() {
        assertEquals("+56 (987) 654-321", formatearTelefono("+56 9 8765 4321"))
        assertNull(formatearTelefono("abc123"))
    }

    @Test
    fun validaNombres() {
        assertTrue(esNombreValido("María José O'Higgins"))
        assertFalse(esNombreValido("A"))
        assertFalse(esNombreValido("Robert'); DROP TABLE--"))
        assertEquals("Ana Morales", normalizarNombre("  Ana   Morales "))
    }

    @Test
    fun erroresDeClienteListaCadaCampoInvalido() {
        assertTrue(erroresDeCliente("Ana Morales", "+56 9 8765 4321", "ana@correo.cl").isEmpty())
        assertEquals(3, erroresDeCliente("", "12", "sin-arroba").size)
    }

    @Test
    fun intentarConvierteExcepcionesEnError() {
        val ok = intentar { ingresarPrecio("1500") }
        val error = intentar { ingresarPrecio("-5") }
        assertEquals(Resultado.Exito(1500), ok)
        assertTrue(error is Resultado.Error)
        assertEquals(Resultado.Exito(3000), ok.mapear { it * 2 })
    }
}
