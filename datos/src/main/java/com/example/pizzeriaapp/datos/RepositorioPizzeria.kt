package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Formateador
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.Validaciones
import java.time.LocalDateTime
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Módulo de datos: guarda clientes, productos y pedidos en memoria
 * y contiene la lógica de validación y registro (sin duplicados).
 *
 * Semana 8: ahora existe una instancia compartida ([compartido]) que usan la interfaz,
 * el Service y el Content Provider. Como varios hilos pueden usarla a la vez, los métodos
 * están sincronizados, y hacia afuera siempre se entregan copias de los pedidos.
 */
class RepositorioPizzeria {

    companion object {
        /** Instancia única de la aplicación (la usan ViewModel, Service y Content Provider). */
        val compartido: RepositorioPizzeria by lazy { RepositorioPizzeria() }
    }

    /** Catálogo fijo de productos. */
    val productos: List<Producto> = listOf(
        Producto(
            "Pepperoni", 8990.0, CategoriaProducto.PIZZA,
            mapOf("Queso" to 2, "Pepperoni" to 2, "Salsa de tomate" to 1)
        ),
        Producto(
            "Margarita", 7990.0, CategoriaProducto.PIZZA,
            mapOf("Queso" to 2, "Salsa de tomate" to 1)
        ),
        ProductoPromocional("Pizza Familiar", 12990.0, CategoriaProducto.PIZZA),
        ComboPromocional("Combo Familiar", 15990.0),
        Producto("Coca-Cola", 1990.0, CategoriaProducto.BEBIDA)
    )

    private val registro = RegistroService()
    private val clientes = mutableListOf<Cliente>()
    private val pedidos = mutableListOf<Pedido>()
    private var siguienteIdPedido = 1

    /** Semana 8: repartidores de la pizzería (se asignan cuando un pedido sale "En camino"). */
    private val repartidores = mutableListOf(
        Repartidor("Carlos Muñoz", "+56911112222", "Centro"),
        Repartidor("Javiera Soto", "+56933334444", "Norte"),
        Repartidor("Matías Rojas", "+56977778888", "Sur")
    )

    // ---------- EFT: historial de actividades ----------

    private val historial = mutableListOf<EventoHistorial>()
    private var siguienteIdEvento = 1

    /** Anota una actividad. [usuario] por defecto es quien tiene la sesión iniciada ("Sistema" si nadie). */
    private fun registrarEvento(
        tipo: TipoEvento,
        idPedido: Int?,
        cliente: String,
        detalle: String,
        usuario: String? = null
    ) {
        val actor = usuario ?: ServicioAutenticacion.compartido.sesionActual?.nombre ?: "Sistema"
        historial.add(
            EventoHistorial(siguienteIdEvento++, LocalDateTime.now(), tipo, idPedido, cliente, detalle, actor)
        )
    }

    @Synchronized
    fun obtenerHistorial(): List<EventoHistorial> = historial.toList()

    // ---------- Semana 8: avisos de cambios ----------

    private val oyentes = CopyOnWriteArrayList<() -> Unit>()

    /** Registra una función que se ejecuta cada vez que cambian los datos (puede ser en otro hilo). */
    fun agregarOyente(oyente: () -> Unit) {
        oyentes.add(oyente)
    }

    fun quitarOyente(oyente: () -> Unit) {
        oyentes.remove(oyente)
    }

    private fun notificar() {
        oyentes.forEach { it() }
    }

    val datosCargados: Boolean
        @Synchronized get() = clientes.isNotEmpty()

    /** Carga datos de ejemplo la primera vez. */
    @Synchronized
    fun cargarDatosIniciales() {
        if (clientes.isNotEmpty()) return

        registrarCliente("Juan Perez", "juan@gmail.com", "+56912345678", "Av. Principal 123")
        registrarCliente("Ana Soto", "ana@gmail.com", "+56955556666", "Calle Sur 45")

        val juan = clientes.first()
        crearPedido(juan, productos[0], 2)
        crearPedido(juan, productos[3], 1)
    }

    @Synchronized
    fun registrarCliente(
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String = "Sin dirección"
    ): Resultado<Cliente> {

        if (nombre.isBlank()) return Resultado.Error("El nombre es obligatorio.")
        Validaciones.mensajeErrorCorreo(correo)?.let { return Resultado.Error(it) }
        Validaciones.mensajeErrorTelefono(telefono)?.let { return Resultado.Error(it) }

        val cliente = Cliente(
            nombre.trim(),
            correo.trim(),
            Validaciones.normalizarTelefono(telefono),
            direccion
        )

        // equals()/hashCode() de Cliente evitan duplicados (mismo nombre y correo)
        if (!registro.registrarCliente(cliente)) {
            return Resultado.Error("El cliente ${cliente.nombre} ya está registrado.")
        }

        clientes.add(cliente)
        registrarEvento(TipoEvento.CLIENTE, null, cliente.nombre, "Cliente registrado")
        notificar()
        return Resultado.Exito(cliente)
    }

