package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Prueba de integración Modelo ↔ ViewModel: los tres ViewModels usan los repositorios reales
// sobre un mismo almacén, como en la app. Lo que registra un ViewModel lo ve el otro.
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionModeloViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    private val almacen = AlmacenLocal(despachador = corrutinas.despachador, latenciaMs = 900)
    private val clientes = RepositorioClientesLocal(almacen)
    private val productos = RepositorioProductosLocal(almacen)
    private val pedidos = RepositorioPedidosLocal(almacen, productos)

    @Test
    fun loRegistradoEnRegistroSeReflejaEnInicioYConsulta() = runTest(corrutinas.despachador) {
        val main = MainViewModel(clientes, pedidos)
        val registro = RegistroViewModel(clientes, pedidos, productos)
        val consulta = ConsultaViewModel(productos)
        advanceUntilIdle()
        assertEquals(ResumenSistema(2, 0, "Diego Fuentes"), main.resumen.value)

        // Registro de un cliente desde el formulario
        main.navegarA(Pantalla.CLIENTES)
        registro.cambiarNombre("  camila   rojas ")
        registro.cambiarTelefono("+56 9 1234 5678")
        registro.cambiarCorreo("Camila.Rojas@duocuc.cl")
        registro.registrarCliente()
        advanceUntilIdle()
        assertEquals("camila rojas", registro.listaClientes.value!!.first().nombre.lowercase())

        // Pedido de 2 Pepperoni para la nueva clienta (se propone por defecto)
        registro.cambiarCantidad("Pepperoni", 2)
        registro.registrarPedido()
        advanceUntilIdle()
        assertEquals(1, registro.listaPedidos.value!!.size)

        // Al volver al inicio el resumen ya incluye ambos registros
        main.navegarA(Pantalla.INICIO)
        advanceUntilIdle()
        assertTrue(main.resumen.value!!.mensaje().contains("Clientes registrados: 3 · Pedidos realizados: 1"))

        // Y la consulta de productos muestra el inventario descontado (8 - 2 pepperoni)
        consulta.cargar()
        advanceUntilIdle()
        assertEquals(6, consulta.inventario.value!!.first { it.ingrediente == "Pepperoni" }.unidades)
    }

    @Test
    fun losErroresDeValidacionDelModeloLleganAlFormulario() = runTest(corrutinas.despachador) {
        val registro = RegistroViewModel(clientes, pedidos, productos)
        registro.cambiarCorreo("ana.morales@gmail.com")
        registro.cambiarNombre("Ana Morales")
        registro.cambiarTelefono("+56 9 1111 2222")
        registro.registrarCliente()
        advanceUntilIdle()
        assertTrue(registro.aviso.value!!.lineas.single().contains("Ya existe un cliente"))
    }
}
