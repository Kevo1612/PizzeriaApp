package com.example.pizzeriaapp.utilidades

import java.time.LocalDate

/**
 * Validaciones de datos de entrada usando Regex y Ranges.
 * Módulo de utilidades: funciones reutilizables por datos y UI.
 */
object Validaciones {

    // Formato estándar: nombre@dominio.com
    private val regexCorreo =
        Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // Código de país (2 dígitos) + número nacional de 9 o 10 dígitos. Ej: +56912345678
    private val regexTelefono = Regex("^\\+\\d{2}\\d{9,10}$")

    val RANGO_CANTIDAD: IntRange = 1..100

    // Periodo de promociones por defecto: desde hoy hasta 30 días más
    val periodoPromocion: ClosedRange<LocalDate>
        get() {
            val hoy = LocalDate.now()
            return hoy..hoy.plusDays(30)
        }

    fun validarCorreo(correo: String): Boolean = regexCorreo.matches(correo.trim())

    /** Quita espacios, guiones y paréntesis: "+56 (912) 345-678" -> "+56912345678" */
    fun normalizarTelefono(telefono: String): String =
        telefono.replace(Regex("[\\s()\\-]"), "")

    fun validarTelefono(telefono: String): Boolean =
        regexTelefono.matches(normalizarTelefono(telefono))

    fun validarCantidad(cantidad: Int): Boolean = cantidad in RANGO_CANTIDAD

    fun validarFecha(fecha: LocalDate): Boolean = fecha in periodoPromocion

    // ---------- Mensajes de error claros (null = sin error) ----------

    fun mensajeErrorCorreo(correo: String): String? =
        if (validarCorreo(correo)) null else "Correo inválido: use el formato nombre@dominio.com"

    fun mensajeErrorTelefono(telefono: String): String? =
        if (validarTelefono(telefono)) null else "Teléfono inválido: use + código de país y 9-10 dígitos"

    fun mensajeErrorCantidad(cantidad: Int): String? =
        if (validarCantidad(cantidad)) null
        else "Cantidad inválida: debe estar entre ${RANGO_CANTIDAD.first} y ${RANGO_CANTIDAD.last}"

    // ---------- Casos de prueba (correctos, incorrectos y límites) ----------

    data class CasoValidacion(
        val campo: String,
        val valor: String,
        val esperado: Boolean,
        val obtenido: Boolean
    ) {
        val correcto: Boolean get() = esperado == obtenido
    }

    fun casosDePrueba(): List<CasoValidacion> {
        val rango = periodoPromocion
        val casos = mutableListOf<CasoValidacion>()

        listOf("juan@gmail.com" to true, "juan@gmail" to false, "@gmail.com" to false)
            .forEach { (v, e) -> casos += CasoValidacion("Correo", v, e, validarCorreo(v)) }

        listOf("+56912345678" to true, "+56 (912) 345-678" to true, "123456" to false)
            .forEach { (v, e) -> casos += CasoValidacion("Teléfono", v, e, validarTelefono(v)) }

        // Límites del rango 1..100
        listOf(0 to false, 1 to true, 100 to true, 101 to false)
            .forEach { (v, e) -> casos += CasoValidacion("Cantidad", v.toString(), e, validarCantidad(v)) }

        // Límites del periodo de promoción
        listOf(
            rango.start.minusDays(1) to false,
            rango.start to true,
            rango.endInclusive to true,
            rango.endInclusive.plusDays(1) to false
        ).forEach { (v, e) -> casos += CasoValidacion("Fecha", v.toString(), e, validarFecha(v)) }

        return casos
    }
}
