package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Formateador
import java.time.LocalDate

enum class EstadoPedido(val etiqueta: String) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");   // Semana 8

    /** Un pedido entregado o cancelado ya no puede cambiar de estado. */
    val esFinal: Boolean
        get() = this == ENTREGADO || this == CANCELADO

    /** Siguiente estado del flujo normal, o null si el pedido ya terminó. */
    fun siguiente(): EstadoPedido? = when (this) {
        EN_PREPARACION -> LISTO
        LISTO -> EN_CAMINO
        EN_CAMINO -> ENTREGADO
        else -> null
    }
}

data class ItemPedido(
    val producto: Producto,
    val cantidad: Int
) {
    init {
        require(cantidad in 1..100) { "La cantidad debe estar entre 1 y 100." }
    }
}

class Pedido(
    val idPedido: Int,
    val cliente: Cliente,
    val productos: List<ItemPedido>,
    var estado: EstadoPedido = EstadoPedido.EN_PREPARACION,
    val fecha: LocalDate = LocalDate.now(),
    val notas: String? = null,
    val inicioPromocion: LocalDate? = null,
    val finPromocion: LocalDate? = null
) {

    /** Semana 8: repartidor asignado cuando el pedido sale "En camino". */
    var repartidor: Repartidor? = null

    /** EFT: momento (en ms) del último cambio de estado; sirve para los recordatorios automáticos. */
    var actualizadoEn: Long = System.currentTimeMillis()

    /** EFT: true si ya se envió el recordatorio para el estado actual (evita avisos repetidos). */
    var recordado: Boolean = false

    init {
        require(productos.isNotEmpty()) { "El pedido debe contener al menos un producto." }
    }

    /**
     * Copia del pedido con su estado actual. El repositorio entrega copias a la interfaz:
     * así Compose detecta los cambios de estado (instancias nuevas) y no se comparten
     * objetos mutables entre hilos.
     */
    fun copia(): Pedido = Pedido(
        idPedido, cliente, productos, estado, fecha, notas, inicioPromocion, finPromocion
    ).also {
        it.repartidor = repartidor
        it.actualizadoEn = actualizadoEn
        it.recordado = recordado
    }

    /** Copia del pedido asociada a otro cliente (cuando se editan los datos del cliente). */
    fun conCliente(nuevo: Cliente): Pedido = Pedido(
        idPedido, nuevo, productos, estado, fecha, notas, inicioPromocion, finPromocion
    ).also {
        it.repartidor = repartidor
        it.actualizadoEn = actualizadoEn
        it.recordado = recordado
    }

    fun calcularSubtotal(): Double = productos.sumOf { it.producto.precio * it.cantidad }

    // IVA del 19% incluido en los precios
    fun calcularImpuestos(): Double = calcularSubtotal() * 19.0 / 119.0

    private fun calcularDescuentoPorCantidad(): Double {
        val cantidadPizzas = productos
            .filter { it.producto.categoria == CategoriaProducto.PIZZA }
            .sumOf { it.cantidad }

        return if (cantidadPizzas > 3) calcularSubtotal() * 0.10 else 0.0
    }

    /** Indica si la fecha del pedido cae dentro del rango de promoción (Ranges). */
    fun estaEnPromocion(): Boolean {
        val inicio = inicioPromocion ?: return false
        val fin = finPromocion ?: return false
        return inicio <= fin && fecha in inicio..fin
    }

    /** Productos marcados con @Promocionable (detección dinámica por reflection). */
    fun productosPromocionables(): List<Producto> =
        productos
            .map { it.producto }
            .filter { it.javaClass.isAnnotationPresent(Promocionable::class.java) }
            .distinct()

    private fun calcularDescuentoPromocional(): Double {
        if (!estaEnPromocion()) return 0.0

        return productos.sumOf { item ->
            val promocion = item.producto.javaClass.getAnnotation(Promocionable::class.java)
            if (promocion != null) {
                item.producto.precio * item.cantidad * promocion.descuentoPorcentaje / 100.0
            } else {
                0.0
            }
        }
    }

    fun calcularDescuento(): Double = calcularDescuentoPorCantidad() + calcularDescuentoPromocional()

    fun calcularTotal(): Double = calcularSubtotal() - calcularDescuento()

    fun cambiarEstado(nuevoEstado: EstadoPedido) {
        estado = nuevoEstado
        actualizadoEn = System.currentTimeMillis()
        recordado = false
    }

    // Sobrecarga del operador +
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) { "Solo se pueden combinar pedidos del mismo cliente." }

        val productosCombinados = (productos + otro.productos)
            .groupBy { it.producto }
            .map { (producto, items) -> ItemPedido(producto, items.sumOf { it.cantidad }) }

        val notasCombinadas = listOfNotNull(notas, otro.notas)
            .joinToString("; ")
            .ifEmpty { null }

        // Se conserva el periodo de promoción para recalcular descuentos
        return Pedido(
            idPedido = idPedido,
            cliente = cliente,
            productos = productosCombinados,
            fecha = fecha,
            notas = notasCombinadas,
            inicioPromocion = inicioPromocion ?: otro.inicioPromocion,
            finPromocion = finPromocion ?: otro.finPromocion
        )
    }

    // Desestructuración
    operator fun component1() = cliente
    operator fun component2() = productos
    operator fun component3() = calcularTotal()

    /** Líneas de texto con el detalle del pedido (para mostrar en pantalla). */
    fun lineasResumen(): List<String> {
        val lineas = mutableListOf<String>()
        productos.forEach {
            lineas += "${it.producto.nombre} x${it.cantidad} = " +
                    Formateador.formatearPrecio(it.producto.precio * it.cantidad)
        }
        lineas += "Subtotal: ${Formateador.formatearPrecio(calcularSubtotal())}"
        lineas += "Descuento: ${Formateador.formatearPrecio(calcularDescuento())}"
        lineas += "TOTAL: ${Formateador.formatearPrecio(calcularTotal())}"
        return lineas
    }
}
