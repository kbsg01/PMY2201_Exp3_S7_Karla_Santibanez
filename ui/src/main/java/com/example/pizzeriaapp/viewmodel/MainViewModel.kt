package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ViewModel de la pantalla de inicio: resumen del sistema y pantalla actual de la navegación.
// Depende de interfaces del Modelo, no de implementaciones (DIP), y no conoce ningún Composable.
class MainViewModel(
    private val clientes: RepositorioClientes,
    private val pedidos: RepositorioPedidos
) : ViewModel() {

    private val _pantalla = MutableLiveData(Pantalla.INICIO)
    val pantalla: LiveData<Pantalla> = _pantalla

    private val _resumen = MutableLiveData(ResumenSistema.VACIO)
    val resumen: LiveData<ResumenSistema> = _resumen

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    init {
        actualizarResumen(MensajesCarga.CARGANDO_DATOS)
    }

    fun navegarA(destino: Pantalla) {
        if (destino == _pantalla.value) return
        _pantalla.value = destino
        // Al volver al inicio se recalcula el resumen con lo registrado en las otras pantallas
        if (destino == Pantalla.INICIO) actualizarResumen()
    }

    fun actualizarResumen(mensaje: String = MensajesCarga.GENERANDO_RESUMEN) {
        viewModelScope.launch {
            carga.mientras(mensaje) {
                // Las dos consultas se hacen en paralelo
                _resumen.value = coroutineScope {
                    val listaClientes = async { clientes.obtenerClientes() }
                    val listaPedidos = async { pedidos.obtenerPedidos() }
                    ResumenSistema.de(listaClientes.await(), listaPedidos.await())
                }
            }
        }
    }
}
