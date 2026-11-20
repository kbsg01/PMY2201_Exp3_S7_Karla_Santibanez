package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.datos.repositorio.EstadoSistema
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// Pruebas del repositorio con corrutinas (runBlocking) y sin latencia simulada.
class RepositorioPizzeriaTest {

    private fun repositorio() = RepositorioPizzeria(
        despachador = Dispatchers.Default,
        latenciaMs = 0,
        hoy = { LocalDate.of(2026, 11, 19) }
    )

    private fun Resultado<EstadoSistema>.estado(): EstadoSistema = (this as Resultado.Exito).valor

    @Test
    fun resumenInicialYActualizacionDinamica() = runBlocking {
        val repo = repositorio()
        val inicial = repo.cargar().resumen
        assertEquals(2, inicial.totalClientes)
        assertEquals(0, inicial.totalPedidos)
        assertEquals("Diego Fuentes", inicial.ultimoCliente)

        val conCliente = repo.registrarCliente("  Camila   Rojas ", "+56 9 1234 5678", "Camila.Rojas@duocuc.cl").estado()
        assertEquals("Camila Rojas", conCliente.resumen.ultimoCliente)
        assertEquals(3, conCliente.resumen.totalClientes)

        val conPedido = repo.registrarPedido("camila.rojas@duocuc.cl", mapOf("Pepperoni" to 2, "Bebida 1,5 L" to 1)).estado()
        assertEquals(1, conPedido.resumen.totalPedidos)
        assertEquals(3, conPedido.pedidos.single().productos.size)
        assertEquals(6, conPedido.inventario["pepperoni"])
        assertTrue(conPedido.resumen.mensaje().contains("Pedidos realizados: 1"))
    }

    @Test
    fun rechazaClientesInvalidosODuplicados() = runBlocking {
        val repo = repositorio()
        repo.cargar()
        val invalido = repo.registrarCliente("", "123", "correo")
        assertEquals(3, (invalido as Resultado.Error).mensajes.size)

        val duplicado = repo.registrarCliente("Otra Ana", "+56 9 1111 2222", "ANA.MORALES@gmail.com")
        assertTrue((duplicado as Resultado.Error).mensajes.single().contains("Ya existe"))
        assertEquals(2, repo.cargar().clientes.size)
    }

    @Test
    fun rechazaPedidosSinProductosOSinStock() = runBlocking {
        val repo = repositorio()
        repo.cargar()
        assertTrue(repo.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 0)) is Resultado.Error)
        assertTrue(repo.registrarPedido("nadie@correo.cl", mapOf("Margarita" to 1)) is Resultado.Error)

        // Solo hay 2 unidades de aceitunas: la tercera Veggie no se puede preparar.
        val sinStock = repo.registrarPedido("ana.morales@gmail.com", mapOf("Veggie" to 3)) as Resultado.Error
        assertTrue(sinStock.mensajes.first().contains("ingredientes insuficientes"))
        assertEquals(0, repo.cargar().pedidos.size)
    }

    @Test
    fun registrosConcurrentesNoSePierden() = runBlocking {
        val repo = repositorio()
        repo.cargar()
        (1..20).map { i ->
            async(Dispatchers.Default) { repo.registrarPedido("ana.morales@gmail.com", mapOf("Bebida 1,5 L" to 1)) }
        }.awaitAll()
        assertEquals(20, repo.cargar().resumen.totalPedidos)
    }
}
