package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.delay

// Repositorios falsos para probar los ViewModels sin el Modelo real.
// Son posibles porque los ViewModels dependen de interfaces (DIP).

class ClientesFalsos(iniciales: List<Cliente> = DatosIniciales.clientes()) : RepositorioClientes {
    val lista = iniciales.toMutableList()
    var errorAlRegistrar: List<String>? = null

    override suspend fun obtenerClientes(): List<Cliente> {
        delay(100) // simula la demora de la fuente de datos
        return lista.toList()
    }

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<Cliente> {
        delay(100)
        errorAlRegistrar?.let { return Resultado.Error(it) }
        return Cliente(nombre, telefono, correo).also { lista.add(it) }.let { Resultado.Exito(it) }
    }
}

class PedidosFalsos(private val clientes: ClientesFalsos) : RepositorioPedidos {
    val lista = mutableListOf<Pedido>()
    var ultimasCantidades: Map<String, Int>? = null

    override suspend fun obtenerPedidos(): List<Pedido> {
        delay(100)
        return lista.toList()
    }

    override suspend fun registrarPedido(correoCliente: String, cantidades: Map<String, Int>): Resultado<Pedido> {
        delay(100)
        ultimasCantidades = cantidades
        val cliente = clientes.lista.first { it.correo == correoCliente }
        val productos = cantidades.flatMap { (nombre, n) -> List(n) { DatosIniciales.menu.first { it.nombre == nombre } } }
        return Pedido(cliente, productos).also { lista.add(it) }.let { Resultado.Exito(it) }
    }
}

class ProductosFalsos : RepositorioProductos {
    override fun obtenerMenu(): List<Producto> = DatosIniciales.menu
    override suspend fun obtenerInventario(): Map<String, Int> {
        delay(100)
        return mapOf("masa" to 20, "aceitunas" to 2)
    }
}
