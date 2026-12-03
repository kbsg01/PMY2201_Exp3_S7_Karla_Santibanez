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
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.viewmodel.Aviso
import com.example.pizzeriaapp.viewmodel.BorradorPedido
import com.example.pizzeriaapp.viewmodel.FilaClienteUi
import com.example.pizzeriaapp.viewmodel.FormularioClienteUi

// Formularios sin estado propio (state hoisting): muestran lo que tiene el ViewModel y avisan
// cada cambio. La validación la hace el Modelo; aquí solo se muestran los errores que devuelve.
// Como el estado vive en el ViewModel, lo escrito se conserva al rotar la pantalla.

@Composable
fun FormularioCliente(
    formulario: FormularioClienteUi,
    habilitado: Boolean,
    error: Aviso?,
    onCambiarNombre: (String) -> Unit,
    onCambiarTelefono: (String) -> Unit,
    onCambiarCorreo: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion(stringResource(R.string.titulo_registrar_cliente))
            OutlinedTextField(
                value = formulario.nombre,
                onValueChange = onCambiarNombre,
                label = { Text(stringResource(R.string.campo_nombre)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = formulario.telefono,
                onValueChange = onCambiarTelefono,
                label = { Text(stringResource(R.string.campo_telefono)) },
                placeholder = { Text("+56 9 1234 5678") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = formulario.correo,
                onValueChange = onCambiarCorreo,
                label = { Text(stringResource(R.string.campo_correo)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
            MensajesError(error)
            Button(onClick = onRegistrar, enabled = habilitado, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.boton_registrar_cliente))
            }
        }
    }
}

// Formulario de pedido: se elige el cliente y la cantidad de cada producto.
// El total estimado lo calcula el ViewModel (con las reglas de :datos) y llega listo en el borrador.
@Composable
fun FormularioPedido(
    clientes: List<FilaClienteUi>,
    productos: List<String>,
    precios: Map<String, String>,
    borrador: BorradorPedido,
    habilitado: Boolean,
    error: Aviso?,
    onElegirCliente: (String) -> Unit,
    onCambiarCantidad: (String, Int) -> Unit,
    onRegistrar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion(stringResource(R.string.titulo_nuevo_pedido))
            Text(stringResource(R.string.etiqueta_elige_cliente), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(clientes, key = { it.correo }) { cliente ->
                    FilterChip(
                        selected = cliente.correo == borrador.correoCliente,
                        onClick = { onElegirCliente(cliente.correo) },
                        label = { Text(cliente.nombre) }
                    )
                }
            }
            productos.forEach { producto ->
                SelectorCantidad(
                    producto = producto,
                    precio = precios[producto].orEmpty(),
                    cantidad = borrador.cantidadDe(producto),
                    onCambiar = { nueva -> onCambiarCantidad(producto, nueva) }
                )
            }
            FilaTexto(stringResource(R.string.etiqueta_total_estimado), borrador.total, destacado = true)
            MensajesError(error)
            Button(
                onClick = onRegistrar,
                enabled = habilitado && borrador.correoCliente != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.boton_registrar_pedido))
            }
        }
    }
}

@Composable
private fun SelectorCantidad(producto: String, precio: String, cantidad: Int, onCambiar: (Int) -> Unit) {
    val restar = stringResource(R.string.accion_restar, producto)
    val sumar = stringResource(R.string.accion_sumar, producto)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(producto, fontWeight = FontWeight.Medium)
            Text(precio, style = MaterialTheme.typography.bodySmall)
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
