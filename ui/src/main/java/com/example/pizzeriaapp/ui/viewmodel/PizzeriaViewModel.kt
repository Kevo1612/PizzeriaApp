package com.example.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.Cliente
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.datos.EventoHistorial
import com.example.pizzeriaapp.datos.Pedido
import com.example.pizzeriaapp.datos.Producto
import com.example.pizzeriaapp.datos.Repartidor
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.datos.ResumenClientes
import com.example.pizzeriaapp.datos.ResumenGeneral
import com.example.pizzeriaapp.datos.ResumenPedidos
import com.example.pizzeriaapp.datos.ServicioAutenticacion
import com.example.pizzeriaapp.datos.Sesion
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

/** Mensaje de retroalimentación para el usuario (éxito o error). */
data class MensajeUi(val texto: String, val esError: Boolean)

/**
 * Estado de la notificación de progreso.
 * @param mensaje texto que se muestra mientras dura la tarea ("Cargando datos...").
 * @param progreso avance entre 0 y 1; null = progreso indeterminado.
 */
data class EstadoCarga(val mensaje: String, val progreso: Float? = null)

/**
 * Conecta la lógica del módulo de datos con la interfaz Compose.
 * Expone los datos como LiveData: cuando cambian, la pantalla se actualiza sola.
 *
 * Semana 6: además guarda la pantalla actual (navegación del menú) y el estado de
 * carga que controla cuándo aparece y desaparece el indicador de progreso.
 */
class PizzeriaViewModel : ViewModel() {

    // Semana 8: repositorio compartido con el Service y el Content Provider (misma instancia)
    private val repositorio = RepositorioPizzeria.compartido

    // EFT: autenticación (instancia compartida: todas las Activity ven la misma sesión)
    private val autenticacion = ServicioAutenticacion.compartido

    val productos: List<Producto> = repositorio.productos

    private val _sesion = MutableLiveData<Sesion?>(autenticacion.sesionActual)
    /** null = nadie ha iniciado sesión (se muestra la pantalla de acceso). */
    val sesion: LiveData<Sesion?> = _sesion

    private val _historial = MutableLiveData<List<EventoHistorial>>(emptyList())
    val historial: LiveData<List<EventoHistorial>> = _historial

    private val _busquedaHistorial = MutableLiveData("")
    val busquedaHistorial: LiveData<String> = _busquedaHistorial

    private val _clientes = MutableLiveData<List<Cliente>>(emptyList())
    val clientes: LiveData<List<Cliente>> = _clientes

    private val _pedidos = MutableLiveData<List<Pedido>>(emptyList())
    val pedidos: LiveData<List<Pedido>> = _pedidos

    private val _repartidores = MutableLiveData<List<Repartidor>>(emptyList())
    val repartidores: LiveData<List<Repartidor>> = _repartidores

    private val _resumen = MutableLiveData<ResumenGeneral?>(null)
    val resumen: LiveData<ResumenGeneral?> = _resumen

    private val _clienteSeleccionado = MutableLiveData<Cliente?>(null)
    val clienteSeleccionado: LiveData<Cliente?> = _clienteSeleccionado

    private val _mensaje = MutableLiveData<MensajeUi?>(null)
    val mensaje: LiveData<MensajeUi?> = _mensaje

    // ---------- Semana 6: navegación ----------

    private val _pantallaActual = MutableLiveData(Pantalla.INICIO)
    val pantallaActual: LiveData<Pantalla> = _pantallaActual

    // ---------- Semana 6: notificaciones de progreso ----------

    private val _carga = MutableLiveData<EstadoCarga?>(null)
    /** null = no hay tareas en curso (el indicador se oculta). */
    val carga: LiveData<EstadoCarga?> = _carga

    private val _resumenClientes = MutableLiveData<ResumenClientes?>(null)
    val resumenClientes: LiveData<ResumenClientes?> = _resumenClientes

    private val _resumenPedidos = MutableLiveData<ResumenPedidos?>(null)
    val resumenPedidos: LiveData<ResumenPedidos?> = _resumenPedidos

