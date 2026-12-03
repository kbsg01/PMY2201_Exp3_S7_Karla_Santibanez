package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.logica.totalEstimado
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.utilidades.RANGO_CANTIDAD
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.formatearPesos
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ViewModel de los formularios de registro (clientes y pedidos) y sus listados.
// Guarda el estado de los formularios, llama al Modelo y prepara los datos para la Vista.
// Las validaciones y cálculos de negocio están en :datos y :utilidades, no aquí.
class RegistroViewModel(
    private val clientes: RepositorioClientes,
    private val pedidos: RepositorioPedidos,
    productos: RepositorioProductos
) : ViewModel() {

    private val menu = productos.obtenerMenu()
    val productosDisponibles: List<String> = menu.map { it.nombre }
    val preciosProductos: Map<String, String> = menu.associate { it.nombre to formatearPesos(it.precio) }

    private val _formularioCliente = MutableLiveData(FormularioClienteUi())
    val formularioCliente: LiveData<FormularioClienteUi> = _formularioCliente

    private val _listaClientes = MutableLiveData<List<FilaClienteUi>>(emptyList())
    val listaClientes: LiveData<List<FilaClienteUi>> = _listaClientes

    private val _listaPedidos = MutableLiveData<List<PedidoUi>>(emptyList())
    val listaPedidos: LiveData<List<PedidoUi>> = _listaPedidos

    private val _borrador = MutableLiveData(BorradorPedido())
    val borrador: LiveData<BorradorPedido> = _borrador

    private val _aviso = MutableLiveData<Aviso?>(null)
    val aviso: LiveData<Aviso?> = _aviso

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    // Copia de los clientes del Modelo: se usa para el total estimado y el cliente propuesto
    private var clientesActuales: List<Cliente> = emptyList()
    private var correoElegido: String? = null

    fun cargar(mensaje: String = MensajesCarga.CARGANDO_CLIENTES) {
        viewModelScope.launch { carga.mientras(mensaje) { refrescarListas() } }
    }

    // --- Formulario de cliente ---
    fun cambiarNombre(valor: String) = actualizarFormulario { copy(nombre = valor.take(60)) }
    fun cambiarTelefono(valor: String) = actualizarFormulario { copy(telefono = valor.take(20)) }
    fun cambiarCorreo(valor: String) = actualizarFormulario { copy(correo = valor.take(80)) }

    fun registrarCliente() {
        val datos = _formularioCliente.value ?: return
        viewModelScope.launch {
            carga.mientras(MensajesCarga.REGISTRANDO_CLIENTE) {
                when (val r = clientes.registrarCliente(datos.nombre, datos.telefono, datos.correo)) {
                    is Resultado.Exito -> {
                        _formularioCliente.value = FormularioClienteUi()
                        _aviso.value = Aviso(listOf("Cliente ${r.valor.nombre} registrado."), esError = false, origen = Origen.CLIENTE)
                        refrescarListas()
                    }
                    is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.CLIENTE)
                }
            }
        }
    }

    // --- Formulario de pedido ---
    fun elegirCliente(correo: String) {
        correoElegido = correo
        publicarBorrador(_borrador.value?.cantidades.orEmpty())
    }

    fun cambiarCantidad(producto: String, cantidad: Int) {
        val cantidades = _borrador.value?.cantidades.orEmpty() + (producto to cantidad.coerceIn(0, RANGO_CANTIDAD.last))
        publicarBorrador(cantidades)
    }

    fun registrarPedido() {
        val actual = _borrador.value ?: return
        val correo = actual.correoCliente ?: return
        viewModelScope.launch {
            carga.mientras(MensajesCarga.REGISTRANDO_PEDIDO) {
                when (val r = pedidos.registrarPedido(correo, actual.cantidades)) {
                    is Resultado.Exito -> {
                        refrescarListas()
                        publicarBorrador(emptyMap())
                        val numero = _listaPedidos.value?.size ?: 0
                        _aviso.value = Aviso(listOf("Pedido N° $numero registrado."), esError = false, origen = Origen.PEDIDO)
                    }
                    is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.PEDIDO)
                }
            }
        }
    }

    fun descartarAviso() {
        _aviso.value = null
    }

    // --- Apoyo ---
    private suspend fun refrescarListas() {
        val (listaClientes, listaPedidos) = coroutineScope {
            val c = async { clientes.obtenerClientes() }
            val p = async { pedidos.obtenerPedidos() }
            c.await() to p.await()
        }
        clientesActuales = listaClientes
        _listaClientes.value = listaClientes.asReversed().map { cliente ->
            FilaClienteUi(cliente.nombre, cliente.contacto(), cliente.correo, listaPedidos.count { it.cliente == cliente })
        }
        _listaPedidos.value = listaPedidos.mapIndexed { i, pedido -> pedido.aUi(i + 1) }.asReversed()
        publicarBorrador(_borrador.value?.cantidades.orEmpty())
    }

    // Por defecto se propone el último cliente registrado
    private fun publicarBorrador(cantidades: Map<String, Int>) {
        val cliente = clientesActuales.find { it.correo == correoElegido } ?: clientesActuales.lastOrNull()
        _borrador.value = BorradorPedido(
            correoCliente = cliente?.correo,
            cantidades = cantidades,
            total = formatearPesos(totalEstimado(menu, cantidades, cliente))
        )
    }

    private fun actualizarFormulario(cambio: FormularioClienteUi.() -> FormularioClienteUi) {
        _formularioCliente.value = (_formularioCliente.value ?: FormularioClienteUi()).cambio()
        if (_aviso.value?.origen == Origen.CLIENTE && _aviso.value?.esError == true) _aviso.value = null
    }

    private fun Pedido.aUi(numero: Int) = PedidoUi(
        numero = numero,
        cliente = nombreCliente(),
        detalle = productos.groupingBy { it.nombre }.eachCount().entries.joinToString { (nombre, cantidad) -> "$cantidad x $nombre" },
        total = formatearPesos(totales().total),
        estado = estado.etiqueta
    )
}
