package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Resultado
import java.security.MessageDigest
import java.util.UUID
import kotlin.random.Random

/** Perfil de acceso: el personal gestiona todo; el cliente solo consulta lo suyo. */
enum class Rol(val etiqueta: String) {
    ADMINISTRADOR("Personal de la pizzería"),
    CLIENTE("Cliente")
}

/** Datos del usuario con la sesión iniciada. */
data class Sesion(
    val usuario: String,
    val nombre: String,
    val correo: String,
    val rol: Rol
) {
    val esPersonal: Boolean
        get() = rol == Rol.ADMINISTRADOR
}

/**
 * EFT – Paso 1: sistema de autenticación (usuarios en memoria).
 *
 *  - Las contraseñas nunca se guardan: solo su hash SHA-256 con una "sal" propia de cada cuenta.
 *  - Tras [MAX_INTENTOS] intentos fallidos la cuenta se bloquea [BLOQUEO_MS] milisegundos.
 *  - Recuperación: se genera un código de 6 dígitos con vigencia limitada; con ese código se define
 *    una contraseña nueva (que debe cumplir las reglas de [errorClaveNueva]).
 *
 * El reloj se puede reemplazar en las pruebas para simular el paso del tiempo.
 */
class ServicioAutenticacion(private val reloj: () -> Long = { System.currentTimeMillis() }) {