    /** Id del último pedido creado desde este ViewModel (para abrirlo destacado en la lista). */
    var ultimoPedidoId: Int? = null
        private set

    /**
     * Semana 8: el Service o el Receiver pueden cambiar pedidos desde otro hilo.
     * El repositorio avisa y se publican los datos nuevos con postValue.
     */
    private val oyenteRepositorio: () -> Unit = {
        _clientes.postValue(clientesVisibles(repositorio.obtenerClientes()))
        _pedidos.postValue(pedidosVisibles(repositorio.obtenerPedidos()))
        _repartidores.postValue(repositorio.obtenerRepartidores())
        _historial.postValue(historialVisible(repositorio.obtenerHistorial()))
        _resumen.postValue(repositorio.resumen())
    }

    // ---------- EFT: lo que cada rol puede ver ----------
    // El personal ve todo; un cliente solo ve sus propios pedidos y su historial.

    private fun clientesVisibles(todos: List<Cliente>): List<Cliente> =
        if (autenticacion.sesionActual?.esPersonal == true) todos else emptyList()

    private fun pedidosVisibles(todos: List<Pedido>): List<Pedido> {
        val actual = autenticacion.sesionActual ?: return emptyList()
        return if (actual.esPersonal) todos
        else todos.filter { it.cliente.correo.equals(actual.correo, ignoreCase = true) }
    }

    private fun historialVisible(todos: List<EventoHistorial>): List<EventoHistorial> {
        val actual = autenticacion.sesionActual ?: return emptyList()
        return if (actual.esPersonal) todos
        else todos.filter { it.cliente.equals(actual.nombre, ignoreCase = true) }
    }

    init {
        repositorio.agregarOyente(oyenteRepositorio)
        if (repositorio.datosCargados) {
            // Otra Activity (o el Content Provider) ya cargó los datos: no se repite la carga
            refrescar()
            _clienteSeleccionado.value = repositorio.obtenerClientes().lastOrNull()
        } else {
            cargarDatosIniciales()
        }
    }

    override fun onCleared() {
        repositorio.quitarOyente(oyenteRepositorio)
        super.onCleared()
    }

    /** Primera carga desde el módulo de datos, con mensaje "Cargando datos...". */
    private fun cargarDatosIniciales() {
        ejecutarConProgreso(
            pasos = listOf("Cargando datos...", "Cargando clientes...", "Cargando pedidos...")
        ) {
            repositorio.cargarDatosIniciales()
            refrescar()
            _clienteSeleccionado.value = repositorio.obtenerClientes().lastOrNull()
        }
    }

    /** Opción "Recargar datos" del menú. */
    fun recargarDatos() {
        ejecutarConProgreso(pasos = listOf("Actualizando datos...", "Sincronizando pedidos...")) {
            refrescar()
            // Los resúmenes anteriores quedan desactualizados
            _resumenClientes.value = null
            _resumenPedidos.value = null
        }
    }

    fun generarResumenClientes() {
        ejecutarConProgreso(
            pasos = listOf(
                "Leyendo clientes...",
                "Contando pedidos por cliente...",
                "Generando resumen de clientes..."
            )
        ) {
            _resumenClientes.value = withContext(Dispatchers.Default) {
                repositorio.resumenClientes()
            }
        }
    }

    fun generarResumenPedidos() {
        ejecutarConProgreso(
            pasos = listOf(
                "Leyendo pedidos...",
                "Calculando totales y descuentos...",
                "Generando resumen de pedidos..."
            )
        ) {
            _resumenPedidos.value = withContext(Dispatchers.Default) {
                repositorio.resumenPedidos()
            }
        }
    }

