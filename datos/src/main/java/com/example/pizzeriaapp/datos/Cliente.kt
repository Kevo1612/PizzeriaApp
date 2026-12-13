package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Validaciones

class Cliente(
    override val nombre: String,
    val correo: String,
    val telefono: String,
    val direccion: String
) : Usuario(nombre, telefono) {

    init {
        require(nombre.isNotBlank()) { "El nombre del cliente no puede estar vacío." }
        require(Validaciones.validarCorreo(correo)) {
            "Correo inválido: '$correo'. Use el formato nombre@dominio.com"
        }
        require(Validaciones.validarTelefono(telefono)) {
            "Teléfono inválido: '$telefono'. Use + código de país y 9-10 dígitos"
        }
    }

    override val contacto: String
        get() = telefono

    override fun descripcion(): String = "$nombre - $correo - $telefono"

    // Desestructuración de objetos: val (nombre, correo, telefono) = cliente
    operator fun component1() = nombre
    operator fun component2() = correo
    operator fun component3() = telefono

    // Igualdad por nombre y correo
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Cliente) return false
        return nombre == other.nombre && correo == other.correo
    }

    override fun hashCode(): Int {
        var result = nombre.hashCode()
        result = 31 * result + correo.hashCode()
        return result
    }
}
