package com.example.pizzeriaapp

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.pantallas.ANCHO_MAXIMO_CONTENIDO
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pruebas de integración en el emulador (Vista + ViewModels + Modelo reales): Fade In inicial,
// menú desplegable, navegación, notificaciones de progreso y registros que cruzan pantallas.
@RunWith(AndroidJUnit4::class)
class InteraccionAppTest {

    @get:Rule
    val regla = createEmptyComposeRule()

    private lateinit var escenario: ActivityScenario<MainActivity>

    // Cada prueba parte con los datos iniciales: se reinicia el contenedor antes de abrir la app
    // y se espera a que termine la carga inicial ("Cargando datos...").
    @Before
    fun abrirApp() {
        ContenedorApp.reiniciar()
        escenario = ActivityScenario.launch(MainActivity::class.java)
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
    }

    @After
    fun cerrarApp() = escenario.close()

    // Opción del menú desplegable (se busca dentro del popup para no confundirla con otros textos)
    private fun opcionDelMenu(texto: String) = regla.onNode(hasText(texto) and hasAnyAncestor(isPopup()))

    // El título de la tarjeta y el botón comparten el texto "Registrar cliente"; se elige el que es clicable.
    private fun botonRegistrarCliente() = regla.onNode(hasText("Registrar cliente") and hasClickAction())

    private fun existeProgreso() =
        regla.onAllNodes(hasTestTag("notificacion-progreso")).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun pantallaPrincipalApareceConElResumen() {
        regla.onNodeWithTag("pantalla-inicio").assertIsDisplayed()
        regla.onNodeWithText("Resumen del sistema").assertIsDisplayed()
        regla.onNodeWithText("Clientes registrados: 2 · Pedidos realizados: 0 · Último cliente: Diego Fuentes")
            .assertIsDisplayed()
    }

    @Test
    fun menuDesplegableMuestraLasCuatroOpciones() {
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        listOf("Inicio", "Gestión de clientes", "Productos", "Pedidos").forEach { opcion ->
            opcionDelMenu(opcion).assertIsDisplayed()
        }
        // La pantalla actual se marca con un check
        regla.onNodeWithContentDescription("Pantalla actual").assertIsDisplayed()
    }

    @Test
    fun menuNavegaAClientesConFadeYProgreso() {
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Gestión de clientes").performClick()

        // Mientras se piden los datos al repositorio se muestra la notificación con su mensaje
        regla.onNodeWithText("Cargando clientes...").assertIsDisplayed()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        // La pantalla de inicio hizo Fade Out (ya no está en el árbol) y la de clientes Fade In
        regla.onNodeWithTag("pantalla-clientes").assertIsDisplayed()
        regla.onAllNodes(hasTestTag("pantalla-inicio")).assertCountEquals(0)
        regla.onNodeWithText("Clientes registrados (2)").assertExists()
    }

    @Test
    fun accesoRapidoYBotonAtrasVuelvenAlInicio() {
        regla.onNodeWithText("Productos").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithTag("pantalla-productos").assertIsDisplayed()
        regla.onNodeWithText("Inventario de ingredientes").assertExists()

        Espresso.pressBack()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithTag("pantalla-inicio").assertIsDisplayed()
    }

    @Test
    fun generarResumenMuestraMensajePersonalizado() {
        regla.onNodeWithText("Generar resumen").performClick()
        regla.onNodeWithText("Generando resumen...").assertIsDisplayed()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onAllNodesWithText("Generando resumen...").assertCountEquals(0)
    }

    @Test
    fun registrarPedidoDesdeElMenuActualizaElResumen() {
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Pedidos").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        regla.onNodeWithContentDescription("Agregar una unidad de Margarita").performScrollTo().performClick()
        regla.onNodeWithText("Registrar pedido").performScrollTo().performClick()
        regla.onNodeWithText("Registrando pedido...").assertIsDisplayed()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithText("Pedido N° 1").assertExists()

        regla.onNodeWithContentDescription("Volver al inicio").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithText("Clientes registrados: 2 · Pedidos realizados: 1 · Último cliente: Diego Fuentes")
            .assertIsDisplayed()
    }

    @Test
    fun clienteRegistradoApareceEnPedidosYEnElResumen() {
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Gestión de clientes").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        regla.onNodeWithText("Nombre").performTextInput("Camila Rojas")
        regla.onNodeWithText("Teléfono").performTextInput("+56 9 1234 5678")
        regla.onNodeWithText("Correo electrónico").performTextInput("camila.rojas@duocuc.cl")
        botonRegistrarCliente().performScrollTo().performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithText("Clientes registrados (3)").assertExists()

        // RegistroViewModel comparte el repositorio: la clienta aparece como opción en Pedidos
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Pedidos").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithText("Camila Rojas").assertIsDisplayed()

        // MainViewModel recalcula el resumen al volver al inicio
        regla.onNodeWithContentDescription("Volver al inicio").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithText("Clientes registrados: 3 · Pedidos realizados: 0 · Último cliente: Camila Rojas")
            .assertIsDisplayed()
    }

    @Test
    fun erroresDeValidacionSeMuestranYElFormularioConservaLoEscrito() {
        regla.onNodeWithText("Gestión de clientes").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        regla.onNodeWithText("Nombre").performTextInput("Ana Morales")
        regla.onNodeWithText("Teléfono").performTextInput("+56 9 1111 2222")
        regla.onNodeWithText("Correo electrónico").performTextInput("ana.morales@gmail.com")
        botonRegistrarCliente().performScrollTo().performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        regla.onNodeWithText("Ya existe un cliente con el correo ana.morales@gmail.com.").assertIsDisplayed()
        // Lo escrito sigue en el formulario (el estado vive en RegistroViewModel)
        regla.onNode(hasSetTextAction() and hasText("ana.morales@gmail.com")).assertExists()
    }

    @Test
    fun productosMuestraElInventarioDescontadoDespuesDeUnPedido() {
        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Pedidos").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        regla.onNodeWithContentDescription("Agregar una unidad de Pepperoni").performScrollTo().performClick()
        regla.onNodeWithContentDescription("Agregar una unidad de Pepperoni").performClick()
        regla.onNodeWithText("Registrar pedido").performScrollTo().performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }

        regla.onNodeWithContentDescription("Abrir menú").performClick()
        opcionDelMenu("Productos").performClick()
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
        // Pepperoni bajó de 8 a 6 (ahora hay dos ingredientes con 6: pepperoni y piña; con 8 solo queda jamón)
        regla.onAllNodesWithText("6 unidades").assertCountEquals(2)
        regla.onAllNodesWithText("8 unidades").assertCountEquals(1)
    }

    // Ajuste de la semana 7 tras probar en tablet: el contenido queda centrado y no pasa de 840 dp.
    // En el teléfono el ancho disponible es menor, así que la prueba también se cumple ahí.
    @Test
    fun contenidoNoSuperaElAnchoMaximoEnPantallasGrandes() {
        val ancho = regla.onNodeWithTag("pantalla-inicio").getBoundsInRoot().let { it.right - it.left }
        assertTrue("El contenido mide $ancho", ancho <= ANCHO_MAXIMO_CONTENIDO)
    }
}
