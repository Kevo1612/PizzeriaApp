package com.example.pizzeriaapp.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.PedidosActivity
import com.example.pizzeriaapp.R

/** Canales y construcción de las notificaciones de la app. */
object Avisos {
    const val CANAL_PEDIDOS = "pedidos"
    const val CANAL_SERVICIO = "servicio"
    const val CANAL_SINCRONIZACION = "sincronizacion"
    const val ID_PRIMER_PLANO = 1
    private const val ID_SINCRONIZACION = 2

    fun crearCanales(contexto: Context) {
        val nm = contexto.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL_PEDIDOS, "Estado de pedidos", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_SERVICIO, "Seguimiento en segundo plano", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_SINCRONIZACION, "Sincronización", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    private fun puedeNotificar(contexto: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun publicar(contexto: Context, id: Int, notificacion: Notification) {
        if (puedeNotificar(contexto)) NotificationManagerCompat.from(contexto).notify(id, notificacion)
    }

    /** Notificación obligatoria mientras el Service corre en primer plano. */
    fun notificacionPrimerPlano(contexto: Context): Notification =
        NotificationCompat.Builder(contexto, CANAL_SERVICIO)
            .setSmallIcon(R.drawable.ic_stat_pizza)
            .setContentTitle("Pizzería")
            .setContentText("Siguiendo entregas en segundo plano…")
            .setOngoing(true)
            .build()

    /** Aviso al cliente. Al tocarlo abre el pedido con el deep link pizzeria://pedido/{id}. */
    fun avisarPedido(contexto: Context, idPedido: Int, titulo: String, texto: String) {
        val intent = Intent(
            Intent.ACTION_VIEW, Uri.parse("pizzeria://pedido/$idPedido"),
            contexto, PedidosActivity::class.java
        )
        val pendiente = PendingIntent.getActivity(
            contexto, idPedido, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(contexto, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_stat_pizza)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        publicar(contexto, 1000 + idPedido, notificacion)
    }

    fun avisarSincronizacion(contexto: Context, titulo: String, texto: String) {
        val notificacion = NotificationCompat.Builder(contexto, CANAL_SINCRONIZACION)
            .setSmallIcon(R.drawable.ic_stat_pizza)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setAutoCancel(true)
            .build()
        publicar(contexto, ID_SINCRONIZACION, notificacion)
    }
}
