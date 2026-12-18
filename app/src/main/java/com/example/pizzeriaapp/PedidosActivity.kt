package com.example.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.datos.Pedido
import com.example.pizzeriaapp.proveedor.exportarPedidosCsv
import com.example.pizzeriaapp.servicio.SeguimientoPedidoService
import com.example.pizzeriaapp.ui.pantallas.PantallaHospedada
import com.example.pizzeriaapp.ui.pantallas.PantallaPedidos
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.compartirTexto
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

/**
 * Activity de gestión de pedidos. Se abre con un intent explícito desde el menú, o con un
 * enlace externo pizzeria://pedido/{id} (Intent Filter del manifest) o desde una notificación.
 */
class PedidosActivity : ComponentActivity() {

    private val viewModel: PizzeriaViewModel by viewModels()
    private var destacado by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion()) return
        procesarEnlace(intent)
        setContent {
            PizzeriaAppTheme {
                PantallaHospedada("Pedidos", viewModel, onVolver = { finish() }) {
                    PantallaPedidos(
                        viewModel = viewModel,
                        pedidoDestacado = destacado,
                        onActualizar = ::actualizarPedido,
                        onExportar = ::exportarPedidos
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarEnlace(intent)
    }

    private fun procesarEnlace(intent: Intent?) {
        val id = intent?.data
            ?.takeIf { it.scheme == "pizzeria" && it.host == "pedido" }
            ?.lastPathSegment?.toIntOrNull() ?: return
        destacado = id
        viewModel.mostrarMensaje("Abierto desde un enlace: pedido #$id")
    }

    /** "En camino" y "Entregado" pasan por el Service (notifica al cliente); el resto, directo. */
    private fun actualizarPedido(pedido: Pedido) {
        val siguiente = pedido.estado.siguiente() ?: return
        if (siguiente == EstadoPedido.EN_CAMINO || siguiente == EstadoPedido.ENTREGADO) {
            SeguimientoPedidoService.iniciar(this, pedido.idPedido, siguiente)
        } else {
            viewModel.cambiarEstadoPedido(pedido.idPedido, siguiente)
        }
    }

    /** Lee los pedidos desde el Content Provider y los comparte como CSV (intent implícito). */
    private fun exportarPedidos() {
        compartirTexto(this, "Pedidos de la pizzería (CSV)", exportarPedidosCsv(this), "Exportar pedidos")
    }
}
