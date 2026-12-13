package com.example.pizzeriaapp.utilidades

/**
 * Manejo de errores reutilizable: una operación termina con éxito (con un valor)
 * o con un error (con un mensaje claro para mostrar al usuario).
 */
sealed class Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>()
    data class Error(val mensaje: String) : Resultado<Nothing>()
}
