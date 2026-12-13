package com.example.pizzeriaapp.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.viewmodel.EstadoCarga
import com.example.pizzeriaapp.ui.viewmodel.MensajeUi
import kotlinx.coroutines.delay

/** Ancho máximo del contenido: en tablets o en horizontal el contenido queda centrado. */
val ANCHO_MAXIMO = 640.dp

/** Modificador común para que las pantallas se adapten a distintos tamaños. */
fun Modifier.contenidoResponsivo(): Modifier = this
    .fillMaxWidth()
    .widthIn(max = ANCHO_MAXIMO)

@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

/**
 * Notificación de progreso: aparece con Fade In mientras [estado] no es null
 * y desaparece con Fade Out cuando la tarea termina.
 * Muestra un CircularProgressIndicator, el mensaje de la tarea y una barra
 * LinearProgressIndicator con el porcentaje de avance.
 */
@Composable
fun NotificacionProgreso(estado: EstadoCarga?) {
    // Se recuerda el último estado para que el texto no desaparezca durante el Fade Out
    var ultimoEstado by remember { mutableStateOf(EstadoCarga("Cargando datos...")) }
    if (estado != null) ultimoEstado = estado

    AnimatedVisibility(
        visible = estado != null,
        enter = fadeIn(tween(Animaciones.FADE_ELEMENTO)),
        exit = fadeOut(tween(Animaciones.FADE_ELEMENTO))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                // Bloquea toques al contenido mientras se carga
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .padding(32.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = ultimoEstado.mensaje,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )

                    ultimoEstado.progreso?.let { progreso ->
                        // La barra avanza de forma suave entre un paso y otro
                        val progresoAnimado by animateFloatAsState(
                            targetValue = progreso,
                            animationSpec = tween(500),
                            label = "progreso"
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { progresoAnimado },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${(progresoAnimado * 100).toInt()} %",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

/** Mensaje de éxito/error que entra con Fade In y se oculta solo después de 3 segundos. */
@Composable
fun MensajeFlotante(
    mensaje: MensajeUi?,
    onOcultar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ultimo by remember { mutableStateOf(MensajeUi("", false)) }
    if (mensaje != null) ultimo = mensaje

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            delay(3000)
            onOcultar()
        }
    }

    AnimatedVisibility(
        visible = mensaje != null,
        modifier = modifier,
        enter = fadeIn(tween(Animaciones.FADE_ELEMENTO)),
        exit = fadeOut(tween(Animaciones.FADE_ELEMENTO))
    ) {
        val color = if (ultimo.esError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
        Card(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = ANCHO_MAXIMO)
                .fillMaxWidth()
                .clickable(onClick = onOcultar),
            colors = CardDefaults.cardColors(containerColor = color),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Text(
                text = ultimo.texto,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/**
 * Hace aparecer un elemento con Fade In escalonado según su [indice]
 * (cada elemento entra un poco después que el anterior).
 */
@Composable
fun EntradaEscalonada(indice: Int, contenido: @Composable () -> Unit) {
    val estado = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = estado,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = Animaciones.FADE_IN_PANTALLA,
                delayMillis = 120 * indice
            )
        )
    ) {
        contenido()
    }
}

/** Texto informativo cuando una lista está vacía. */
@Composable
fun ListaVacia(texto: String) {
    Text(
        text = texto,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

/** Fila "etiqueta: valor" usada en las tarjetas de resumen. */
@Composable
fun FilaDato(etiqueta: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        Text(valor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}
