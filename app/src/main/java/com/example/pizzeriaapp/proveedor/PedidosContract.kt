package com.example.pizzeriaapp.proveedor

import android.net.Uri

/** Contrato público del Content Provider: lo que necesita saber otra app para leer los pedidos. */
object PedidosContract {
    const val AUTORIDAD = "com.example.pizzeriaapp.provider"
    val URI_PEDIDOS: Uri = Uri.parse("content://$AUTORIDAD/pedidos")

    /** Permiso que debe declarar (y el usuario aceptar) la app que quiera leer los pedidos. */
    const val PERMISO_LEER = "com.example.pizzeriaapp.permission.LEER_PEDIDOS"

    const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.com.example.pizzeriaapp.pedido"
    const val TIPO_ITEM = "vnd.android.cursor.item/vnd.com.example.pizzeriaapp.pedido"

    object Col {
        const val ID = "_id"
        const val CLIENTE = "cliente"
        const val CORREO = "correo"
        const val TELEFONO = "telefono"
        const val PRODUCTOS = "productos"
        const val SUBTOTAL = "subtotal"
        const val DESCUENTO = "descuento"
        const val TOTAL = "total"
        const val ESTADO = "estado"
        const val FECHA = "fecha"
        const val REPARTIDOR = "repartidor"

        val TODAS = arrayOf(
            ID, CLIENTE, CORREO, TELEFONO, PRODUCTOS, SUBTOTAL,
            DESCUENTO, TOTAL, ESTADO, FECHA, REPARTIDOR
        )
    }
}
