package com.example.pizzeriaapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.example.pizzeriaapp.ui.pantallas.PantallaHospedada
import com.example.pizzeriaapp.ui.pantallas.PantallaNuevoPedido
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/** Formulario de pedido en su propia Activity. */
class NuevoPedidoActivity : ComponentActivity() {

    private val viewModel: PizzeriaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion()) return
        setContent {
            PizzeriaAppTheme {
                PantallaHospedada("Nuevo pedido", viewModel, onVolver = { finish() }) {
                    PantallaNuevoPedido(viewModel, onPedidoCreado = ::irAlPedido)
                }
            }
        }
    }

    /** Intent explícito (clase destino) + data = enlace al pedido recién creado. */
    private fun irAlPedido() {
        val id = viewModel.ultimoPedidoId
        val intent = if (id != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/$id"), this, PedidosActivity::class.java)
        } else {
            Intent(this, PedidosActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
