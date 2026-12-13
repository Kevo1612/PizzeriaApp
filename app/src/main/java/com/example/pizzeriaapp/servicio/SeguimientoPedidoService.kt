package com.example.pizzeriaapp.servicio

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.notificaciones.Avisos
import com.example.pizzeriaapp.utilidades.Resultado

/**
 * Service en primer plano que sigue las entregas y avisa al cliente con notificaciones:
 *  - ACCION_EN_CAMINO: asigna repartidor, avisa "va en camino" y simula el trayecto;
 *    al terminar marca el pedido como entregado y avisa "llegó".
 *  - ACCION_ENTREGADO: marca el pedido como entregado de inmediato y avisa "llegó".
 * Al ser un servicio en primer plano sigue funcionando con la app en segundo plano.
 */
class SeguimientoPedidoService : Service() {

    companion object {
        const val ACCION_EN_CAMINO = "com.example.pizzeriaapp.action.EN_CAMINO"
        const val ACCION_ENTREGADO = "com.example.pizzeriaapp.action.ENTREGADO"
        const val EXTRA_ID_PEDIDO = "id_pedido"

        /** Duración simulada del trayecto. */
        const val DURACION_TRAYECTO_MS = 20_000L

        /** Intent explícito hacia este Service (se inicia en primer plano). */
        fun iniciar(contexto: Context, idPedido: Int, nuevoEstado: EstadoPedido) {
            val accion = when (nuevoEstado) {
                EstadoPedido.EN_CAMINO -> ACCION_EN_CAMINO
                EstadoPedido.ENTREGADO -> ACCION_ENTREGADO
                else -> return
            }
            val intent = Intent(contexto, SeguimientoPedidoService::class.java)
                .setAction(accion)
                .putExtra(EXTRA_ID_PEDIDO, idPedido)
            ContextCompat.startForegroundService(contexto, intent)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val repositorio get() = RepositorioPizzeria.compartido
    private var tareasActivas = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Un servicio iniciado con startForegroundService debe pasar a primer plano de inmediato
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                Avisos.ID_PRIMER_PLANO, Avisos.notificacionPrimerPlano(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(Avisos.ID_PRIMER_PLANO, Avisos.notificacionPrimerPlano(this))
        }

        tareasActivas++
        val idPedido = intent?.getIntExtra(EXTRA_ID_PEDIDO, -1) ?: -1
        when {
            idPedido < 0 -> terminarTarea()
            intent?.action == ACCION_EN_CAMINO -> salirEnCamino(idPedido)
            intent?.action == ACCION_ENTREGADO -> {
                entregar(idPedido)
                terminarTarea()
            }
            else -> terminarTarea()
        }
        return START_NOT_STICKY
    }

    private fun salirEnCamino(idPedido: Int) {
        when (val resultado = repositorio.cambiarEstado(idPedido, EstadoPedido.EN_CAMINO)) {
            is Resultado.Error -> {
                Avisos.avisarPedido(this, idPedido, "No se pudo enviar el pedido", resultado.mensaje)
                terminarTarea()
            }
            is Resultado.Exito -> {
                val pedido = resultado.valor
                val repartidor = pedido.repartidor?.nombre ?: "Un repartidor"
                Avisos.avisarPedido(
                    this, idPedido, "¡Tu pedido va en camino!",
                    "${pedido.cliente.nombre}, $repartidor lleva tu pedido #$idPedido."
                )
                // Simula el trayecto; si el pedido se cancela o se entrega antes, no hace nada
                handler.postDelayed({
                    entregar(idPedido)
                    terminarTarea()
                }, DURACION_TRAYECTO_MS)
            }
        }
    }

    private fun entregar(idPedido: Int) {
        val actual = repositorio.obtenerPedido(idPedido) ?: return
        if (actual.estado != EstadoPedido.EN_CAMINO) return
        if (repositorio.cambiarEstado(idPedido, EstadoPedido.ENTREGADO) is Resultado.Exito) {
            Avisos.avisarPedido(
                this, idPedido, "¡Tu pedido llegó!",
                "${actual.cliente.nombre}, tu pedido #$idPedido fue entregado. ¡Buen provecho!"
            )
        }
    }

    private fun terminarTarea() {
        tareasActivas--
        if (tareasActivas <= 0) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
