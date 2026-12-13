package com.example.pizzeriaapp.receptor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.notificaciones.Avisos

/**
 * Broadcast Receiver que responde a eventos del sistema:
 *  - CONNECTIVITY_ACTION: al conectarse a una red Wi-Fi avisa y "sincroniza" los pedidos
 *    activos. Desde Android 7 este broadcast no llega a receivers declarados en el manifest,
 *    por eso se registra en código (ver [registrar], llamado desde PizzeriaAplicacion).
 *  - ACTION_SINCRONIZAR: acción propia declarada con <intent-filter> en el manifest; permite
 *    disparar la misma sincronización a mano (por ejemplo con adb) para probar el receiver.
 */
@Suppress("DEPRECATION")
class ConexionWifiReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SINCRONIZAR = "com.example.pizzeriaapp.ACTION_SINCRONIZAR_PEDIDOS"

        @Volatile
        private var habiaWifi = false

        fun registrar(contexto: Context) {
            habiaWifi = estaEnWifi(contexto)
            ContextCompat.registerReceiver(
                contexto, ConexionWifiReceiver(),
                IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        fun estaEnWifi(contexto: Context): Boolean {
            val cm = contexto.getSystemService(ConnectivityManager::class.java) ?: return false
            val capacidades = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ConnectivityManager.CONNECTIVITY_ACTION -> {
                val hayWifi = estaEnWifi(context)
                if (hayWifi && !habiaWifi) sincronizar(context)
                habiaWifi = hayWifi
            }
            ACTION_SINCRONIZAR -> sincronizar(context)
        }
    }

    private fun sincronizar(contexto: Context) {
        val activos = RepositorioPizzeria.compartido.obtenerPedidos().count { !it.estado.esFinal }
        val texto = if (activos > 0) {
            "Sincronizando $activos pedido(s) activo(s)…"
        } else {
            "No hay pedidos activos. Todo está sincronizado."
        }
        Avisos.avisarSincronizacion(contexto, "Conectado a Wi-Fi", texto)
    }
}
