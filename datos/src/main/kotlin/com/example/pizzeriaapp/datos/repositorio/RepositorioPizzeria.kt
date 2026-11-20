package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.catalogo.RegistroUnico
import com.example.pizzeriaapp.datos.catalogo.aceptarPedido
import com.example.pizzeriaapp.datos.catalogo.pasosReabastecimiento
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.RANGO_CANTIDAD
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.erroresDeCliente
import com.example.pizzeriaapp.utilidades.normalizarNombre
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

// Fuente única de datos de la pizzería (clientes, pedidos e inventario).
// Las operaciones son funciones suspend: se ejecutan fuera del hilo principal (despachador IO)
// y simulan la latencia de una base de datos o API. El Mutex evita modificaciones concurrentes.
class RepositorioPizzeria(
    private val despachador: CoroutineDispatcher = Dispatchers.IO,
    private val latenciaMs: Long = 400,
    private val hoy: () -> LocalDate = { LocalDate.now() }
) {
    private val mutex = Mutex()
    private val clientes = RegistroUnico<Cliente>()
    private val pedidos = mutableListOf<Pedido>()
    private val inventario = DatosIniciales.inventario()
    private var inicializado = false

    val menu: List<Producto> = DatosIniciales.menu

    // Carga los clientes iniciales una sola vez y devuelve el estado actual.
    suspend fun cargar(): EstadoSistema = operacion {
        if (!inicializado) {
            DatosIniciales.clientes().forEach { clientes.registrar(it) }
            inicializado = true
        }
        estado()
    }

    suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<EstadoSistema> =
        operacion {
            val errores = erroresDeCliente(nombre, telefono, correo)
            if (errores.isNotEmpty()) return@operacion Resultado.Error(errores)

            val correoNormalizado = correo.trim().lowercase()
            if (clientes.listar().any { it.correo == correoNormalizado }) {
                return@operacion Resultado.Error("Ya existe un cliente con el correo $correoNormalizado.")
            }
            clientes.registrar(Cliente(normalizarNombre(nombre), telefono, correoNormalizado))
            Resultado.Exito(estado())
        }

    // cantidades: nombre del producto -> unidades (0 = no se pide).
    suspend fun registrarPedido(correoCliente: String, cantidades: Map<String, Int>): Resultado<EstadoSistema> =
        operacion {
            val cliente = clientes.listar().find { it.correo == correoCliente }
                ?: return@operacion Resultado.Error("Selecciona un cliente registrado.")

            val pedidas = cantidades.filterValues { it > 0 }
            if (pedidas.isEmpty()) return@operacion Resultado.Error("Agrega al menos un producto al pedido.")
            pedidas.forEach { (nombre, cantidad) ->
                if (cantidad !in RANGO_CANTIDAD) {
                    return@operacion Resultado.Error("La cantidad de $nombre debe estar entre ${RANGO_CANTIDAD.first} y ${RANGO_CANTIDAD.last}.")
                }
            }

            val productos = pedidas.flatMap { (nombre, cantidad) ->
                val producto = menu.find { it.nombre == nombre }
                    ?: return@operacion Resultado.Error("El producto $nombre no está en el menú.")
                List(cantidad) { producto }
            }

            val pedido = Pedido(cliente = cliente, productos = productos, fecha = hoy())
            val resultado = aceptarPedido(pedido, inventario) // valida y descuenta ingredientes
            if (!resultado.aceptado) return@operacion Resultado.Error(pasosReabastecimiento(resultado.faltantes))

            pedidos.add(pedido)
            Resultado.Exito(estado())
        }

    private fun estado() = EstadoSistema(clientes.listar(), pedidos.toList(), inventario.toMap())

    private suspend fun <T> operacion(bloque: () -> T): T = withContext(despachador) {
        delay(latenciaMs)
        mutex.withLock { bloque() }
    }
}
