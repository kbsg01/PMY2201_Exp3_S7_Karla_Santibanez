package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.catalogo.aceptarPedido
import com.example.pizzeriaapp.datos.catalogo.pasosReabastecimiento
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.logica.armarProductos
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.erroresDeCliente
import com.example.pizzeriaapp.utilidades.normalizarNombre
import java.time.LocalDate

// Implementaciones de los repositorios sobre el almacén local. Son intermediarias entre los datos
// y los ViewModels: aplican las reglas de negocio y devuelven Resultado (éxito o lista de errores).

class RepositorioClientesLocal(private val almacen: AlmacenLocal) : RepositorioClientes {

    override suspend fun obtenerClientes(): List<Cliente> = almacen.transaccion { clientes.listar() }

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<Cliente> =
        almacen.transaccion {
            val errores = erroresDeCliente(nombre, telefono, correo)
            if (errores.isNotEmpty()) return@transaccion Resultado.Error(errores)

            val correoNormalizado = correo.trim().lowercase()
            if (clientes.listar().any { it.correo == correoNormalizado }) {
                return@transaccion Resultado.Error("Ya existe un cliente con el correo $correoNormalizado.")
            }
            val cliente = Cliente(normalizarNombre(nombre), telefono, correoNormalizado)
            clientes.registrar(cliente)
            Resultado.Exito(cliente)
        }
}

class RepositorioProductosLocal(private val almacen: AlmacenLocal) : RepositorioProductos {

    override fun obtenerMenu(): List<Producto> = DatosIniciales.menu

    override suspend fun obtenerInventario(): Map<String, Int> = almacen.transaccion { inventario.toMap() }
}

class RepositorioPedidosLocal(
    private val almacen: AlmacenLocal,
    private val productos: RepositorioProductos,
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : RepositorioPedidos {

    override suspend fun obtenerPedidos(): List<Pedido> = almacen.transaccion { pedidos.toList() }

    override suspend fun registrarPedido(correoCliente: String, cantidades: Map<String, Int>): Resultado<Pedido> =
        almacen.transaccion {
            val cliente = clientes.listar().find { it.correo == correoCliente }
                ?: return@transaccion Resultado.Error("Selecciona un cliente registrado.")

            // Validar cantidades y convertirlas en productos es lógica pura de :datos/logica
            val productosPedidos = when (val armado = armarProductos(productos.obtenerMenu(), cantidades)) {
                is Resultado.Exito -> armado.valor
                is Resultado.Error -> return@transaccion armado
            }

            val pedido = Pedido(cliente = cliente, productos = productosPedidos, fecha = hoy())
            val resultado = aceptarPedido(pedido, inventario) // valida y descuenta ingredientes
            if (!resultado.aceptado) return@transaccion Resultado.Error(pasosReabastecimiento(resultado.faltantes))

            pedidos.add(pedido)
            Resultado.Exito(pedido)
        }
}
