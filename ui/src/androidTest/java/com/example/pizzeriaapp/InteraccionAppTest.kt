package com.example.pizzeriaapp

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Pruebas en el emulador de las funcionalidades de la semana 6: Fade In inicial, menú desplegable,
// navegación entre pantallas y notificaciones de progreso conectadas al módulo :datos.
@RunWith(AndroidJUnit4::class)
class InteraccionAppTest {

    @get:Rule
    val regla = createAndroidComposeRule<MainActivity>()

    // Espera a que termine la carga inicial ("Cargando datos...") antes de cada prueba.
    @Before
    fun esperarCargaInicial() {
        regla.waitUntil(timeoutMillis = 5_000) { !existeProgreso() }
    }

    // Opción del menú desplegable (se busca dentro del popup para no confundirla con otros textos)
    private fun opcionDelMenu(texto: String) = regla.onNode(hasText(texto) and hasAnyAncestor(isPopup()))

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
}
