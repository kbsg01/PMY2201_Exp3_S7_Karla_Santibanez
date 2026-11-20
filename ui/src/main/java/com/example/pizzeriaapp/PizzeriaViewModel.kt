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

// Puente entre la lógica Kotlin (módulo :datos) y la interfaz Compose (módulo :ui).
// - Las operaciones del repositorio son suspend y se lanzan en viewModelScope (corrutinas).
// - El estado se publica con LiveData; Compose lo observa con observeAsState() y se recompone solo.
// - El ViewModel sobrevive a la rotación de pantalla, por lo que los datos no se pierden.
class PizzeriaViewModel(
    private val repositorio: RepositorioPizzeria = RepositorioPizzeria()
) : ViewModel() {

    private val _estado = MutableLiveData<EstadoSistema>()
    val estado: LiveData<EstadoSistema> = _estado

    // Resumen derivado del estado: se recalcula cada vez que cambian clientes o pedidos.
    val resumen: LiveData<ResumenSistema> = _estado.map { it.resumen }

    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    private val _aviso = MutableLiveData<Aviso?>(null)
    val aviso: LiveData<Aviso?> = _aviso

    val menu = repositorio.menu

    init {
        ejecutar { _estado.value = repositorio.cargar() }
    }

    fun registrarCliente(nombre: String, telefono: String, correo: String, alRegistrar: () -> Unit) = ejecutar {
        when (val r = repositorio.registrarCliente(nombre, telefono, correo)) {
            is Resultado.Exito -> {
                _estado.value = r.valor
                _aviso.value = Aviso(listOf("Cliente ${r.valor.resumen.ultimoCliente} registrado."), esError = false, origen = Origen.CLIENTE)
                alRegistrar()
            }
            is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.CLIENTE)
        }
    }

    fun registrarPedido(correoCliente: String, cantidades: Map<String, Int>, alRegistrar: () -> Unit) = ejecutar {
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

    // Lanza una operación en segundo plano; mientras dura, la interfaz muestra el indicador de carga.
    private fun ejecutar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _cargando.value = true
            try {
                bloque()
            } finally {
                _cargando.value = false
            }
        }
    }
}
