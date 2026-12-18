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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.Cliente
import com.example.pizzeriaapp.datos.OrdenCliente
import com.example.pizzeriaapp.datos.ResumenClientes
import com.example.pizzeriaapp.datos.organizarClientes
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.componentes.FilaDato
import com.example.pizzeriaapp.ui.componentes.ListaVacia
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.utilidades.Formateador
import com.example.pizzeriaapp.utilidades.Validaciones

/**
 * Gestión de clientes (EFT – CRUD): registrar, editar, eliminar, buscar, ordenar,
 * ver su historial y generar el resumen con progreso.
 */
@Composable
fun PantallaClientes(viewModel: PizzeriaViewModel) {
    val clientes by viewModel.clientes.observeAsState(emptyList())
    val seleccionado by viewModel.clienteSeleccionado.observeAsState()
    val resumenClientes by viewModel.resumenClientes.observeAsState()
    val carga by viewModel.carga.observeAsState()

    var editando by remember { mutableStateOf<Cliente?>(null) }
    var porEliminar by remember { mutableStateOf<Cliente?>(null) }
    var texto by rememberSaveable { mutableStateOf("") }
    var ordenSel by rememberSaveable { mutableStateOf(0) }
    var menuOrden by remember { mutableStateOf(false) }

    val orden = OrdenCliente.entries.getOrElse(ordenSel) { OrdenCliente.NOMBRE_AZ }
    val lista = remember(clientes, texto, ordenSel) { clientes.organizarClientes(texto, orden) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FormularioCliente(
                    editando = editando,
                    onGuardar = { nombre, correo, telefono, direccion ->
                        val original = editando
                        val exito = if (original == null) {
                            viewModel.registrarCliente(nombre, correo, telefono, direccion)
                        } else {
                            viewModel.actualizarCliente(original, nombre, correo, telefono, direccion)
                        }
                        if (exito) editando = null
                        exito
                    },
                    onCancelarEdicion = { editando = null }
                )
            }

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

            // EFT: búsqueda y orden de la lista
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it },
                        label = { Text("Buscar por nombre, correo, teléfono o dirección") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (texto.isNotEmpty()) {
                                IconButton(onClick = { texto = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box {
                        OutlinedButton(onClick = { menuOrden = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.FilterList, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ordenar: ${orden.etiqueta}")
                        }
                        DropdownMenu(expanded = menuOrden, onDismissRequest = { menuOrden = false }) {
                            OrdenCliente.entries.forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(opcion.etiqueta) },
                                    onClick = {
                                        ordenSel = opcion.ordinal
                                        menuOrden = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Titulo(
                    if (lista.size == clientes.size) "Clientes (${clientes.size}) · toca uno para seleccionarlo"
                    else "Clientes (${lista.size} de ${clientes.size})"
                )
            }

            if (clientes.isEmpty()) {
                item { ListaVacia("Aún no hay clientes registrados.") }
            } else if (lista.isEmpty()) {
                item { ListaVacia("Ningún cliente coincide con la búsqueda.") }
            }

            // La clave coincide con equals() de Cliente (nombre + correo), así nunca se repite
            items(lista, key = { "${it.nombre}|${it.correo}" }) { cliente ->
                TarjetaCliente(
                    cliente = cliente,
                    seleccionado = cliente == seleccionado,
                    onClick = { viewModel.seleccionarCliente(cliente) },
                    onEditar = { editando = cliente },
                    onEliminar = { porEliminar = cliente },
                    onHistorial = { viewModel.verHistorialDe(cliente) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Confirmación antes de eliminar
    porEliminar?.let { cliente ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar cliente") },
            text = {
                Text(
                    "¿Eliminar a ${cliente.nombre}? Sus pedidos terminados se conservan en el " +
                        "historial. Si tiene pedidos en curso no se podrá eliminar."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarCliente(cliente)
                    if (editando == cliente) editando = null
                    porEliminar = null
                }) { Text("Sí, eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } }
        )
    }
}

@Composable
private fun FormularioCliente(
    editando: Cliente?,
    onGuardar: (String, String, String, String) -> Boolean,
    onCancelarEdicion: () -> Unit
) {
    // Al pasar a editar otro cliente, los campos se llenan con sus datos
    var nombre by rememberSaveable(editando) { mutableStateOf(editando?.nombre ?: "") }
    var correo by rememberSaveable(editando) { mutableStateOf(editando?.correo ?: "") }
    var telefono by rememberSaveable(editando) { mutableStateOf(editando?.telefono ?: "") }
    var direccion by rememberSaveable(editando) {
        mutableStateOf(editando?.direccion?.takeIf { it != "Sin dirección" } ?: "")
    }

    // Validaciones (módulo utilidades) mientras el usuario escribe
    val errorCorreo = if (correo.isNotEmpty()) Validaciones.mensajeErrorCorreo(correo) else null
    val errorTelefono = if (telefono.isNotEmpty()) Validaciones.mensajeErrorTelefono(telefono) else null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Titulo(if (editando == null) "Registrar cliente" else "Editar cliente: ${editando.nombre}")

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

            OutlinedTextField(
                value = direccion,
                onValueChange = { direccion = it },
                label = { Text("Dirección de entrega") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (onGuardar(nombre, correo, telefono, direccion)) {
                            nombre = ""
                            correo = ""
                            telefono = ""
                            direccion = ""
                        }
                    }
                ) {
                    Icon(
                        if (editando == null) Icons.Filled.PersonAdd else Icons.Filled.Save,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (editando == null) "Registrar cliente" else "Guardar cambios")
                }
                if (editando != null) {
                    OutlinedButton(onClick = onCancelarEdicion) { Text("Cancelar") }
                }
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
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onHistorial: () -> Unit,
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
            Text(cliente.direccion, style = MaterialTheme.typography.bodyMedium)

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar cliente")
                }
                IconButton(onClick = onHistorial) {
                    Icon(Icons.Filled.History, contentDescription = "Ver historial del cliente")
                }
                IconButton(onClick = onEliminar) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Eliminar cliente",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
