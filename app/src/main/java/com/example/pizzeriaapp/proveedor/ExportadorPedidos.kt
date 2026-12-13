package com.example.pizzeriaapp.proveedor

import android.content.Context

/** Lee los pedidos a través del ContentResolver (es decir, del Content Provider) y arma un CSV. */
fun exportarPedidosCsv(contexto: Context): String {
    val cursor = contexto.contentResolver.query(PedidosContract.URI_PEDIDOS, null, null, null, null)
        ?: return ""
    return cursor.use { c ->
        val lineas = mutableListOf(c.columnNames.joinToString(",") { csv(it) })
        while (c.moveToNext()) {
            lineas += (0 until c.columnCount).joinToString(",") { csv(c.getString(it) ?: "") }
        }
        lineas.joinToString("\n")
    }
}

private fun csv(valor: String): String =
    if (valor.any { it == ',' || it == '"' || it == '\n' }) "\"" + valor.replace("\"", "\"\"") + "\"" else valor
