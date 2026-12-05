package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.logica.armarProductos
import com.example.pizzeriaapp.datos.logica.totalEstimado
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// Pruebas del Modelo: los tres repositorios comparten el mismo almacén (como una base de datos)
// y se prueban sin latencia y sin Android.
class RepositoriosLocalesTest {

    private val almacen = AlmacenLocal(despachador = Dispatchers.Default, latenciaMs = 0)
    private val clientes = RepositorioClientesLocal(almacen)
    private val productos = RepositorioProductosLocal(almacen)
    private val pedidos = RepositorioPedidosLocal(almacen, productos, hoy = { LocalDate.of(2026, 12, 3) })

    @Test
    fun resumenInicialYActualizacionDinamica() = runBlocking {
        val inicial = ResumenSistema.de(clientes.obtenerClientes(), pedidos.obtenerPedidos())
        assertEquals(ResumenSistema(2, 0, "Diego Fuentes"), inicial)

        val camila = clientes.registrarCliente("  Camila   Rojas ", "+56 9 1234 5678", "Camila.Rojas@duocuc.cl")
        assertEquals("Camila Rojas", (camila as Resultado.Exito).valor.nombre)

        val pedido = pedidos.registrarPedido("camila.rojas@duocuc.cl", mapOf("Pepperoni" to 2, "Bebida 1,5 L" to 1))
        assertEquals(3, (pedido as Resultado.Exito).valor.productos.size)
        assertEquals(6, productos.obtenerInventario()["pepperoni"])

        val final = ResumenSistema.de(clientes.obtenerClientes(), pedidos.obtenerPedidos())
        assertTrue(final.mensaje().contains("Clientes registrados: 3 · Pedidos realizados: 1 · Último cliente: Camila Rojas"))
    }

    @Test
    fun rechazaClientesInvalidosODuplicados() = runBlocking {
        val invalido = clientes.registrarCliente("", "123", "correo")
        assertEquals(3, (invalido as Resultado.Error).mensajes.size)

        val duplicado = clientes.registrarCliente("Otra Ana", "+56 9 1111 2222", "ANA.MORALES@gmail.com")
        assertTrue((duplicado as Resultado.Error).mensajes.single().contains("Ya existe"))
        assertEquals(2, clientes.obtenerClientes().size)
    }

    @Test
    fun rechazaPedidosSinProductosOSinStock() = runBlocking {
        assertTrue(pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 0)) is Resultado.Error)
        assertTrue(pedidos.registrarPedido("nadie@correo.cl", mapOf("Margarita" to 1)) is Resultado.Error)

        // Solo hay 2 unidades de aceitunas: la tercera Veggie no se puede preparar.
        val sinStock = pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Veggie" to 3)) as Resultado.Error
        assertTrue(sinStock.mensajes.first().contains("ingredientes insuficientes"))
        assertEquals(0, pedidos.obtenerPedidos().size)
    }

    @Test
    fun registrosConcurrentesNoSePierden() = runBlocking {
        (1..20).map {
            async(Dispatchers.Default) { pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Bebida 1,5 L" to 1)) }
        }.awaitAll()
        assertEquals(20, pedidos.obtenerPedidos().size)
    }

    @Test
    fun armadoYTotalEstimadoSonLogicaPura() {
        val menu = DatosIniciales.menu
        assertTrue(armarProductos(menu, mapOf("Margarita" to 101)) is Resultado.Error)
        assertTrue(armarProductos(menu, mapOf("Calzone" to 1)) is Resultado.Error)
        assertEquals(2, (armarProductos(menu, mapOf("Margarita" to 2)) as Resultado.Exito).valor.size)

        assertEquals(0, totalEstimado(menu, emptyMap(), null))
        assertTrue(totalEstimado(menu, mapOf("Margarita" to 1), null) > 7990) // incluye IVA
    }
}
