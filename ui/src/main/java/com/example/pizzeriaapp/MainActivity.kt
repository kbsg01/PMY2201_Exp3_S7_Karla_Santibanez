package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.pantallas.AppPizzeria
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

// MainActivity solo arma la aplicación: obtiene los tres ViewModels desde el contenedor
// y se los entrega a la Vista (AppPizzeria). No contiene lógica.
class MainActivity : ComponentActivity() {

    // by viewModels(): cada ViewModel se conserva al rotar la pantalla
    private val mainViewModel: MainViewModel by viewModels { ContenedorApp.fabricaViewModels }
    private val registroViewModel: RegistroViewModel by viewModels { ContenedorApp.fabricaViewModels }
    private val consultaViewModel: ConsultaViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme(dynamicColor = false) {
                AppPizzeria(
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel
                )
            }
        }
    }
}
