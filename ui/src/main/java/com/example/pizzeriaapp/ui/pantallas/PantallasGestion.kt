package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.Aviso
import com.example.pizzeriaapp.Origen
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.repositorio.EstadoSistema
import com.example.pizzeriaapp.utilidades.formatearPesos

// Gestión de clientes: formulario de registro y listado dinámico (el más reciente primero).
@Composable
fun ContenidoClientes(
    estado: EstadoSistema?,
    cargando: Boolean,
    aviso: Aviso?,
    onRegistrarCliente: (String, String, String, () -> Unit) -> Unit
) {
    val clientes = estado?.clientes.orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FormularioCliente(
                habilitado = !cargando,
                error = aviso?.takeIf { it.esError && it.origen == Origen.CLIENTE },
                onRegistrar = onRegistrarCliente
            )
        }
        item { TituloSeccion(stringResource(R.string.titulo_clientes_registrados, clientes.size)) }
        items(clientes.asReversed(), key = { it.correo }) { cliente ->
            FilaCliente(cliente, pedidos = estado?.pedidosDe(cliente) ?: 0)
        }
    }
}

// Productos: el menú con precios e ingredientes y el stock actual del inventario.
@Composable
fun ContenidoProductos(menu: List<Producto>, inventario: Map<String, Int>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TituloSeccion(stringResource(R.string.titulo_menu)) }
        items(menu, key = { it.nombre }) { producto ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FilaTexto(producto.nombre, formatearPesos(producto.precio), destacado = true)
                    Text(producto.categoria.etiqueta, style = MaterialTheme.typography.labelMedium)
                    if (producto.ingredientes.isNotEmpty()) {
                        Text(producto.ingredientes.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { TituloSeccion(stringResource(R.string.titulo_inventario)) }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (inventario.isEmpty()) {
                        Text(stringResource(R.string.inventario_vacio), style = MaterialTheme.typography.bodyMedium)
                    }
                    inventario.forEach { (ingrediente, unidades) ->
                        FilaTexto(ingrediente.replaceFirstChar { it.uppercase() }, stringResource(R.string.etiqueta_unidades, unidades))
                    }
                }
            }
        }
    }
}

// Pedidos: formulario para registrar un pedido y listado dinámico de los pedidos realizados.
@Composable
fun ContenidoPedidos(
    estado: EstadoSistema?,
    menu: List<Producto>,
    cargando: Boolean,
    aviso: Aviso?,
    onRegistrarPedido: (String, Map<String, Int>, () -> Unit) -> Unit
) {
    val pedidos = estado?.pedidos.orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FormularioPedido(
                clientes = estado?.clientes.orEmpty(),
                menu = menu,
                habilitado = !cargando,
                error = aviso?.takeIf { it.esError && it.origen == Origen.PEDIDO },
                onRegistrar = onRegistrarPedido
            )
        }
        item { TituloSeccion(stringResource(R.string.titulo_pedidos)) }
        if (pedidos.isEmpty()) {
            item { Text(stringResource(R.string.sin_pedidos), style = MaterialTheme.typography.bodyMedium) }
        }
        itemsIndexed(pedidos.asReversed()) { indice, pedido ->
            TarjetaPedido(numero = pedidos.size - indice, pedido = pedido)
        }
    }
}
