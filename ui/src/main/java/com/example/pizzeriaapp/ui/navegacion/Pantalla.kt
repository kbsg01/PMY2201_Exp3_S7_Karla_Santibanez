package com.example.pizzeriaapp.ui.navegacion

// Pantallas de la aplicación. El menú desplegable de la barra superior navega entre ellas.
enum class Pantalla { INICIO, CLIENTES, PRODUCTOS, PEDIDOS }

// Mensajes que acompañan al indicador de progreso mientras se cargan datos del Modelo.
object MensajesCarga {
    const val CARGANDO_DATOS = "Cargando datos..."
    const val GENERANDO_RESUMEN = "Generando resumen..."
    const val CARGANDO_CLIENTES = "Cargando clientes..."
    const val CARGANDO_PRODUCTOS = "Cargando productos e inventario..."
    const val CARGANDO_PEDIDOS = "Cargando pedidos..."
    const val REGISTRANDO_CLIENTE = "Registrando cliente..."
    const val REGISTRANDO_PEDIDO = "Registrando pedido..."
}
