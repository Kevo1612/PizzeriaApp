package com.example.pizzeriaapp.datos

/**
 * Filtrado y ordenamiento de las listas (EFT – Pasos 2 y 3).
 * Son funciones puras sobre colecciones de Kotlin: no dependen de Android y se pueden probar.
 */

enum class OrdenPedido(val etiqueta: String) {
    RECIENTES("Más recientes"),
    ANTIGUOS("Más antiguos"),
    MONTO_MAYOR("Mayor monto"),
    MONTO_MENOR("Menor monto"),
    CLIENTE("Cliente (A-Z)")
}

enum class OrdenCliente(val etiqueta: String) {
    NOMBRE_AZ("Nombre (A-Z)"),
    NOMBRE_ZA("Nombre (Z-A)"),
    CORREO("Correo")
}

/**
 * Filtra pedidos por texto (cliente, producto o número "#3"), estado y categoría de producto,
 * y los ordena según [orden].
 */
fun List<Pedido>.organizarPedidos(
    texto: String = "",
    estado: EstadoPedido? = null,
    categoria: CategoriaProducto? = null,
    orden: OrdenPedido = OrdenPedido.RECIENTES
): List<Pedido> {
    val crudo = texto.trim()
    val porNumero = crudo.startsWith("#")      // "#3" busca solo el pedido número 3
    val buscado = crudo.removePrefix("#").lowercase()

    val filtrados = filter { pedido ->
        val coincideTexto = when {
            buscado.isEmpty() -> true
            porNumero -> pedido.idPedido.toString() == buscado
            else -> pedido.idPedido.toString() == buscado ||
                pedido.cliente.nombre.lowercase().contains(buscado) ||
                pedido.productos.any { it.producto.nombre.lowercase().contains(buscado) }
        }
        (estado == null || pedido.estado == estado) &&
            (categoria == null || pedido.productos.any { it.producto.categoria == categoria }) &&
            coincideTexto
    }

    return when (orden) {
        OrdenPedido.RECIENTES -> filtrados.sortedByDescending { it.idPedido }
        OrdenPedido.ANTIGUOS -> filtrados.sortedBy { it.idPedido }
        OrdenPedido.MONTO_MAYOR -> filtrados.sortedByDescending { it.calcularTotal() }
        OrdenPedido.MONTO_MENOR -> filtrados.sortedBy { it.calcularTotal() }
        OrdenPedido.CLIENTE -> filtrados.sortedBy { it.cliente.nombre.lowercase() }
    }
}

/** Filtra clientes por nombre, correo, teléfono o dirección y los ordena. */
fun List<Cliente>.organizarClientes(
    texto: String = "",
    orden: OrdenCliente = OrdenCliente.NOMBRE_AZ
): List<Cliente> {
    val buscado = texto.trim().lowercase()
    val filtrados = filter {
        buscado.isEmpty() ||
            it.nombre.lowercase().contains(buscado) ||
            it.correo.lowercase().contains(buscado) ||
            it.telefono.contains(buscado) ||
            it.direccion.lowercase().contains(buscado)
    }
    return when (orden) {
        OrdenCliente.NOMBRE_AZ -> filtrados.sortedBy { it.nombre.lowercase() }
        OrdenCliente.NOMBRE_ZA -> filtrados.sortedByDescending { it.nombre.lowercase() }
        OrdenCliente.CORREO -> filtrados.sortedBy { it.correo.lowercase() }
    }
}

/** Filtra el historial por texto (cliente, detalle, usuario o "#pedido") y tipo. Lo más nuevo primero. */
fun List<EventoHistorial>.filtrarHistorial(
    texto: String = "",
    tipo: TipoEvento? = null
): List<EventoHistorial> {
    val crudo = texto.trim()
    val porNumero = crudo.startsWith("#")
    val buscado = crudo.removePrefix("#").lowercase()
    return filter { evento ->
        val coincideTexto = when {
            buscado.isEmpty() -> true
            porNumero -> evento.idPedido?.toString() == buscado
            else -> evento.idPedido?.toString() == buscado ||
                evento.cliente.lowercase().contains(buscado) ||
                evento.detalle.lowercase().contains(buscado) ||
                evento.usuario.lowercase().contains(buscado)
        }
        (tipo == null || evento.tipo == tipo) && coincideTexto
    }.sortedByDescending { it.id }
}
