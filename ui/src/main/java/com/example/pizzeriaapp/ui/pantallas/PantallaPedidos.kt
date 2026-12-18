package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.CategoriaProducto
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.datos.OrdenPedido
import com.example.pizzeriaapp.datos.Pedido
import com.example.pizzeriaapp.datos.ResumenPedidos
import com.example.pizzeriaapp.datos.organizarPedidos
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.componentes.FilaDato
import com.example.pizzeriaapp.ui.componentes.ListaVacia
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.compartirPedido
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.utilidades.Formateador

/**
 * Listado dinámico de pedidos y resumen de ventas con notificación de progreso.
 *
 * Semana 8: cada pedido tiene botones para actualizar su estado, cancelarlo y compartirlo
 * (intent implícito).
 *  - [pedidoDestacado]: pedido resaltado cuando la pantalla se abre desde un enlace
 *    pizzeria://pedido/{id} o desde una notificación.
 *  - [onActualizar]: por defecto avanza el estado en el ViewModel; la Activity lo reemplaza
 *    para que "En camino" y "Entregado" pasen por el Service (que además notifica al cliente).
 *  - [onExportar]: si no es null se muestra el botón para exportar la lista (Content Provider).
 */
@Composable
fun PantallaPedidos(
    viewModel: PizzeriaViewModel,
    pedidoDestacado: Int? = null,
    onActualizar: (Pedido) -> Unit = { pedido ->
        pedido.estado.siguiente()?.let { viewModel.cambiarEstadoPedido(pedido.idPedido, it) }
    },
    onExportar: (() -> Unit)? = null
) {
    val pedidos by viewModel.pedidos.observeAsState(emptyList())
    val resumenPedidos by viewModel.resumenPedidos.observeAsState()
    val carga by viewModel.carga.observeAsState()
    val sesion by viewModel.sesion.observeAsState()
    val esPersonal = sesion?.esPersonal == true
    val contexto = LocalContext.current
    var porCancelar by remember { mutableStateOf<Pedido?>(null) }
    var porEliminar by remember { mutableStateOf<Pedido?>(null) }

    // EFT: filtros y orden de la lista (se conservan al girar la pantalla)
    var texto by rememberSaveable { mutableStateOf("") }
    var estadoSel by rememberSaveable { mutableStateOf(-1) }
    var categoriaSel by rememberSaveable { mutableStateOf(-1) }
    var ordenSel by rememberSaveable { mutableStateOf(0) }

    val lista = remember(pedidos, texto, estadoSel, categoriaSel, ordenSel) {
        pedidos.organizarPedidos(
            texto = texto,
            estado = EstadoPedido.entries.getOrNull(estadoSel),
            categoria = CategoriaProducto.entries.getOrNull(categoriaSel),
            orden = OrdenPedido.entries.getOrElse(ordenSel) { OrdenPedido.RECIENTES }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (esPersonal) {
                item {
                    FilledTonalButton(
                        onClick = viewModel::generarResumenPedidos,
                        enabled = carga == null && pedidos.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Assessment, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generar resumen de pedidos")
                    }
                }
            }

            if (esPersonal && onExportar != null) {
                item {
                    OutlinedButton(
                        onClick = onExportar,
                        enabled = pedidos.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exportar pedidos (CSV)")
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = resumenPedidos != null,
                    enter = fadeIn(tween(Animaciones.FADE_IN_PANTALLA)),
                    exit = fadeOut(tween(Animaciones.FADE_OUT_PANTALLA))
                ) {
                    resumenPedidos?.let { TarjetaResumenPedidos(it) }
                }
            }

            item {
                PanelFiltros(
                    texto = texto,
                    onTexto = { texto = it },
                    estadoSel = estadoSel,
                    onEstado = { estadoSel = it },
                    categoriaSel = categoriaSel,
                    onCategoria = { categoriaSel = it },
                    ordenSel = ordenSel,
                    onOrden = { ordenSel = it }
                )
            }

            item {
                Titulo(
                    if (lista.size == pedidos.size) "Pedidos (${pedidos.size})"
                    else "Pedidos (${lista.size} de ${pedidos.size})"
                )
            }

            if (pedidos.isEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ListaVacia("Todavía no hay pedidos.")
                        if (esPersonal) {
                            OutlinedButton(onClick = { viewModel.navegarA(Pantalla.PRODUCTOS) }) {
                                Icon(Icons.Filled.LocalPizza, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Crear un pedido")
                            }
                        }
                    }
                }
            } else if (lista.isEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ListaVacia("Ningún pedido coincide con los filtros.")
                        OutlinedButton(onClick = {
                            texto = ""
                            estadoSel = -1
                            categoriaSel = -1
                            ordenSel = 0
                        }) { Text("Limpiar filtros") }
                    }
                }
            }

            items(lista, key = { it.idPedido }) { pedido ->
                TarjetaPedido(
                    pedido = pedido,
                    destacado = pedido.idPedido == pedidoDestacado,
                    soloLectura = !esPersonal,
                    onActualizar = { onActualizar(pedido) },
                    onCancelar = { porCancelar = pedido },
                    onEliminar = { porEliminar = pedido },
                    onCompartir = { compartirPedido(contexto, pedido) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Confirmación antes de cancelar
    porCancelar?.let { pedido ->
        AlertDialog(
            onDismissRequest = { porCancelar = null },
            title = { Text("Cancelar pedido") },
            text = { Text("¿Cancelar el pedido #${pedido.idPedido} de ${pedido.cliente.nombre}?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cancelarPedido(pedido.idPedido)
                    porCancelar = null
                }) { Text("Sí, cancelar") }
            },
            dismissButton = { TextButton(onClick = { porCancelar = null }) { Text("No") } }
        )
    }

    // EFT: confirmación antes de eliminar un pedido
    porEliminar?.let { pedido ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("Eliminar pedido") },
            text = {
                Text(
                    "¿Eliminar el pedido #${pedido.idPedido} de ${pedido.cliente.nombre}? " +
                        "Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarPedido(pedido.idPedido)
                    porEliminar = null
                }) { Text("Sí, eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("No") } }
        )
    }
}

/**
 * EFT – Paso 2: búsqueda, filtros por estado y por categoría de producto, y orden de la lista.
 * Los valores -1 significan "todos".
 */
@Composable
private fun PanelFiltros(
    texto: String,
    onTexto: (String) -> Unit,
    estadoSel: Int,
    onEstado: (Int) -> Unit,
    categoriaSel: Int,
    onCategoria: (Int) -> Unit,
    ordenSel: Int,
    onOrden: (Int) -> Unit
) {
    var menuOrden by remember { mutableStateOf(false) }
    val ordenActual = OrdenPedido.entries.getOrElse(ordenSel) { OrdenPedido.RECIENTES }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = texto,
            onValueChange = onTexto,
            label = { Text("Buscar por cliente, producto o #pedido") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (texto.isNotEmpty()) {
                    IconButton(onClick = { onTexto("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text("Estado", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = estadoSel == -1, onClick = { onEstado(-1) }, label = { Text("Todos") })
            EstadoPedido.entries.forEach { estado ->
                FilterChip(
                    selected = estadoSel == estado.ordinal,
                    onClick = { onEstado(estado.ordinal) },
                    label = { Text(estado.etiqueta) }
                )
            }
        }

        Text("Categoría de producto", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = categoriaSel == -1, onClick = { onCategoria(-1) }, label = { Text("Todas") })
            CategoriaProducto.entries.forEach { categoria ->
                FilterChip(
                    selected = categoriaSel == categoria.ordinal,
                    onClick = { onCategoria(categoria.ordinal) },
                    label = { Text(categoria.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        Box {
            OutlinedButton(onClick = { menuOrden = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.FilterList, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ordenar: ${ordenActual.etiqueta}")
            }
            DropdownMenu(expanded = menuOrden, onDismissRequest = { menuOrden = false }) {
                OrdenPedido.entries.forEach { orden ->
                    DropdownMenuItem(
                        text = { Text(orden.etiqueta) },
                        onClick = {
                            onOrden(orden.ordinal)
                            menuOrden = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaResumenPedidos(resumen: ResumenPedidos) {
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
            Titulo("Resumen de pedidos")
            FilaDato("Pedidos realizados", resumen.totalPedidos.toString())
            FilaDato("Total vendido", Formateador.formatearPrecio(resumen.totalVendido))
            FilaDato("Descuentos aplicados", Formateador.formatearPrecio(resumen.totalDescuentos))
            FilaDato("Ticket promedio", Formateador.formatearPrecio(resumen.ticketPromedio))
            FilaDato("Producto más vendido", resumen.productoMasVendido ?: "—")
        }
    }
}

@Composable
private fun colorEstado(estado: EstadoPedido): Color = when (estado) {
    EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO -> MaterialTheme.colorScheme.secondary
    EstadoPedido.EN_CAMINO -> MaterialTheme.colorScheme.primary
    EstadoPedido.ENTREGADO -> MaterialTheme.colorScheme.tertiary
    EstadoPedido.CANCELADO -> MaterialTheme.colorScheme.error
}

@Composable
private fun TarjetaPedido(
    pedido: Pedido,
    destacado: Boolean,
    soloLectura: Boolean,
    onActualizar: () -> Unit,
    onCancelar: () -> Unit,
    onEliminar: () -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val siguiente = pedido.estado.siguiente()
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (destacado) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Título: nombre del cliente
            Text(
                text = "Pedido #${pedido.idPedido} - ${pedido.cliente.nombre}",
                fontWeight = FontWeight.Bold
            )
            pedido.lineasResumen().forEach { linea ->
                Text(linea, style = MaterialTheme.typography.bodyMedium)
            }
            // Descripción breve: estado del pedido
            Text(
                "Estado: ${pedido.estado.etiqueta}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colorEstado(pedido.estado)
            )
            pedido.repartidor?.let {
                Text("Repartidor: ${it.nombre}", style = MaterialTheme.typography.bodySmall)
            }

            if (!soloLectura) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = onActualizar, enabled = siguiente != null) {
                        Text(if (siguiente != null) "Actualizar" else "Finalizado")
                    }
                    OutlinedButton(
                        onClick = onCancelar,
                        enabled = !pedido.estado.esFinal,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Cancelar") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (siguiente != null && !soloLectura) "Siguiente estado: ${siguiente.etiqueta}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCompartir) {
                    Icon(Icons.Filled.Share, contentDescription = "Compartir pedido")
                }
                if (!soloLectura) {
                    IconButton(onClick = onEliminar) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Eliminar pedido",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