    /**
     * EFT – editar un cliente. Sus pedidos pasan a mostrar los datos nuevos.
     * Falla si el nombre/correo nuevos ya pertenecen a otro cliente.
     */
    @Synchronized
    fun actualizarCliente(
        original: Cliente,
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String
    ): Resultado<Cliente> {
        if (original !in clientes) return Resultado.Error("El cliente ya no existe.")
        if (nombre.isBlank()) return Resultado.Error("El nombre es obligatorio.")
        Validaciones.mensajeErrorCorreo(correo)?.let { return Resultado.Error(it) }
        Validaciones.mensajeErrorTelefono(telefono)?.let { return Resultado.Error(it) }

        val nuevo = Cliente(
            nombre.trim(),
            correo.trim(),
            Validaciones.normalizarTelefono(telefono),
            direccion.trim().ifEmpty { "Sin dirección" }
        )

        // La igualdad de Cliente es nombre + correo: si cambian, no puede coincidir con otro cliente
        if (nuevo != original && clientes.any { it == nuevo }) {
            return Resultado.Error("Ya existe otro cliente con ese nombre y correo.")
        }

        val indice = clientes.indexOf(original)
        clientes[indice] = nuevo
        registro.eliminarCliente(original)
        registro.registrarCliente(nuevo)
        for (i in pedidos.indices) {
            if (pedidos[i].cliente == original) pedidos[i] = pedidos[i].conCliente(nuevo)
        }

        registrarEvento(TipoEvento.CLIENTE, null, nuevo.nombre, "Datos del cliente actualizados")
        notificar()
        return Resultado.Exito(nuevo)
    }

    /**
     * EFT – eliminar un cliente. No se permite si tiene pedidos en curso; sus pedidos ya
     * terminados se conservan en el historial.
     */
    @Synchronized
    fun eliminarCliente(cliente: Cliente): Resultado<Unit> {
        val enCurso = pedidos.count { it.cliente == cliente && !it.estado.esFinal }
        if (enCurso > 0) {
            return Resultado.Error(
                "No se puede eliminar a ${cliente.nombre}: tiene $enCurso pedido(s) en curso."
            )
        }
        if (!clientes.remove(cliente)) return Resultado.Error("El cliente ya no existe.")

        registro.eliminarCliente(cliente)
        registrarEvento(TipoEvento.CLIENTE, null, cliente.nombre, "Cliente eliminado")
        notificar()
        return Resultado.Exito(Unit)
    }

