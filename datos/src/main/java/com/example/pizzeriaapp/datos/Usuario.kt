package com.example.pizzeriaapp.datos

open class Usuario(
    open val nombre: String,
    open val contacto: String
) {
    open fun descripcion(): String = "$nombre ($contacto)"
}
