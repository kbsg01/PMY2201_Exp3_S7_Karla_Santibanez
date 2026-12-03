package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.FilaClienteUi
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.PedidoUi

// Pantalla principal conectada a su ViewModel: solo observa el estado y reenvía los eventos.
@Composable
fun PantallaInicio(viewModel: MainViewModel, onNavegar: (Pantalla) -> Unit) {
    val resumen by viewModel.resumen.observeAsState(ResumenSistema.VACIO)
    val mensajeCarga by viewModel.mensajeCarga.observeAsState()
    ContenidoInicio(
        resumen = resumen,
        cargando = mensajeCarga != null,
        onNavegar = onNavegar,
        onGenerarResumen = { viewModel.actualizarResumen() }
    )
}

// Pantalla principal: bienvenida, resumen del sistema y accesos rápidos a las demás pantallas.
@Composable
fun ContenidoInicio(
    resumen: ResumenSistema,
    cargando: Boolean,
    onNavegar: (Pantalla) -> Unit,
    onGenerarResumen: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Bienvenida() }
        item { TarjetaResumen(resumen) }
        item {
            Button(onClick = onGenerarResumen, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.boton_generar_resumen), modifier = Modifier.padding(start = 8.dp))
            }
        }
        item { TituloSeccion(stringResource(R.string.titulo_accesos)) }
        // Los mismos destinos del menú desplegable, como tarjetas para tocar directamente
        listOf(
            Pantalla.CLIENTES to R.string.descripcion_clientes,
            Pantalla.PRODUCTOS to R.string.descripcion_productos,
            Pantalla.PEDIDOS to R.string.descripcion_pedidos
        ).forEach { (destino, descripcion) ->
            item { AccesoRapido(destino, stringResource(descripcion)) { onNavegar(destino) } }
        }
    }
}

@Composable
private fun AccesoRapido(destino: Pantalla, descripcion: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(destino.icono(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(stringResource(destino.titulo()), style = MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodySmall)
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

// Mensaje de resumen: total de clientes, total de pedidos y último cliente registrado.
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
fun FilaCliente(cliente: FilaClienteUi) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            FilaTexto(cliente.nombre, stringResource(R.string.etiqueta_pedidos_cliente, cliente.pedidos), destacado = true)
            Text(cliente.contacto, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun TarjetaPedido(pedido: PedidoUi) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FilaTexto(stringResource(R.string.etiqueta_numero_pedido, pedido.numero), pedido.total, destacado = true)
            Text(stringResource(R.string.etiqueta_cliente, pedido.cliente), style = MaterialTheme.typography.bodyMedium)
            Text(pedido.detalle, style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.etiqueta_estado, pedido.estado), style = MaterialTheme.typography.labelMedium)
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

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ContenidoInicioPreview() {
    PizzeriaAppTheme(dynamicColor = false) {
        ContenidoInicio(
            resumen = ResumenSistema(2, 0, "Diego Fuentes"),
            cargando = false,
            onNavegar = {},
            onGenerarResumen = {}
        )
    }
}
