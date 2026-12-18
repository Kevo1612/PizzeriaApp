package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.ResumenGeneral
import com.example.pizzeriaapp.ui.componentes.EntradaEscalonada
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.navegacion.permitidaPara
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.ui.R

/**
 * Pantalla principal: saludo, resumen general y accesos rápidos a cada funcionalidad.
 * El resumen aparece con Fade In cuando termina la carga inicial de datos.
 */
@Composable
fun PantallaInicio(
    viewModel: PizzeriaViewModel,
    onNavegar: (Pantalla) -> Unit = { viewModel.navegarA(it) }
) {
    val resumen by viewModel.resumen.observeAsState()
    val sesion by viewModel.sesion.observeAsState()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .contenidoResponsivo()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Semana 8: logotipo de la pizzería (Image)
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logotipo de la pizzería",
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.CenterHorizontally)
            )

            Text(
                text = "Bienvenidos a la mejor pizzería de la ciudad",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            // EFT: saludo con el nombre y el perfil de quien inició sesión
            sesion?.let {
                Text(
                    text = "Hola, ${it.nombre} · ${it.rol.etiqueta}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            // Fade In del resumen: solo se muestra cuando los datos ya fueron cargados
            // (el resumen global es solo para el personal)
            AnimatedVisibility(
                visible = resumen != null && sesion?.esPersonal == true,
                enter = fadeIn(tween(Animaciones.FADE_IN_PANTALLA)),
                exit = fadeOut(tween(Animaciones.FADE_OUT_PANTALLA))
            ) {
                resumen?.let { TarjetaResumen(it) }
            }

            Titulo("¿Qué quieres hacer?")

            // Accesos rápidos: misma navegación que el menú desplegable
            Pantalla.entries
                .filter { it != Pantalla.INICIO && it.permitidaPara(sesion) }
                .forEachIndexed { indice, pantalla ->
                    EntradaEscalonada(indice = indice) {
                        TarjetaAcceso(
                            pantalla = pantalla,
                            onClick = { onNavegar(pantalla) }
                        )
                    }
                }
        }
    }
}

@Composable
private fun TarjetaResumen(resumen: ResumenGeneral) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Titulo("Resumen")
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = resumen.mensaje(),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun TarjetaAcceso(pantalla: Pantalla, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                pantalla.icono,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(pantalla.opcionMenu, fontWeight = FontWeight.Bold)
                Text(pantalla.descripcion, style = MaterialTheme.typography.bodyMedium)
            }
            FilledTonalButton(onClick = onClick) { Text("Abrir") }
        }
    }
}
