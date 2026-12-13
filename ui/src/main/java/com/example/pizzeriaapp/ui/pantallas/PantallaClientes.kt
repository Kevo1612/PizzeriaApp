package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.Cliente
import com.example.pizzeriaapp.datos.ResumenClientes
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.componentes.FilaDato
import com.example.pizzeriaapp.ui.componentes.ListaVacia
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.utilidades.Formateador
import com.example.pizzeriaapp.utilidades.Validaciones

/** Gestión de clientes: registro, listado dinámico y resumen con progreso. */
@Composable
fun PantallaClientes(viewModel: PizzeriaViewModel) {
    val clientes by viewModel.clientes.observeAsState(emptyList())
    val seleccionado by viewModel.clienteSeleccionado.observeAsState()
    val resumenClientes by viewModel.resumenClientes.observeAsState()
    val carga by viewModel.carga.observeAsState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { FormularioCliente(onRegistrar = viewModel::registrarCliente) }

            item {
                FilledTonalButton(
                    onClick = viewModel::generarResumenClientes,
                    enabled = carga == null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Assessment, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generar resumen de clientes")
                }
            }

            // El resumen aparece con Fade In al terminar la notificación de progreso
            item {
                AnimatedVisibility(
                    visible = resumenClientes != null,
                    enter = fadeIn(tween(Animaciones.FADE_IN_PANTALLA)),
                    exit = fadeOut(tween(Animaciones.FADE_OUT_PANTALLA))
                ) {
                    resumenClientes?.let { TarjetaResumenClientes(it) }
                }
            }

            item { Titulo("Clientes (toca uno para seleccionarlo)") }

            if (clientes.isEmpty()) {
                item { ListaVacia("Aún no hay clientes registrados.") }
            }

            // La clave coincide con equals() de Cliente (nombre + correo), así nunca se repite
            items(clientes, key = { "${it.nombre}|${it.correo}" }) { cliente ->
                TarjetaCliente(
                    cliente = cliente,
                    seleccionado = cliente == seleccionado,
                    onClick = { viewModel.seleccionarCliente(cliente) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun FormularioCliente(onRegistrar: (String, String, String) -> Boolean) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }

    // Validaciones (módulo utilidades) mientras el usuario escribe
    val errorCorreo = if (correo.isNotEmpty()) Validaciones.mensajeErrorCorreo(correo) else null
    val errorTelefono = if (telefono.isNotEmpty()) Validaciones.mensajeErrorTelefono(telefono) else null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Titulo("Registrar cliente")

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it },
                label = { Text("Correo") },
                singleLine = true,
                isError = errorCorreo != null,
                supportingText = { errorCorreo?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it },
                label = { Text("Teléfono (ej: +56912345678)") },
                singleLine = true,
                isError = errorTelefono != null,
                supportingText = { errorTelefono?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (onRegistrar(nombre, correo, telefono)) {
                        nombre = ""
                        correo = ""
                        telefono = ""
                    }
                }
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Registrar cliente")
            }
        }
    }
}

@Composable
private fun TarjetaResumenClientes(resumen: ResumenClientes) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Titulo("Resumen de clientes")
            FilaDato("Clientes registrados", resumen.totalClientes.toString())
            FilaDato("Clientes con pedidos", resumen.clientesConPedidos.toString())
            FilaDato(
                "Mejor cliente",
                resumen.mejorCliente?.let {
                    "${it.nombre} (${Formateador.formatearPrecio(it.totalGastado)})"
                } ?: "Sin pedidos aún"
            )
            Spacer(modifier = Modifier.height(4.dp))
            resumen.detalle.forEach { detalle ->
                Text(
                    "• ${detalle.nombre}: ${detalle.cantidadPedidos} pedido(s), " +
                            Formateador.formatearPrecio(detalle.totalGastado),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun TarjetaCliente(
    cliente: Cliente,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (seleccionado) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = cliente.nombre + if (seleccionado) "  (seleccionado)" else "",
                fontWeight = FontWeight.Bold
            )
            Text(cliente.correo, style = MaterialTheme.typography.bodyMedium)
            Text(
                Formateador.formatearTelefono(cliente.telefono),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
