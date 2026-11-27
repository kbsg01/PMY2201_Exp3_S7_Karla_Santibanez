package com.example.pizzeriaapp

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.repositorio.EstadoSistema
import com.example.pizzeriaapp.datos.repositorio.RepositorioPizzeria
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.launch

// Formulario que originó un aviso: así cada error se muestra junto al formulario correspondiente.
enum class Origen { CLIENTE, PEDIDO }

// Aviso que la pantalla muestra después de una operación (éxito o lista de errores).
data class Aviso(val lineas: List<String>, val esError: Boolean, val origen: Origen)

// Pantallas de la aplicación. El menú desplegable de la barra superior navega entre ellas.
enum class Pantalla { INICIO, CLIENTES, PRODUCTOS, PEDIDOS }

// Mensajes que acompañan al indicador de progreso mientras se cargan datos del módulo :datos.
object MensajesCarga {
    const val CARGANDO_DATOS = "Cargando datos..."
    const val GENERANDO_RESUMEN = "Generando resumen..."
    const val CARGANDO_CLIENTES = "Cargando clientes..."
    const val CARGANDO_PRODUCTOS = "Cargando productos e inventario..."
    const val CARGANDO_PEDIDOS = "Cargando pedidos..."
    const val REGISTRANDO_CLIENTE = "Registrando cliente..."
    const val REGISTRANDO_PEDIDO = "Registrando pedido..."

    fun alAbrir(pantalla: Pantalla): String = when (pantalla) {
        Pantalla.INICIO -> GENERANDO_RESUMEN
        Pantalla.CLIENTES -> CARGANDO_CLIENTES
        Pantalla.PRODUCTOS -> CARGANDO_PRODUCTOS
        Pantalla.PEDIDOS -> CARGANDO_PEDIDOS
    }
}

// Demora que simula la consulta a una base de datos; permite ver el indicador de progreso.
private const val LATENCIA_SIMULADA_MS = 900L

// Puente entre la lógica Kotlin (módulo :datos) y la interfaz Compose (módulo :ui).
// - Las operaciones del repositorio son suspend y se lanzan en viewModelScope (corrutinas).
// - El estado se publica con LiveData; Compose lo observa con observeAsState() y se recompone solo.
// - El ViewModel sobrevive a la rotación de pantalla, por lo que los datos y la pantalla actual no se pierden.
class PizzeriaViewModel(
    private val repositorio: RepositorioPizzeria = RepositorioPizzeria(latenciaMs = LATENCIA_SIMULADA_MS)
) : ViewModel() {

    private val _estado = MutableLiveData<EstadoSistema>()
    val estado: LiveData<EstadoSistema> = _estado

    // Resumen derivado del estado: se recalcula cada vez que cambian clientes o pedidos.
    val resumen: LiveData<ResumenSistema> = _estado.map { it.resumen }

    private val _pantalla = MutableLiveData(Pantalla.INICIO)
    val pantalla: LiveData<Pantalla> = _pantalla

    // Mensaje del indicador de progreso; null cuando no hay ninguna operación en curso.
    private val _mensajeCarga = MutableLiveData<String?>(null)
    val mensajeCarga: LiveData<String?> = _mensajeCarga
    val cargando: LiveData<Boolean> = _mensajeCarga.map { it != null }

    private val _aviso = MutableLiveData<Aviso?>(null)
    val aviso: LiveData<Aviso?> = _aviso

    val menu = repositorio.menu

    // Cantidad de operaciones en curso: el indicador se oculta solo cuando terminan todas.
    // Se modifica siempre en el hilo principal (viewModelScope), por eso no necesita sincronización.
    private var operacionesActivas = 0

    init {
        ejecutar(MensajesCarga.CARGANDO_DATOS) { _estado.value = repositorio.cargar() }
    }

    // Cambia de pantalla y vuelve a pedir los datos al repositorio mientras se muestra el progreso.
    fun navegarA(destino: Pantalla) {
        if (destino == _pantalla.value) return
        _pantalla.value = destino
        _aviso.value = null
        ejecutar(MensajesCarga.alAbrir(destino)) { _estado.value = repositorio.cargar() }
    }

    fun generarResumen() = ejecutar(MensajesCarga.GENERANDO_RESUMEN) { _estado.value = repositorio.cargar() }

    fun registrarCliente(nombre: String, telefono: String, correo: String, alRegistrar: () -> Unit) =
        ejecutar(MensajesCarga.REGISTRANDO_CLIENTE) {
            when (val r = repositorio.registrarCliente(nombre, telefono, correo)) {
                is Resultado.Exito -> {
                    _estado.value = r.valor
                    _aviso.value = Aviso(listOf("Cliente ${r.valor.resumen.ultimoCliente} registrado."), esError = false, origen = Origen.CLIENTE)
                    alRegistrar()
                }
                is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.CLIENTE)
            }
        }

    fun registrarPedido(correoCliente: String, cantidades: Map<String, Int>, alRegistrar: () -> Unit) =
        ejecutar(MensajesCarga.REGISTRANDO_PEDIDO) {
            when (val r = repositorio.registrarPedido(correoCliente, cantidades)) {
                is Resultado.Exito -> {
                    _estado.value = r.valor
                    _aviso.value = Aviso(listOf("Pedido N° ${r.valor.pedidos.size} registrado."), esError = false, origen = Origen.PEDIDO)
                    alRegistrar()
                }
                is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.PEDIDO)
            }
        }

    fun descartarAviso() {
        _aviso.value = null
    }

    // Lanza una operación en segundo plano; mientras dura, la interfaz muestra el indicador con el mensaje.
    private fun ejecutar(mensaje: String, bloque: suspend () -> Unit) {
        viewModelScope.launch {
            operacionesActivas++
            _mensajeCarga.value = mensaje
            try {
                bloque()
            } finally {
                operacionesActivas--
                if (operacionesActivas == 0) _mensajeCarga.value = null
            }
        }
    }
}
