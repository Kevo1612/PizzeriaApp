package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.CategoriaProducto
import com.example.pizzeriaapp.datos.Cliente
import com.example.pizzeriaapp.datos.Producto
import com.example.pizzeriaapp.datos.Promocionable
import com.example.pizzeriaapp.ui.componentes.EntradaEscalonada
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.utilidades.Formateador
import com.example.pizzeriaapp.utilidades.Validaciones

/** Catálogo de productos y registro de un nuevo pedido. */
@Composable
fun PantallaProductos(viewModel: PizzeriaViewModel) {
    val clientes by viewModel.clientes.observeAsState(emptyList())
    val seleccionado by viewModel.clienteSeleccionado.observeAsState()
    var cantidad by rememberSaveable { mutableStateOf("1") }
    // EFT: el catálogo se puede filtrar por categoría (-1 = todas)
    var categoriaSel by rememberSaveable { mutableStateOf(-1) }
    val catalogo = viewModel.productos.filter {
        categoriaSel == -1 || it.categoria.ordinal == categoriaSel
    }

    val errorCantidad = when {
        cantidad.isEmpty() -> null
        cantidad.toIntOrNull() == null -> "Ingrese un número entero"
        else -> Validaciones.mensajeErrorCantidad(cantidad.toInt())
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.contenidoResponsivo(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Titulo("Nuevo pedido")
                        SelectorCliente(
                            clientes = clientes,
                            seleccionado = seleccionado,
                            onSeleccionar = viewModel::seleccionarCliente
                        )
                        OutlinedTextField(
                            value = cantidad,
                            onValueChange = { cantidad = it },
                            label = { Text("Cantidad (1-100)") },
                            singleLine = true,
                            isError = errorCantidad != null,
                            supportingText = { errorCantidad?.let { Text(it) } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Titulo("Catálogo") }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = categoriaSel == -1,
                        onClick = { categoriaSel = -1 },
                        label = { Text("Todas") }
                    )
                    CategoriaProducto.entries.forEach { categoria ->
                        FilterChip(
                            selected = categoriaSel == categoria.ordinal,
                            onClick = { categoriaSel = categoria.ordinal },
                            label = { Text(categoria.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }

            itemsIndexed(catalogo) { indice, producto ->
                EntradaEscalonada(indice = indice) {
                    TarjetaProducto(
                        producto = producto,
                        onPedir = { viewModel.crearPedido(producto, cantidad) }
                    )
                }
            }
        }
    }
}

/** Selector de cliente con un DropdownMenu. */
@Composable
internal fun SelectorCliente(
    clientes: List<Cliente>,
    seleccionado: Cliente?,
    onSeleccionar: (Cliente) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expandido = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Person, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "Cliente: ${seleccionado?.nombre ?: "seleccione uno"}",
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Elegir cliente")
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            if (clientes.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("No hay clientes registrados") },
                    onClick = { expandido = false },
                    enabled = false
                )
            }
            clientes.forEach { cliente ->
                DropdownMenuItem(
                    text = { Text(cliente.nombre) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    onClick = {
                        onSeleccionar(cliente)
                        expandido = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TarjetaProducto(producto: Producto, onPedir: () -> Unit) {
    val promocion = producto.javaClass.getAnnotation(Promocionable::class.java)

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(producto.nombre, fontWeight = FontWeight.Bold)
                Text(
                    Formateador.formatearPrecio(producto.precio),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (promocion != null) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${promocion.descuentoPorcentaje}% dcto.") },
                        leadingIcon = { Icon(Icons.Filled.LocalOffer, contentDescription = null) }
                    )
                }
            }
            Button(onClick = onPedir) { Text("Pedir") }
        }
    }
}
