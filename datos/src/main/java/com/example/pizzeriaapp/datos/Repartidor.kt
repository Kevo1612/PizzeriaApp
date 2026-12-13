package com.example.pizzeriaapp.datos

class Repartidor(
    override val nombre: String,
    override val contacto: String,
    val zona: String,
    var disponible: Boolean = true
) : Usuario(nombre, contacto) {

    override fun descripcion(): String =
        "$nombre - zona $zona - ${if (disponible) "disponible" else "en entrega"}"
}