    @Synchronized
    fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int): Resultado<Pedido> {

        Validaciones.mensajeErrorCantidad(cantidad)?.let { return Resultado.Error(it) }

        val promocion = Validaciones.periodoPromocion
        val pedido = Pedido(
            idPedido = siguienteIdPedido++,
            cliente = cliente,
            productos = listOf(ItemPedido(producto, cantidad)),
            inicioPromocion = promocion.start,
            finPromocion = promocion.endInclusive
        )

        pedidos.add(pedido)
        registrarEvento(
            TipoEvento.CREADO, pedido.idPedido, cliente.nombre,
            "${producto.nombre} x$cantidad por ${Formateador.formatearPrecio(pedido.calcularTotal())}"
        )
        notificar()
        return Resultado.Exito(pedido.copia())
    }

    @Synchronized
    fun obtenerClientes(): List<Cliente> = clientes.toList()

    /** Copias de los pedidos (la interfaz detecta así los cambios de estado). */
    @Synchronized
    fun obtenerPedidos(): List<Pedido> = pedidos.map { it.copia() }

    @Synchronized
    fun obtenerPedido(idPedido: Int): Pedido? =
        pedidos.firstOrNull { it.idPedido == idPedido }?.copia()

    @Synchronized
    fun obtenerRepartidores(): List<Repartidor> =
        repartidores.map { Repartidor(it.nombre, it.contacto, it.zona, it.disponible) }

    /**
     * Cambia el estado de un pedido (Semana 8).
     *  - Al pasar a EN_CAMINO se asigna el primer repartidor disponible.
     *  - Al pasar a ENTREGADO o CANCELADO el repartidor queda libre.
     *  - Un pedido entregado o cancelado ya no puede cambiar.
     */
    @Synchronized
    fun cambiarEstado(idPedido: Int, nuevoEstado: EstadoPedido): Resultado<Pedido> {
        val pedido = pedidos.firstOrNull { it.idPedido == idPedido }
            ?: return Resultado.Error("No existe el pedido #$idPedido.")

        if (pedido.estado.esFinal) {
            return Resultado.Error(
                "El pedido #$idPedido ya está ${pedido.estado.etiqueta.lowercase()}."
            )
        }

        if (nuevoEstado == EstadoPedido.EN_CAMINO && pedido.repartidor == null) {
            val libre = repartidores.firstOrNull { it.disponible }
                ?: return Resultado.Error("No hay repartidores disponibles para el pedido #$idPedido.")
            libre.disponible = false
            pedido.repartidor = libre
        }
        if (nuevoEstado.esFinal) {
            pedido.repartidor?.disponible = true
        }

        val anterior = pedido.estado
        pedido.cambiarEstado(nuevoEstado)
        val repartidorTexto = pedido.repartidor?.let { " (repartidor: ${it.nombre})" }.orEmpty()
        registrarEvento(
            if (nuevoEstado == EstadoPedido.CANCELADO) TipoEvento.CANCELADO else TipoEvento.ESTADO,
            idPedido, pedido.cliente.nombre,
            "${anterior.etiqueta} → ${nuevoEstado.etiqueta}$repartidorTexto"
        )
        notificar()
        return Resultado.Exito(pedido.copia())
    }

    /** EFT – eliminar un pedido. Si estaba en camino, el repartidor queda libre. */
    @Synchronized
    fun eliminarPedido(idPedido: Int): Resultado<Unit> {
        val pedido = pedidos.firstOrNull { it.idPedido == idPedido }
            ?: return Resultado.Error("No existe el pedido #$idPedido.")

        if (!pedido.estado.esFinal) pedido.repartidor?.disponible = true
        pedidos.remove(pedido)
        registrarEvento(
            TipoEvento.ELIMINADO, idPedido, pedido.cliente.nombre,
            "Pedido eliminado (estaba: ${pedido.estado.etiqueta})"
        )
        notificar()
        return Resultado.Exito(Unit)
    }

    /**
     * EFT – recordatorios automáticos. Devuelve los pedidos que llevan [umbralMs] o más en
     * "En preparación" o "Listo" sin cambiar de estado, y los marca para no avisar dos veces.
     */
    @Synchronized
    fun pedidosParaRecordar(ahora: Long, umbralMs: Long): List<Pedido> {
        val pendientes = pedidos.filter {
            (it.estado == EstadoPedido.EN_PREPARACION || it.estado == EstadoPedido.LISTO) &&
                !it.recordado &&
                ahora - it.actualizadoEn >= umbralMs
        }
        if (pendientes.isEmpty()) return emptyList()

        pendientes.forEach {
            it.recordado = true
            registrarEvento(
                TipoEvento.RECORDATORIO, it.idPedido, it.cliente.nombre,
                "Recordatorio: lleva ${(ahora - it.actualizadoEn) / 60_000} min en \"${it.estado.etiqueta}\"",
                usuario = "Sistema"
            )
        }
        notificar()
        return pendientes.map { it.copia() }
    }

    @Synchronized
    fun resumen(): ResumenGeneral = ResumenGeneral(
        totalClientes = clientes.size,
        totalPedidos = pedidos.size,
        ultimoCliente = clientes.lastOrNull()?.nombre
    )

    /** Pedidos que cuentan para las ventas (los cancelados no). */
    private fun vigentes(): List<Pedido> = pedidos.filter { it.estado != EstadoPedido.CANCELADO }

    /** Resumen por cliente: cuántos pedidos tiene y cuánto ha gastado. */
    @Synchronized
    fun resumenClientes(): ResumenClientes {
        val pedidosPorCliente = vigentes().groupBy { it.cliente }

        val detalle = clientes.map { cliente ->
            val suyos = pedidosPorCliente[cliente].orEmpty()
            DetalleCliente(
                nombre = cliente.nombre,
                cantidadPedidos = suyos.size,
                totalGastado = suyos.sumOf { it.calcularTotal() }
            )
        }.sortedByDescending { it.totalGastado }

        return ResumenClientes(
            totalClientes = clientes.size,
            clientesConPedidos = detalle.count { it.cantidadPedidos > 0 },
            detalle = detalle
        )
    }

    /** Resumen de ventas: total vendido, descuentos y producto más vendido. */
    @Synchronized
    fun resumenPedidos(): ResumenPedidos {
        val validos = vigentes()
        val unidadesPorProducto = validos
            .flatMap { it.productos }
            .groupBy { it.producto.nombre }
            .mapValues { (_, items) -> items.sumOf { it.cantidad } }

        return ResumenPedidos(
            totalPedidos = validos.size,
            totalVendido = validos.sumOf { it.calcularTotal() },
            totalDescuentos = validos.sumOf { it.calcularDescuento() },
            productoMasVendido = unidadesPorProducto.maxByOrNull { it.value }?.key
        )
    }
}