    /**
     * Ejecuta una tarea mostrando la notificación de progreso.
     * Cada paso actualiza el mensaje y el porcentaje; al terminar, carga = null
     * y la notificación desaparece con Fade Out.
     *
     * El delay() simula el tiempo que tardaría una fuente real (base de datos o red)
     * para que el progreso sea visible al usuario.
     */
    private fun ejecutarConProgreso(
        pasos: List<String>,
        duracionPasoMs: Long = 600,
        tarea: suspend () -> Unit
    ) {
        if (_carga.value != null) return // evita lanzar dos cargas a la vez

        viewModelScope.launch {
            try {
                pasos.forEachIndexed { indice, paso ->
                    _carga.value = EstadoCarga(paso, indice.toFloat() / pasos.size)
                    delay(duracionPasoMs)
                }
                tarea()
                _carga.value = EstadoCarga("¡Listo!", 1f)
                delay(350)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                _mensaje.value = MensajeUi(e.message ?: "Datos inválidos.", true)
            } catch (e: Exception) {
                _mensaje.value = MensajeUi("Error inesperado al cargar los datos.", true)
            } finally {
                _carga.value = null
            }
        }
    }

    private fun refrescar() {
        _clientes.value = clientesVisibles(repositorio.obtenerClientes())
        _pedidos.value = pedidosVisibles(repositorio.obtenerPedidos())
        _repartidores.value = repositorio.obtenerRepartidores()
        _historial.value = historialVisible(repositorio.obtenerHistorial())
        _resumen.value = repositorio.resumen()
    }

    // ---------- EFT: autenticación ----------

    /** Devuelve null si el ingreso fue exitoso, o el mensaje de error para mostrarlo en el login. */
    fun iniciarSesion(usuario: String, clave: String): String? =
        when (val resultado = autenticacion.iniciarSesion(usuario, clave)) {
            is Resultado.Exito -> {
                _sesion.value = resultado.valor
                _pantallaActual.value = Pantalla.INICIO
                refrescar()
                null
            }
            is Resultado.Error -> resultado.mensaje
        }

    fun cerrarSesion() {
        autenticacion.cerrarSesion()
        _sesion.value = null
        _pantallaActual.value = Pantalla.INICIO
        _resumenClientes.value = null
        _resumenPedidos.value = null
        refrescar()
    }

    /** Recuperación de contraseña, paso 1: devuelve el código (correo simulado) o un error. */
    fun solicitarCodigo(correo: String): Resultado<String> = autenticacion.solicitarCodigo(correo)

    /** Recuperación de contraseña, paso 2. */
    fun restablecerClave(
        correo: String,
        codigo: String,
        nuevaClave: String,
        confirmacion: String
    ): Resultado<Unit> = autenticacion.restablecerClave(correo, codigo, nuevaClave, confirmacion)

    // ---------- EFT: historial ----------

    fun buscarEnHistorial(texto: String) {
        _busquedaHistorial.value = texto
    }

    /** Abre el historial ya filtrado por el nombre del cliente. */
    fun verHistorialDe(cliente: Cliente) {
        _busquedaHistorial.value = cliente.nombre
        navegarA(Pantalla.HISTORIAL)
    }

