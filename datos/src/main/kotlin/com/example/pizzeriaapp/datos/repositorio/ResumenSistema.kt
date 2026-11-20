package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido

// Mensaje de resumen de la pantalla inicial (Paso 5 de la actividad).
data class ResumenSistema(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?
) {
    fun mensaje(): String =
        "Clientes registrados: $totalClientes · Pedidos realizados: $totalPedidos · " +
            "Último cliente: ${ultimoCliente ?: "ninguno"}"

    companion object {
        val VACIO = ResumenSistema(0, 0, null)
    }
}

// Copia inmutable del estado del sistema que se entrega a la interfaz.
data class EstadoSistema(
    val clientes: List<Cliente>,
    val pedidos: List<Pedido>,
    val inventario: Map<String, Int>
) {
    val resumen: ResumenSistema
        get() = ResumenSistema(clientes.size, pedidos.size, clientes.lastOrNull()?.nombre)

    fun pedidosDe(cliente: Cliente): Int = pedidos.count { it.cliente == cliente }
}
