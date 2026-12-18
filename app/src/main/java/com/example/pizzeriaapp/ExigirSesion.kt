package com.example.pizzeriaapp

import android.app.Activity
import android.content.Intent
import com.example.pizzeriaapp.datos.ServicioAutenticacion

/**
 * EFT: las pantallas internas solo se abren con una sesión iniciada. Si alguien llega sin
 * sesión (por ejemplo desde un enlace pizzeria://pedido/3 o una notificación), se le envía al
 * inicio de sesión. Devuelve true si se puede continuar.
 */
fun Activity.exigirSesion(): Boolean {
    if (ServicioAutenticacion.compartido.sesionActual != null) return true
    startActivity(Intent(this, MainActivity::class.java))
    finish()
    return false
}
