package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.pantallas.AppPizzeria
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

// MainActivity conecta la lógica con la interfaz: obtiene el ViewModel (que usa el repositorio
// del módulo :datos) y se lo entrega a AppPizzeria, que contiene la barra con el menú y las pantallas.
class MainActivity : ComponentActivity() {

    // by viewModels(): el mismo ViewModel se conserva al rotar la pantalla
    private val viewModel: PizzeriaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme(dynamicColor = false) {
                AppPizzeria(viewModel = viewModel)
            }
        }
    }
}
