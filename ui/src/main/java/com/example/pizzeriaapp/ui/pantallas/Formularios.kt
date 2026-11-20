package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.Aviso
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.logica.calcularTotales
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.RANGO_CANTIDAD
import com.example.pizzeriaapp.utilidades.formatearPesos

// Formulario para registrar clientes. La validación la hace el repositorio (módulo :datos)
// usando las funciones de :utilidades; aquí solo se muestran los errores que devuelve.
@Composable
fun FormularioCliente(
    habilitado: Boolean,
    error: Aviso?,
    onRegistrar: (String, String, String, () -> Unit) -> Unit
) {
    // rememberSaveable: lo escrito se conserva al rotar la pantalla
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion(stringResource(R.string.titulo_registrar_cliente))
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(60) },
                label = { Text(stringResource(R.string.campo_nombre)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it.take(20) },
                label = { Text(stringResource(R.string.campo_telefono)) },
                placeholder = { Text("+56 9 1234 5678") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it.take(80) },
                label = { Text(stringResource(R.string.campo_correo)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
            MensajesError(error)
            Button(
                onClick = {
                    onRegistrar(nombre, telefono, correo) {
                        nombre = ""
                        telefono = ""
                        correo = ""
                    }
                },
                enabled = habilitado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.boton_registrar_cliente))
            }
        }
    }
}

// Formulario para registrar un pedido: se elige el cliente y la cantidad de cada producto.
@Composable
fun FormularioPedido(
    clientes: List<Cliente>,
    menu: List<Producto>,
    habilitado: Boolean,
    error: Aviso?,
    onRegistrar: (String, Map<String, Int>, () -> Unit) -> Unit
) {
    var correoElegido by rememberSaveable { mutableStateOf<String?>(null) }
    val cantidades = remember { mutableStateMapOf<String, Int>() }

    // Por defecto se propone el último cliente registrado
    val elegido = clientes.find { it.correo == correoElegido } ?: clientes.lastOrNull()
    val productosElegidos = menu.flatMap { p -> List(cantidades[p.nombre] ?: 0) { p } }
    val total = if (productosElegidos.isEmpty()) 0 else calcularTotales(Pedido(elegido, productosElegidos)).total

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion(stringResource(R.string.titulo_nuevo_pedido))
            Text(stringResource(R.string.etiqueta_elige_cliente), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(clientes.asReversed(), key = { it.correo }) { cliente ->
                    FilterChip(
                        selected = cliente == elegido,
                        onClick = { correoElegido = cliente.correo },
                        label = { Text(cliente.nombre) }
                    )
                }
            }
            menu.forEach { producto ->
                SelectorCantidad(
                    producto = producto,
                    cantidad = cantidades[producto.nombre] ?: 0,
                    onCambiar = { nueva -> cantidades[producto.nombre] = nueva.coerceIn(0, RANGO_CANTIDAD.last) }
                )
            }
            FilaTexto(stringResource(R.string.etiqueta_total_estimado), formatearPesos(total), destacado = true)
            MensajesError(error)
            Button(
                onClick = {
                    elegido?.let { cliente ->
                        onRegistrar(cliente.correo, cantidades.toMap()) { cantidades.clear() }
                    }
                },
                enabled = habilitado && elegido != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.boton_registrar_pedido))
            }
        }
    }
}

@Composable
private fun SelectorCantidad(producto: Producto, cantidad: Int, onCambiar: (Int) -> Unit) {
    val restar = stringResource(R.string.accion_restar, producto.nombre)
    val sumar = stringResource(R.string.accion_sumar, producto.nombre)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(producto.nombre, fontWeight = FontWeight.Medium)
            Text(formatearPesos(producto.precio), style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = { onCambiar(cantidad - 1) },
            enabled = cantidad > 0,
            modifier = Modifier.semantics { contentDescription = restar }
        ) { Text("−") }
        Text(
            text = cantidad.toString(),
            textAlign = TextAlign.Center,
            modifier = Modifier.width(40.dp)
        )
        OutlinedButton(
            onClick = { onCambiar(cantidad + 1) },
            modifier = Modifier.semantics { contentDescription = sumar }
        ) { Text("+") }
    }
}

// Lista de errores devuelta por la validación; liveRegion hace que TalkBack la lea al aparecer.
@Composable
private fun MensajesError(error: Aviso?) {
    if (error == null) return
    Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        error.lineas.forEach { linea ->
            Text(linea, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
