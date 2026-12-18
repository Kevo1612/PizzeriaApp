package com.example.pizzeriaapp.datos

import java.time.LocalDateTime

/** Tipo de actividad registrada en el historial. */
enum class TipoEvento(val etiqueta: String) {
    CREADO("Pedido creado"),
    ESTADO("Cambio de estado"),
    CANCELADO("Pedido cancelado"),
    ELIMINADO("Pedido eliminado"),
    RECORDATORIO("Recordatorio"),
    CLIENTE("Cliente")
}

/**
 * Registro de actividad (EFT – Paso 3): quién hizo qué y cuándo.
 * @param idPedido pedido asociado, o null si el evento es de un cliente.
 */
data class EventoHistorial(
    val id: Int,
    val momento: LocalDateTime,
    val tipo: TipoEvento,
    val idPedido: Int?,
    val cliente: String,
    val detalle: String,
    val usuario: String
)
