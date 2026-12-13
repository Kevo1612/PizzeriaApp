package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.pizzeriaapp.ui.componentes.MensajeFlotante
import com.example.pizzeriaapp.ui.componentes.NotificacionProgreso
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel

/**
 * Marco común de las Activity de la Semana 8 (Pedidos, Nuevo pedido, Repartidores):
 * misma barra superior que PizzeriaApp pero con botón "volver" que cierra la Activity,
 * mensajes flotantes y notificación de progreso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHospedada(
    titulo: String,
    viewModel: PizzeriaViewModel,
    onVolver: () -> Unit,
    contenido: @Composable () -> Unit
) {
    val mensaje by viewModel.mensaje.observeAsState()
    val carga by viewModel.carga.observeAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(titulo, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            contenido()
            MensajeFlotante(
                mensaje = mensaje,
                onOcultar = viewModel::limpiarMensaje,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            NotificacionProgreso(estado = carga)
        }
    }
}
