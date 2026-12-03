package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.utilidades.formatearPesos

// Modelos de presentación: datos ya preparados para mostrarse (textos y montos formateados).
// Así los Composables solo dibujan y no necesitan conocer las reglas del negocio (KISS).

// Formulario que originó un aviso: cada error se muestra junto a su formulario.
enum class Origen { CLIENTE, PEDIDO }

data class Aviso(val lineas: List<String>, val esError: Boolean, val origen: Origen)

data class FormularioClienteUi(val nombre: String = "", val telefono: String = "", val correo: String = "")

data class FilaClienteUi(val nombre: String, val contacto: String, val correo: String, val pedidos: Int)

data class PedidoUi(val numero: Int, val cliente: String, val detalle: String, val total: String, val estado: String)

// Pedido en preparación: cliente elegido, cantidades por producto y total estimado.
data class BorradorPedido(
    val correoCliente: String? = null,
    val cantidades: Map<String, Int> = emptyMap(),
    val total: String = formatearPesos(0)
) {
    fun cantidadDe(producto: String): Int = cantidades[producto] ?: 0
}

data class ProductoUi(val nombre: String, val precio: String, val categoria: String, val ingredientes: String)

data class StockUi(val ingrediente: String, val unidades: Int)