    fun navegarA(pantalla: Pantalla) {
        _pantallaActual.value = pantalla
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    fun seleccionarCliente(cliente: Cliente) {
        _clienteSeleccionado.value = cliente
    }

    /** Devuelve true si el cliente se registró (para que la UI limpie el formulario). */
    fun registrarCliente(
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String = ""
    ): Boolean {
        val direccionFinal = direccion.trim().ifEmpty { "Sin dirección" }
        return when (val resultado = repositorio.registrarCliente(nombre, correo, telefono, direccionFinal)) {
            is Resultado.Exito -> {
                refrescar()
                _resumenClientes.value = null
                _clienteSeleccionado.value = resultado.valor
                _mensaje.value = MensajeUi("Cliente ${resultado.valor.nombre} registrado.", false)
                true
            }
            is Resultado.Error -> {
                _mensaje.value = MensajeUi(resultado.mensaje, true)
                false
            }
        }
    }

    /** Crea un pedido para el cliente seleccionado. */
    fun crearPedido(producto: Producto, cantidadTexto: String): Boolean {
        val cliente = _clienteSeleccionado.value
        if (cliente == null) {
            _mensaje.value = MensajeUi("Seleccione o registre un cliente primero.", true)
            return false
        }

        val cantidad = cantidadTexto.trim().toIntOrNull()
        if (cantidad == null) {
            _mensaje.value = MensajeUi("La cantidad debe ser un número entero.", true)
            return false
        }

        return when (val resultado = repositorio.crearPedido(cliente, producto, cantidad)) {
            is Resultado.Exito -> {
                ultimoPedidoId = resultado.valor.idPedido
                refrescar()
                _resumenClientes.value = null
                _resumenPedidos.value = null
                _mensaje.value = MensajeUi(
                    "Pedido #${resultado.valor.idPedido} creado para ${cliente.nombre}.", false
                )
                true
            }
            is Resultado.Error -> {
                _mensaje.value = MensajeUi(resultado.mensaje, true)
                false
            }
        }
    }

    // ---------- Semana 8: estados de pedido y mensajes ----------

    /** Cambia el estado de un pedido (actualizar o cancelar) y avisa el resultado. */
    fun cambiarEstadoPedido(idPedido: Int, nuevoEstado: EstadoPedido) {
        when (val resultado = repositorio.cambiarEstado(idPedido, nuevoEstado)) {
            is Resultado.Exito -> {
                _resumenClientes.value = null
                _resumenPedidos.value = null
                refrescar()
                _mensaje.value = MensajeUi(
                    "Pedido #$idPedido: ${nuevoEstado.etiqueta.lowercase()}.", false
                )
            }
            is Resultado.Error -> _mensaje.value = MensajeUi(resultado.mensaje, true)
        }
    }

    fun cancelarPedido(idPedido: Int) = cambiarEstadoPedido(idPedido, EstadoPedido.CANCELADO)

    // ---------- EFT: CRUD de clientes y eliminación de pedidos ----------

    /** Devuelve true si el cliente se actualizó (para que la UI cierre el modo edición). */
    fun actualizarCliente(
        original: Cliente,
        nombre: String,
        correo: String,
        telefono: String,
        direccion: String
    ): Boolean {
        return when (val resultado = repositorio.actualizarCliente(original, nombre, correo, telefono, direccion)) {
            is Resultado.Exito -> {
                refrescar()
                _resumenClientes.value = null
                _resumenPedidos.value = null
                if (_clienteSeleccionado.value == original) _clienteSeleccionado.value = resultado.valor
                _mensaje.value = MensajeUi("Cliente ${resultado.valor.nombre} actualizado.", false)
                true
            }
            is Resultado.Error -> {
                _mensaje.value = MensajeUi(resultado.mensaje, true)
                false
            }
        }
    }

    fun eliminarCliente(cliente: Cliente) {
        when (val resultado = repositorio.eliminarCliente(cliente)) {
            is Resultado.Exito -> {
                refrescar()
                _resumenClientes.value = null
                _resumenPedidos.value = null
                if (_clienteSeleccionado.value == cliente) {
                    _clienteSeleccionado.value = repositorio.obtenerClientes().lastOrNull()
                }
                _mensaje.value = MensajeUi("Cliente ${cliente.nombre} eliminado.", false)
            }
            is Resultado.Error -> _mensaje.value = MensajeUi(resultado.mensaje, true)
        }
    }

    fun eliminarPedido(idPedido: Int) {
        when (val resultado = repositorio.eliminarPedido(idPedido)) {
            is Resultado.Exito -> {
                refrescar()
                _resumenClientes.value = null
                _resumenPedidos.value = null
                _mensaje.value = MensajeUi("Pedido #$idPedido eliminado.", false)
            }
            is Resultado.Error -> _mensaje.value = MensajeUi(resultado.mensaje, true)
        }
    }

    fun mostrarMensaje(texto: String, esError: Boolean = false) {
        _mensaje.value = MensajeUi(texto, esError)
    }
}
