package com.example.pizzeriaapp.datos

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Promocionable(
    val descuentoPorcentaje: Int,
    val descripcion: String
)
