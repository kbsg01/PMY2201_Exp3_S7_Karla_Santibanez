package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.Aviso
import com.example.pizzeriaapp.Origen
import com.example.pizzeriaapp.PizzeriaViewModel
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.catalogo.PizzaMargarita
import com.example.pizzeriaapp.datos.catalogo.PizzaPepperoni
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import com.example.pizzeriaapp.datos.repositorio.EstadoSistema
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.utilidades.formatearPesos

// Pantalla inicial: observa los LiveData del ViewModel y delega el dibujo a ContenidoInicio.
@Composable
fun PantallaInicio(viewModel: PizzeriaViewModel) {
    val estado by viewModel.estado.observeAsState()
    val resumen by viewModel.resumen.observeAsState(ResumenSistema.VACIO)
    val cargando by viewModel.cargando.observeAsState(false)
    val aviso by viewModel.aviso.observeAsState()

    ContenidoInicio(
        estado = estado,
        resumen = resumen,
        cargando = cargando,
        aviso = aviso,
        menu = viewModel.menu,
        onRegistrarCliente = viewModel::registrarCliente,
        onRegistrarPedido = viewModel::registrarPedido,
        onDescartarAviso = viewModel::descartarAviso
    )
}

// Versión sin ViewModel (recibe datos y eventos): se puede previsualizar y probar por separado.
@Composable
fun ContenidoInicio(
    estado: EstadoSistema?,
    resumen: ResumenSistema,
    cargando: Boolean,
    aviso: Aviso?,
    menu: List<Producto>,
    onRegistrarCliente: (String, String, String, () -> Unit) -> Unit,
    onRegistrarPedido: (String, Map<String, Int>, () -> Unit) -> Unit,
    onDescartarAviso: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }

    // Los avisos de éxito se muestran como Snackbar; los errores quedan visibles junto a su formulario.
    LaunchedEffect(aviso) {
        if (aviso != null && !aviso.esError) {
            snackbar.showSnackbar(aviso.lineas.joinToString("\n"))
            onDescartarAviso()
        }
    }
    val errorCliente = aviso?.takeIf { it.esError && it.origen == Origen.CLIENTE }
    val errorPedido = aviso?.takeIf { it.esError && it.origen == Origen.PEDIDO }
    val clientes = estado?.clientes.orEmpty()
    val pedidos = estado?.pedidos.orEmpty()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Bienvenida() }
                item { TarjetaResumen(resumen) }
                item {
                    FormularioCliente(habilitado = !cargando, error = errorCliente, onRegistrar = onRegistrarCliente)
                }
                item {
                    FormularioPedido(
                        clientes = clientes,
                        menu = menu,
                        habilitado = !cargando,
                        error = errorPedido,
                        onRegistrar = onRegistrarPedido
                    )
                }
                item { TituloSeccion(stringResource(R.string.titulo_clientes)) }
                // El cliente más reciente aparece primero
                items(clientes.asReversed(), key = { it.correo }) { cliente ->
                    FilaCliente(cliente, pedidos = estado?.pedidosDe(cliente) ?: 0)
                }
                item { TituloSeccion(stringResource(R.string.titulo_pedidos)) }
                if (pedidos.isEmpty()) {
                    item { Text(stringResource(R.string.sin_pedidos), style = MaterialTheme.typography.bodyMedium) }
                }
                itemsIndexed(pedidos.asReversed()) { indice, pedido ->
                    TarjetaPedido(numero = pedidos.size - indice, pedido = pedido)
                }
            }
            // Indicador de carga mientras una corrutina está trabajando
            if (cargando) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun Bienvenida() {
    Text(
        text = stringResource(R.string.mensaje_bienvenida),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() }
    )
}

// Mensaje de resumen (Paso 5): total de clientes, total de pedidos y último cliente registrado.
@Composable
fun TarjetaResumen(resumen: ResumenSistema) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.titulo_resumen), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Indicador(stringResource(R.string.etiqueta_total_clientes), resumen.totalClientes.toString(), Modifier.weight(1f))
                Indicador(stringResource(R.string.etiqueta_total_pedidos), resumen.totalPedidos.toString(), Modifier.weight(1f))
            }
            Indicador(
                stringResource(R.string.etiqueta_ultimo_cliente),
                resumen.ultimoCliente ?: stringResource(R.string.sin_clientes),
                Modifier.fillMaxWidth()
            )
            Text(resumen.mensaje(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Indicador(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TituloSeccion(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun FilaCliente(cliente: Cliente, pedidos: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            FilaTexto(cliente.nombre, stringResource(R.string.etiqueta_pedidos_cliente, pedidos), destacado = true)
            Text(cliente.contacto(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TarjetaPedido(numero: Int, pedido: Pedido) {
    val totales = remember(pedido) { pedido.totales() }
    val detalle = remember(pedido) {
        pedido.productos.groupingBy { it.nombre }.eachCount().entries.joinToString { (nombre, cantidad) -> "$cantidad x $nombre" }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FilaTexto(stringResource(R.string.etiqueta_numero_pedido, numero), formatearPesos(totales.total), destacado = true)
            Text(stringResource(R.string.etiqueta_cliente, pedido.nombreCliente()), style = MaterialTheme.typography.bodyMedium)
            Text(detalle, style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.etiqueta_estado, pedido.estado.etiqueta), style = MaterialTheme.typography.labelMedium)
        }
    }
}

// Fila con un texto a la izquierda y un valor a la derecha
@Composable
fun FilaTexto(etiqueta: String, valor: String, destacado: Boolean = false) {
    val peso = if (destacado) FontWeight.Bold else FontWeight.Normal
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = etiqueta, fontWeight = peso, modifier = Modifier.weight(1f))
        Text(text = valor, fontWeight = peso)
    }
}

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun ContenidoInicioPreview() {
    val clientes = DatosIniciales.clientes()
    val pedidos = listOf(Pedido(clientes.first(), listOf(PizzaPepperoni(), PizzaMargarita())))
    val estado = EstadoSistema(clientes, pedidos, DatosIniciales.inventario())
    PizzeriaAppTheme(dynamicColor = false) {
        ContenidoInicio(
            estado = estado,
            resumen = estado.resumen,
            cargando = false,
            aviso = null,
            menu = DatosIniciales.menu,
            onRegistrarCliente = { _, _, _, _ -> },
            onRegistrarPedido = { _, _, _ -> },
            onDescartarAviso = {}
        )
    }
}
