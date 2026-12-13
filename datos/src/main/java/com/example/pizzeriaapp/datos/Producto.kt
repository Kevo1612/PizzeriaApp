package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Formateador

enum class CategoriaProducto {
    PIZZA,
    BEBIDA,
    INGREDIENTE
}

open class Producto(
    val nombre: String,
    val precio: Double,
    val categoria: CategoriaProducto,
    val ingredientes: Map<String, Int> = emptyMap()
) {

    init {
        require(nombre.isNotBlank()) { "El nombre del producto no puede estar vacío." }
        require(precio > 0) { "El precio debe ser mayor que cero." }
        require(ingredientes.values.all { it > 0 }) { "Las cantidades de ingredientes deben ser positivas." }
    }

    fun detallarProducto(): String =
        "$nombre [$categoria] ${Formateador.formatearPrecio(precio)}" +
                " - Ingredientes: ${ingredientes.keys.joinToString(", ").ifEmpty { "No aplica" }}"

    // Comparación mediante el operador ==
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Producto) return false
        return nombre.equals(other.nombre, ignoreCase = true) && categoria == other.categoria
    }

    // HashCode basado en nombre y categoría
    override fun hashCode(): Int {
        var result = nombre.lowercase().hashCode()
        result = 31 * result + categoria.hashCode()
        return result
    }
}
