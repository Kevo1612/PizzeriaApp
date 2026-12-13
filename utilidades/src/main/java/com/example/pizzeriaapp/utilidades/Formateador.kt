package com.example.pizzeriaapp.utilidades

object Formateador {

    /**
     * Formatea un teléfono al estilo +XX (XXX) XXX-XXXX.
     * - 10 dígitos nacionales: +15 (555) 123-4567
     * - 9 dígitos nacionales (ej. Chile): +56 (912) 345-678
     */
    fun formatearTelefono(telefono: String): String {
        val limpio = Validaciones.normalizarTelefono(telefono)

        require(Validaciones.validarTelefono(limpio)) {
            "Teléfono inválido: use + código de país y 9-10 dígitos (ej: +56912345678)"
        }

        val pais = limpio.substring(1, 3)
        val nacional = limpio.substring(3)

        return "+$pais (${nacional.substring(0, 3)}) ${nacional.substring(3, 6)}-${nacional.substring(6)}"
    }

    fun formatearPrecio(precio: Double): String = "$" + "%.0f".format(precio)
}
