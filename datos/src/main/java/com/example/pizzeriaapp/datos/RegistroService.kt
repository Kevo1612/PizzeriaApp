package com.example.pizzeriaapp.datos

/**
 * Evita duplicados usando equals()/hashCode() de Cliente y Producto en colecciones Set.
 */
class RegistroService {

    private val clientes = mutableSetOf<Cliente>()
    private val productos = mutableSetOf<Producto>()

    /** Devuelve true si se registró, false si ya existía (duplicado). */
    fun registrarCliente(cliente: Cliente): Boolean = clientes.add(cliente)

    /** Quita un cliente del registro (para poder volver a registrarlo o cambiar sus datos). */
    fun eliminarCliente(cliente: Cliente): Boolean = clientes.remove(cliente)

    fun registrarProducto(producto: Producto): Boolean = productos.add(producto)

    fun cantidadClientes(): Int = clientes.size

    fun cantidadProductos(): Int = productos.size
}
