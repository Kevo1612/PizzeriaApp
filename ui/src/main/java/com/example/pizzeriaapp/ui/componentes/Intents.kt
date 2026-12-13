package com.example.pizzeriaapp.ui.componentes

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.pizzeriaapp.datos.Pedido

/** Intent implícito ACTION_SEND: el usuario elige con qué app compartir (correo, mensajes, etc.). */
fun compartirTexto(context: Context, asunto: String, texto: String, tituloSelector: String) {
    val enviar = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, asunto)
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    context.startActivity(Intent.createChooser(enviar, tituloSelector))
}

fun textoPedido(pedido: Pedido): String = buildString {
    appendLine("Pedido #${pedido.idPedido} - Pizzería")
    appendLine("Cliente: ${pedido.cliente.nombre}")
    appendLine("Teléfono: ${pedido.cliente.telefono}")
    pedido.lineasResumen().forEach { appendLine(it) }
    append("Estado: ${pedido.estado.etiqueta}")
}

fun compartirPedido(context: Context, pedido: Pedido) =
    compartirTexto(
        context,
        asunto = "Pedido #${pedido.idPedido} - Pizzería",
        texto = textoPedido(pedido),
        tituloSelector = "Compartir pedido"
    )

/** Intent implícito ACTION_DIAL: abre el marcador del teléfono con el número. */
fun llamar(context: Context, telefono: String) {
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telefono")))
}
