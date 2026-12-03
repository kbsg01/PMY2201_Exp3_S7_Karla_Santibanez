package com.example.pizzeriaapp.ui.pantallas

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.Aviso
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

// Duraciones de las transiciones (ms). El Fade Out es más corto para que la pantalla nueva no espere.
const val DURACION_FADE_IN = 600
const val DURACION_FADE_OUT = 350

// Ancho máximo del contenido: en tablet o en horizontal las tarjetas y formularios no se estiran
// de borde a borde (840 dp es el límite de la clase de ancho "expandida" de Material 3).
val ANCHO_MAXIMO_CONTENIDO = 840.dp

// Título e ícono de cada pantalla: se usan en la barra superior y en el menú desplegable.
@StringRes
fun Pantalla.titulo(): Int = when (this) {
    Pantalla.INICIO -> R.string.menu_inicio
    Pantalla.CLIENTES -> R.string.menu_clientes
    Pantalla.PRODUCTOS -> R.string.menu_productos
    Pantalla.PEDIDOS -> R.string.menu_pedidos
}

fun Pantalla.icono(): ImageVector = when (this) {
    Pantalla.INICIO -> Icons.Filled.Home
    Pantalla.CLIENTES -> Icons.Filled.Person
    Pantalla.PRODUCTOS -> Icons.AutoMirrored.Filled.List
    Pantalla.PEDIDOS -> Icons.Filled.ShoppingCart
}

// Punto de entrada de la Vista: observa los ViewModels y arma la pantalla actual.
// Cada pantalla recibe solo el ViewModel que le corresponde.
@Composable
fun AppPizzeria(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel
) {
    val pantalla by mainViewModel.pantalla.observeAsState(Pantalla.INICIO)
    val cargaInicio by mainViewModel.mensajeCarga.observeAsState()
    val cargaRegistro by registroViewModel.mensajeCarga.observeAsState()
    val cargaConsulta by consultaViewModel.mensajeCarga.observeAsState()
    val aviso by registroViewModel.aviso.observeAsState()

    // Al entrar a una pantalla se le pide a su ViewModel que cargue los datos (evento de la Vista)
    LaunchedEffect(pantalla) {
        when (pantalla) {
            Pantalla.INICIO -> Unit // MainViewModel ya actualiza el resumen al volver al inicio
            Pantalla.CLIENTES -> registroViewModel.cargar(MensajesCarga.CARGANDO_CLIENTES)
            Pantalla.PEDIDOS -> registroViewModel.cargar(MensajesCarga.CARGANDO_PEDIDOS)
            Pantalla.PRODUCTOS -> consultaViewModel.cargar()
        }
    }

    ContenidoApp(
        pantalla = pantalla,
        mensajeCarga = cargaInicio ?: cargaRegistro ?: cargaConsulta,
        avisoExito = aviso?.takeIf { !it.esError },
        onNavegar = mainViewModel::navegarA,
        onDescartarAviso = registroViewModel::descartarAviso
    ) { destino ->
        when (destino) {
            Pantalla.INICIO -> PantallaInicio(mainViewModel, onNavegar = mainViewModel::navegarA)
            Pantalla.CLIENTES -> PantallaClientes(registroViewModel)
            Pantalla.PRODUCTOS -> PantallaProductos(consultaViewModel)
            Pantalla.PEDIDOS -> PantallaPedidos(registroViewModel)
        }
    }
}

