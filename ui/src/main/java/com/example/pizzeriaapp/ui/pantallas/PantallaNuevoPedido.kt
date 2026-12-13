package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.Producto
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.utilidades.Formateador
import com.example.pizzeriaapp.utilidades.Validaciones

/**
 * Formulario de pedido (Semana 8): cliente, producto y cantidad, con validación en tiempo real
 * y un botón para confirmar. [onPedidoCreado] se ejecuta solo cuando el pedido se registró.
 */
@Composable
fun PantallaNuevoPedido(viewModel: PizzeriaViewModel, onPedidoCreado: () -> Unit) {
    val clientes by viewModel.clientes.observeAsState(emptyList())
    val seleccionado by viewModel.clienteSeleccionado.observeAsState()

    var indiceProducto by rememberSaveable { mutableStateOf(-1) }
    var cantidad by rememberSaveable { mutableStateOf("1") }
    var intentoConfirmar by rememberSaveable { mutableStateOf(false) }

    val producto = viewModel.productos.getOrNull(indiceProducto)

    val errorCantidad = when {
        cantidad.isEmpty() -> "Ingrese la cantidad"
        cantidad.toIntOrNull() == null -> "Ingrese un número entero"
        else -> Validaciones.mensajeErrorCantidad(cantidad.toInt())
    }
    // El error aparece mientras el usuario escribe, o al intentar confirmar con el campo vacío
    val errorVisible = if (cantidad.isEmpty() && !intentoConfirmar) null else errorCantidad
    val errorCliente = if (intentoConfirmar && seleccionado == null) "Seleccione un cliente" else null
    val errorProducto = if (intentoConfirmar && producto == null) "Seleccione un producto" else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .contenidoResponsivo()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Titulo("Datos del pedido")

                    SelectorCliente(
                        clientes = clientes,
                        seleccionado = seleccionado,
                        onSeleccionar = viewModel::seleccionarCliente
                    )
                    errorCliente?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    SelectorProducto(
                        productos = viewModel.productos,
                        seleccionado = producto,
                        onSeleccionar = { indiceProducto = viewModel.productos.indexOf(it) }
                    )
                    errorProducto?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    OutlinedTextField(
                        value = cantidad,
                        onValueChange = { cantidad = it },
                        label = { Text("Cantidad (1-100)") },
                        singleLine = true,
                        isError = errorVisible != null,
                        supportingText = { errorVisible?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (producto != null && errorCantidad == null) {
                        Text(
                            "Total estimado: ${Formateador.formatearPrecio(producto.precio * cantidad.toInt())}" +
                                " (antes de descuentos)",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            Button(
                onClick = {
                    intentoConfirmar = true
                    if (seleccionado != null && producto != null && errorCantidad == null) {
                        if (viewModel.crearPedido(producto, cantidad)) onPedidoCreado()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Confirmar pedido")
            }
        }
    }
}

/** Selector de producto con un DropdownMenu (mismo estilo que el selector de cliente). */
@Composable
private fun SelectorProducto(
    productos: List<Producto>,
    seleccionado: Producto?,
    onSeleccionar: (Producto) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expandido = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.LocalPizza, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Producto: ${seleccionado?.nombre ?: "seleccione uno"}",
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Elegir producto")
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            productos.forEach { producto ->
                DropdownMenuItem(
                    text = { Text("${producto.nombre} - ${Formateador.formatearPrecio(producto.precio)}") },
                    onClick = {
                        onSeleccionar(producto)
                        expandido = false
                    }
                )
            }
        }
    }
}