    companion object {
        /** Instancia única que comparten la interfaz y el repositorio. */
        val compartido: ServicioAutenticacion by lazy { ServicioAutenticacion() }

        const val MAX_INTENTOS = 3
        const val BLOQUEO_MS = 30_000L
        const val VIGENCIA_CODIGO_MS = 10 * 60_000L
        const val MAX_ERRORES_CODIGO = 3

        /** Reglas de una contraseña nueva. Devuelve el mensaje del primer problema, o null si es válida. */
        fun errorClaveNueva(clave: String): String? = when {
            clave.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
            clave.any { it.isWhitespace() } -> "La contraseña no puede contener espacios."
            clave.none { it.isLetter() } -> "Debe incluir al menos una letra."
            clave.none { it.isDigit() } -> "Debe incluir al menos un número."
            else -> null
        }

        private fun calcularHash(sal: String, clave: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest((sal + clave).toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }

    private class Cuenta(
        val usuario: String,
        val nombre: String,
        val correo: String,
        val rol: Rol,
        var sal: String,
        var hash: String
    )

    private class CodigoRecuperacion(val codigo: String, val expira: Long, var errores: Int = 0)

    private class Intentos(var fallidos: Int = 0, var bloqueadoHasta: Long = 0L)

    private val cuentas = mutableListOf<Cuenta>()
    private val codigos = mutableMapOf<String, CodigoRecuperacion>()
    private val intentos = mutableMapOf<String, Intentos>()

    /** Usuario con la sesión iniciada (null = nadie ha ingresado). */
    @Volatile
    var sesionActual: Sesion? = null
        private set

    init {
        // Cuentas de ejemplo para la evaluación
        crearCuenta("admin", "Administrador", "admin@pizzeria.cl", Rol.ADMINISTRADOR, "Admin123")
        crearCuenta("juan", "Juan Perez", "juan@gmail.com", Rol.CLIENTE, "Cliente123")
    }

    private fun crearCuenta(usuario: String, nombre: String, correo: String, rol: Rol, clave: String) {
        val sal = UUID.randomUUID().toString()
        cuentas.add(Cuenta(usuario, nombre, correo, rol, sal, calcularHash(sal, clave)))
    }

    private fun buscar(usuarioOCorreo: String): Cuenta? =
        cuentas.firstOrNull {
            it.usuario == usuarioOCorreo || it.correo.lowercase() == usuarioOCorreo
        }

    @Synchronized
    fun iniciarSesion(usuario: String, clave: String): Resultado<Sesion> {
        val llave = usuario.trim().lowercase()
        if (llave.isEmpty()) return Resultado.Error("Ingresa tu usuario o correo.")
        if (clave.isEmpty()) return Resultado.Error("Ingresa tu contraseña.")

        val ahora = reloj()
        val registro = intentos.getOrPut(llave) { Intentos() }

        if (registro.bloqueadoHasta > ahora) {
            val segundos = (registro.bloqueadoHasta - ahora + 999) / 1000
            return Resultado.Error("Demasiados intentos fallidos. Intenta de nuevo en $segundos s.")
        }

        val cuenta = buscar(llave)
        if (cuenta == null || cuenta.hash != calcularHash(cuenta.sal, clave)) {
            registro.fallidos++
            if (registro.fallidos >= MAX_INTENTOS) {
                registro.fallidos = 0
                registro.bloqueadoHasta = ahora + BLOQUEO_MS
                return Resultado.Error(
                    "Demasiados intentos fallidos. Acceso bloqueado por ${BLOQUEO_MS / 1000} s."
                )
            }
            val restantes = MAX_INTENTOS - registro.fallidos
            return Resultado.Error("Usuario o contraseña incorrectos. Te quedan $restantes intento(s).")
        }

        registro.fallidos = 0
        val sesion = Sesion(cuenta.usuario, cuenta.nombre, cuenta.correo, cuenta.rol)
        sesionActual = sesion
        return Resultado.Exito(sesion)
    }

    @Synchronized
    fun cerrarSesion() {
        sesionActual = null
    }

    /**
     * Paso 1 de la recuperación: genera el código y lo devuelve. En una app real se enviaría por
     * correo; aquí la interfaz lo muestra como "correo simulado".
     */
    @Synchronized
    fun solicitarCodigo(correo: String): Resultado<String> {
        val llave = correo.trim().lowercase()
        if (llave.isEmpty()) return Resultado.Error("Ingresa tu correo.")
        if (cuentas.none { it.correo.lowercase() == llave }) {
            return Resultado.Error("No existe una cuenta con ese correo.")
        }

        val codigo = Random.nextInt(100_000, 1_000_000).toString()
        codigos[llave] = CodigoRecuperacion(codigo, reloj() + VIGENCIA_CODIGO_MS)
        return Resultado.Exito(codigo)
    }

    /** Paso 2 de la recuperación: valida el código y cambia la contraseña. */
    @Synchronized
    fun restablecerClave(
        correo: String,
        codigo: String,
        nuevaClave: String,
        confirmacion: String
    ): Resultado<Unit> {
        val llave = correo.trim().lowercase()
        val cuenta = cuentas.firstOrNull { it.correo.lowercase() == llave }
            ?: return Resultado.Error("No existe una cuenta con ese correo.")
        val pendiente = codigos[llave]
            ?: return Resultado.Error("Primero solicita un código de recuperación.")

        if (reloj() > pendiente.expira) {
            codigos.remove(llave)
            return Resultado.Error("El código venció. Solicita uno nuevo.")
        }
        if (codigo.trim() != pendiente.codigo) {
            pendiente.errores++
            if (pendiente.errores >= MAX_ERRORES_CODIGO) {
                codigos.remove(llave)
                return Resultado.Error("Código incorrecto demasiadas veces. Solicita uno nuevo.")
            }
            return Resultado.Error("Código incorrecto.")
        }

        errorClaveNueva(nuevaClave)?.let { return Resultado.Error(it) }
        if (nuevaClave != confirmacion) return Resultado.Error("Las contraseñas no coinciden.")
        if (calcularHash(cuenta.sal, nuevaClave) == cuenta.hash) {
            return Resultado.Error("La nueva contraseña debe ser distinta a la anterior.")
        }

        cuenta.sal = UUID.randomUUID().toString()
        cuenta.hash = calcularHash(cuenta.sal, nuevaClave)
        codigos.remove(llave)
        intentos.remove(cuenta.usuario)
        intentos.remove(llave)
        return Resultado.Exito(Unit)
    }
}
