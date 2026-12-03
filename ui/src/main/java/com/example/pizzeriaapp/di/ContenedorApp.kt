package com.example.pizzeriaapp.di

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

// Demora que simula la consulta a una base de datos; permite ver el indicador de progreso.
private const val LATENCIA_SIMULADA_MS = 900L

// Contenedor de dependencias manual (sin librerías, para mantenerlo simple - KISS).
// Es el único lugar que conoce las implementaciones concretas: los ViewModels reciben
// interfaces por constructor, así se pueden probar con repositorios falsos.
object ContenedorApp {

    private class Repositorios {
        private val almacen = AlmacenLocal(latenciaMs = LATENCIA_SIMULADA_MS)
        val clientes: RepositorioClientes = RepositorioClientesLocal(almacen)
        val productos: RepositorioProductos = RepositorioProductosLocal(almacen)
        val pedidos: RepositorioPedidos = RepositorioPedidosLocal(almacen, productos)
    }

    // Los tres ViewModels comparten los mismos repositorios (los mismos datos)
    private var repositorios = Repositorios()

    val fabricaViewModels: ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(repositorios.clientes, repositorios.pedidos) }
        initializer { RegistroViewModel(repositorios.clientes, repositorios.pedidos, repositorios.productos) }
        initializer { ConsultaViewModel(repositorios.productos) }
    }

    // Las pruebas instrumentadas parten cada caso con los datos iniciales
    @VisibleForTesting
    fun reiniciar() {
        repositorios = Repositorios()
    }
}
