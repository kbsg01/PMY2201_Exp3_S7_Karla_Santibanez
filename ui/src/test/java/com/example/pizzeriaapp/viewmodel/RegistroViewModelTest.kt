package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    private val clientes = ClientesFalsos()
    private val pedidos = PedidosFalsos(clientes)
    private val vm = RegistroViewModel(clientes, pedidos, ProductosFalsos())

    @Test
    fun cargarPublicaClientesConElMasRecientePrimero() = runTest(corrutinas.despachador) {
        vm.cargar(MensajesCarga.CARGANDO_CLIENTES)
        advanceTimeBy(50)
        assertEquals(MensajesCarga.CARGANDO_CLIENTES, vm.mensajeCarga.value)
        advanceUntilIdle()
        assertEquals(listOf("Diego Fuentes", "Ana Morales"), vm.listaClientes.value!!.map { it.nombre })
        // Por defecto el pedido se propone para el último cliente registrado
        assertEquals("diego.fuentes@outlook.com", vm.borrador.value!!.correoCliente)
    }

    @Test
    fun registrarClienteLimpiaElFormularioYActualizaLaLista() = runTest(corrutinas.despachador) {
        vm.cambiarNombre("Camila Rojas")
        vm.cambiarTelefono("+56 9 1234 5678")
        vm.cambiarCorreo("camila@duocuc.cl")
        vm.registrarCliente()
        advanceUntilIdle()

        assertEquals(FormularioClienteUi(), vm.formularioCliente.value)
        assertEquals("Camila Rojas", vm.listaClientes.value!!.first().nombre)
        assertFalse(vm.aviso.value!!.esError)
    }

    @Test
    fun unErrorDelModeloSeMuestraComoAvisoDelFormulario() = runTest(corrutinas.despachador) {
        clientes.errorAlRegistrar = listOf("El correo no es válido.")
        vm.cambiarNombre("Camila")
        vm.registrarCliente()
        advanceUntilIdle()

        val aviso = vm.aviso.value!!
        assertTrue(aviso.esError)
        assertEquals(Origen.CLIENTE, aviso.origen)
        assertEquals("Camila", vm.formularioCliente.value!!.nombre) // no se borra lo escrito

        vm.cambiarNombre("Camila Rojas") // al corregir, el error desaparece
        assertNull(vm.aviso.value)
    }

    @Test
    fun elBorradorCalculaElTotalYRegistraElPedido() = runTest(corrutinas.despachador) {
        vm.cargar()
        advanceUntilIdle()

        vm.cambiarCantidad("Margarita", 2)
        vm.cambiarCantidad("Bebida 1,5 L", 1)
        vm.cambiarCantidad("Veggie", -3) // nunca baja de 0
        val borrador = vm.borrador.value!!
        assertEquals(0, borrador.cantidadDe("Veggie"))
        assertTrue(borrador.total != "$0")

        vm.elegirCliente("ana.morales@gmail.com")
        vm.registrarPedido()
        advanceUntilIdle()

        assertEquals(mapOf("Margarita" to 2, "Bebida 1,5 L" to 1, "Veggie" to 0), pedidos.ultimasCantidades)
        val pedido = vm.listaPedidos.value!!.single()
        assertEquals("Ana Morales", pedido.cliente)
        assertEquals("2 x Margarita, 1 x Bebida 1,5 L", pedido.detalle)
        assertEquals(1, vm.listaClientes.value!!.first { it.nombre == "Ana Morales" }.pedidos)
        assertTrue(vm.borrador.value!!.cantidades.isEmpty()) // el formulario queda listo para otro pedido
    }
}
