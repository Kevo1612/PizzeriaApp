package com.example.pizzeriaapp.datos

/** Cantidad de pedidos y monto total gastado por un cliente. */
data class DetalleCliente(
    val nombre: String,
    val cantidadPedidos: Int,
    val totalGastado: Double
)

/** Resumen de clientes generado por el módulo de datos (Semana 6). */
data class ResumenClientes(
    val totalClientes: Int,
    val clientesConPedidos: Int,
    val detalle: List<DetalleCliente>
) {
    /** Cliente que más ha gastado, o null si no hay pedidos. */
    val mejorCliente: DetalleCliente?
        get() = detalle.filter { it.cantidadPedidos > 0 }.maxByOrNull { it.totalGastado }
}

/** Resumen de pedidos generado por el módulo de datos (Semana 6). */
data class ResumenPedidos(
    val totalPedidos: Int,
    val totalVendido: Double,
    val totalDescuentos: Double,
    val productoMasVendido: String?
) {
    val ticketPromedio: Double
        get() = if (totalPedidos == 0) 0.0 else totalVendido / totalPedidos
}
