package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.EventoHistorial
import com.example.pizzeriaapp.datos.TipoEvento
import com.example.pizzeriaapp.datos.filtrarHistorial
import com.example.pizzeriaapp.ui.componentes.ListaVacia
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import java.time.format.DateTimeFormatter

private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")

/**
 * EFT – Paso 3: historial de actividades en tiempo real.
 * Cada pedido creado, cambio de estado, cancelación, eliminación o recordatorio queda registrado
 * con la hora y la persona que lo hizo. Se puede buscar por cliente, pedido (#3) o detalle,
 * y filtrar por tipo de actividad.
 */
@Composable
fun PantallaHistorial(viewModel: PizzeriaViewModel) {
    val eventos by viewModel.historial.observeAsState(emptyList())
    val busqueda by viewModel.busquedaHistorial.observeAsState("")
    var tipoSeleccionado by rememberSaveable { mutableStateOf(-1) }

    val tipo = TipoEvento.entries.getOrNull(tipoSeleccionado)
    val lista = remember(eventos, busqueda, tipoSeleccionado) {
        eventos.filtrarHistorial(busqueda, tipo)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = viewModel::buscarEnHistorial,
                    label = { Text("Buscar por cliente, #pedido o detalle") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) {
                            IconButton(onClick = { viewModel.buscarEnHistorial("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = tipoSeleccionado == -1,
                        onClick = { tipoSeleccionado = -1 },
                        label = { Text("Todos") }
                    )
                    TipoEvento.entries.forEach { opcion ->
                        FilterChip(
                            selected = tipoSeleccionado == opcion.ordinal,
                            onClick = { tipoSeleccionado = opcion.ordinal },
                            label = { Text(opcion.etiqueta) }
                        )
                    }
                }
            }

            item { Titulo("Actividades (${lista.size} de ${eventos.size})") }

            if (lista.isEmpty()) {
                item {
                    ListaVacia(
                        if (eventos.isEmpty()) "Todavía no hay actividades registradas."
                        else "Ninguna actividad coincide con la búsqueda."
                    )
                }
            }

            items(lista, key = { it.id }) { evento ->
                TarjetaEvento(evento, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun colorTipo(tipo: TipoEvento): Color = when (tipo) {
    TipoEvento.CREADO -> MaterialTheme.colorScheme.primary
    TipoEvento.ESTADO -> MaterialTheme.colorScheme.secondary
    TipoEvento.CANCELADO, TipoEvento.ELIMINADO -> MaterialTheme.colorScheme.error
    TipoEvento.RECORDATORIO -> MaterialTheme.colorScheme.tertiary
    TipoEvento.CLIENTE -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun TarjetaEvento(evento: EventoHistorial, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val titulo = buildString {
                append(evento.tipo.etiqueta)
                evento.idPedido?.let { append(" · Pedido #$it") }
            }
            Text(titulo, fontWeight = FontWeight.Bold, color = colorTipo(evento.tipo))
            Text("Cliente: ${evento.cliente}", style = MaterialTheme.typography.bodyMedium)
            Text(evento.detalle, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${evento.momento.format(FORMATO_FECHA)} · por ${evento.usuario}",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