// Estructura común (barra, menú, transiciones y progreso). No sabe nada de los datos:
// recibe la pantalla actual y dibuja su contenido dentro de un AnimatedVisibility.
@Composable
fun ContenidoApp(
    pantalla: Pantalla,
    mensajeCarga: String?,
    avisoExito: Aviso?,
    onNavegar: (Pantalla) -> Unit,
    onDescartarAviso: () -> Unit,
    contenido: @Composable (Pantalla) -> Unit
) {
    val snackbar = remember { SnackbarHostState() }

    // Los avisos de éxito se muestran como Snackbar; los errores quedan junto a su formulario.
    LaunchedEffect(avisoExito) {
        if (avisoExito != null) {
            snackbar.showSnackbar(avisoExito.lineas.joinToString("\n"))
            onDescartarAviso()
        }
    }

    // El botón Atrás del sistema vuelve al inicio (con la misma transición) en vez de cerrar la app.
    BackHandler(enabled = pantalla != Pantalla.INICIO) { onNavegar(Pantalla.INICIO) }

    // Fade In al abrir la app: el contenido parte invisible y en el primer frame pasa a visible.
    var iniciada by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciada = true }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { BarraSuperior(pantalla = pantalla, onNavegar = onNavegar) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Cada pantalla vive en su propio AnimatedVisibility: la que se va hace Fade Out
            // y la nueva hace Fade In al mismo tiempo, por lo que el cambio se ve como un fundido.
            Pantalla.entries.forEach { destino ->
                AnimatedVisibility(
                    visible = iniciada && pantalla == destino,
                    enter = fadeIn(animationSpec = tween(DURACION_FADE_IN)),
                    exit = fadeOut(animationSpec = tween(DURACION_FADE_OUT)),
                    label = "pantalla-${destino.name.lowercase()}",
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = ANCHO_MAXIMO_CONTENIDO)
                        .fillMaxWidth()
                        .testTag("pantalla-${destino.name.lowercase()}")
                ) {
                    contenido(destino)
                }
            }

            NotificacionProgreso(
                mensaje = mensajeCarga,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            )
        }
    }
}

// Barra superior con el título de la pantalla actual y el menú desplegable (DropdownMenu).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(pantalla: Pantalla, onNavegar: (Pantalla) -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(stringResource(pantalla.titulo())) },
        navigationIcon = {
            if (pantalla != Pantalla.INICIO) {
                IconButton(onClick = { onNavegar(Pantalla.INICIO) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.accion_volver))
                }
            }
        },
        actions = {
            // El Box ancla el menú al botón, así se despliega justo debajo de los tres puntos.
            Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.accion_abrir_menu))
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    Pantalla.entries.forEach { destino ->
                        DropdownMenuItem(
                            text = { Text(stringResource(destino.titulo())) },
                            leadingIcon = { Icon(destino.icono(), contentDescription = null) },
                            trailingIcon = if (destino == pantalla) {
                                { Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.pantalla_actual)) }
                            } else {
                                null
                            },
                            onClick = {
                                menuAbierto = false
                                onNavegar(destino)
                            }
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

// Notificación de progreso: barra lineal arriba y tarjeta con CircularProgressIndicator y el mensaje.
// Aparece y desaparece con Fade In/Out según el estado de carga que publica el ViewModel.
@Composable
fun NotificacionProgreso(mensaje: String?, modifier: Modifier = Modifier) {
    // Se recuerda el último mensaje para que el texto no desaparezca antes que la animación de salida.
    val ultimoMensaje = remember { mutableStateOf("") }
    if (mensaje != null) SideEffect { ultimoMensaje.value = mensaje }

    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(300)),
        label = "notificacion-progreso",
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .testTag("notificacion-progreso")
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.inversePrimary
                    )
                    Text(mensaje ?: ultimoMensaje.value, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ContenidoAppPreview() {
    PizzeriaAppTheme(dynamicColor = false) {
        ContenidoApp(
            pantalla = Pantalla.INICIO,
            mensajeCarga = MensajesCarga.GENERANDO_RESUMEN,
            avisoExito = null,
            onNavegar = {},
            onDescartarAviso = {}
        ) {
            ContenidoInicio(
                resumen = ResumenSistema(2, 0, "Diego Fuentes"),
                cargando = true,
                onNavegar = {},
                onGenerarResumen = {}
            )
        }
    }
}
