package com.example.pizzeriaapp.datos

@Promocionable(
    descuentoPorcentaje = 20,
    descripcion = "Combo familiar: pizza + bebida"
)
class ComboPromocional(
    nombre: String,
    precio: Double,
    ingredientes: Map<String, Int> = emptyMap()
) : Producto(nombre, precio, CategoriaProducto.PIZZA, ingredientes)
