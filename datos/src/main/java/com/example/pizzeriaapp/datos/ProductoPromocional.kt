package com.example.pizzeriaapp.datos

@Promocionable(
    descuentoPorcentaje = 15,
    descripcion = "Promoción especial de pizza"
)
class ProductoPromocional(
    nombre: String,
    precio: Double,
    categoria: CategoriaProducto,
    ingredientes: Map<String, Int> = emptyMap()
) : Producto(nombre, precio, categoria, ingredientes)
