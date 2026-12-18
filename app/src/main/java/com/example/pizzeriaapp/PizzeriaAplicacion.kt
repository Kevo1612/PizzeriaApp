package com.example.pizzeriaapp

import android.app.Application
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.notificaciones.Avisos
import com.example.pizzeriaapp.notificaciones.Recordatorios
import com.example.pizzeriaapp.proveedor.PedidosContract
import com.example.pizzeriaapp.receptor.ConexionWifiReceiver

/** Se ejecuta al crear el proceso: canales de notificación, receiver de Wi-Fi y avisos al provider. */
class PizzeriaAplicacion : Application() {
    override fun onCreate() {
        super.onCreate()
        Avisos.crearCanales(this)
        ConexionWifiReceiver.registrar(this)

        // EFT: recordatorios automáticos de pedidos detenidos
        Recordatorios.iniciar(this)

        // Cuando cambian los pedidos se avisa a quien observe el Content Provider
        val resolver = contentResolver
        RepositorioPizzeria.compartido.agregarOyente {
            resolver.notifyChange(PedidosContract.URI_PEDIDOS, null)
        }
    }
}
