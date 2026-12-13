package com.example.pizzeriaapp.datos

/** Datos del mensaje de resumen de la pantalla inicial. */
data class ResumenGeneral(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?
) {
    fun mensaje(): String =
        "Clientes registrados: $totalClientes\n" +
                "Pedidos realizados: $totalPedidos\n" +
                "Último cliente registrado: ${ultimoCliente ?: "Ninguno"}"
}
