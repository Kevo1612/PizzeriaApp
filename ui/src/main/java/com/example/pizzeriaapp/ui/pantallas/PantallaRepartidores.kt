package com.example.pizzeriaapp.ui.pantallas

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.ui.componentes.llamar

/** Seguimiento de repartidores: disponibilidad y pedidos que llevan en este momento. */
@Composable
fun PantallaRepartidores(viewModel: PizzeriaViewModel) {
    val repartidores by viewModel.repartidores.observeAsState(emptyList())
    val pedidos by viewModel.pedidos.observeAsState(emptyList())
    val contexto = LocalContext.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Titulo("Repartidores (${repartidores.size})") }

            items(repartidores, key = { it.nombre }) { repartidor ->
                val enRuta = pedidos.filter {
                    it.estado == EstadoPedido.EN_CAMINO && it.repartidor?.nombre == repartidor.nombre
                }
                Card(
                    modifier = Modifier.fillMaxWidth().animateItem(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (repartidor.disponible) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(repartidor.nombre, fontWeight = FontWeight.Bold)
                            Text("Zona: ${repartidor.zona}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (repartidor.disponible) "Disponible" else "En entrega",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            enRuta.forEach {
                                Text(
                                    "• Pedido #${it.idPedido} → ${it.cliente.nombre}, ${it.cliente.direccion}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        // Intent implícito: abre el marcador del teléfono
                        OutlinedButton(onClick = { llamar(contexto, repartidor.contacto) }) {
                            Text("Llamar")
                        }
                    }
                }
            }
        }
    }
}
