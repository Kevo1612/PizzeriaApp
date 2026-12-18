package com.example.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.pantallas.PantallaHospedada
import com.example.pizzeriaapp.ui.pantallas.PantallaRepartidores
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Seguimiento de repartidores en su propia Activity. */
class RepartidoresActivity : ComponentActivity() {

    private val viewModel: PizzeriaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion()) return
        setContent {
            PizzeriaAppTheme {
                PantallaHospedada("Repartidores", viewModel, onVolver = { finish() }) {
                    PantallaRepartidores(viewModel)
                }
            }
        }
    }
}
