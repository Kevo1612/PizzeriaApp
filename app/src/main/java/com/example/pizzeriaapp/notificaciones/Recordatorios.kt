package com.example.pizzeriaapp.notificaciones

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.pizzeriaapp.datos.RepositorioPizzeria

/**
 * EFT – Paso 4: recordatorios automáticos.
 *
 * Cada [INTERVALO_MS] se revisan los pedidos. La condición predefinida es: un pedido que lleva
 * [UMBRAL_MS] o más en "En preparación" o "Listo" sin avanzar genera una notificación (una sola
 * vez por estado). Si el pedido cambia de estado, la espera vuelve a contar desde cero.
 *
 * Además de este recordatorio, el Service de seguimiento avisa automáticamente cuando el pedido
 * "va en camino" y cuando "llegó".
 */
object Recordatorios {

    /** Tiempo sin avanzar a partir del cual se avisa. En una pizzería real serían ~15 minutos. */
    const val UMBRAL_MS = 2 * 60_000L

    private const val INTERVALO_MS = 15_000L

    private var iniciado = false

    /** Arranca la revisión periódica (se llama una vez, al crear la aplicación). */
    fun iniciar(contexto: Context) {
        if (iniciado) return
        iniciado = true

        val app = contexto.applicationContext
        val handler = Handler(Looper.getMainLooper())
        val tarea = object : Runnable {
            override fun run() {
                revisar(app)
                handler.postDelayed(this, INTERVALO_MS)
            }
        }
        handler.postDelayed(tarea, INTERVALO_MS)
    }

    /** Revisa los pedidos y envía las notificaciones que correspondan. */
    fun revisar(contexto: Context, ahora: Long = System.currentTimeMillis()) {
        RepositorioPizzeria.compartido.pedidosParaRecordar(ahora, UMBRAL_MS).forEach { pedido ->
            val minutos = ((ahora - pedido.actualizadoEn) / 60_000L).coerceAtLeast(1L)
            Avisos.avisarPedido(
                contexto,
                pedido.idPedido,
                "Recordatorio: pedido pendiente",
                "El pedido #${pedido.idPedido} de ${pedido.cliente.nombre} lleva $minutos min en " +
                    "\"${pedido.estado.etiqueta}\". ¡Hay que avanzarlo!"
            )
        }
    }
}
