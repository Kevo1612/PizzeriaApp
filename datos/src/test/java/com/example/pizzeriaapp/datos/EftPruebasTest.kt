package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de la EFT: autenticación, gestión de clientes y pedidos, historial,
 * recordatorios automáticos y organización (filtros y orden) de las listas.
 */
class EftPruebasTest {

    private var ahoraSimulado = 1_000L
    private fun auth() = ServicioAutenticacion { ahoraSimulado }

    private fun repoConDatos() = RepositorioPizzeria().also { it.cargarDatosIniciales() }

    // ---------------------------------------------------------------- autenticación

    @Test
    fun loginCorrecto_devuelveSesionConRol() {
        val auth = auth()
        val resultado = auth.iniciarSesion("admin", "Admin123")
        assertTrue(resultado is Resultado.Exito)
        assertEquals(Rol.ADMINISTRADOR, auth.sesionActual?.rol)
        assertTrue(auth.sesionActual?.esPersonal == true)
    }

    @Test
    fun loginAceptaElCorreoYNoDistingueMayusculasEnElUsuario() {
        val auth = auth()
        assertTrue(auth.iniciarSesion("JUAN@gmail.com", "Cliente123") is Resultado.Exito)
        assertEquals(Rol.CLIENTE, auth.sesionActual?.rol)
    }

    @Test
    fun loginConClaveIncorrecta_daErrorYNoAbreSesion() {
        val auth = auth()
        val resultado = auth.iniciarSesion("admin", "mala")
        assertTrue(resultado is Resultado.Error)
        assertNull(auth.sesionActual)
    }

    @Test
    fun loginConCamposVacios_daError() {
        val auth = auth()
        assertTrue(auth.iniciarSesion("", "x") is Resultado.Error)
        assertTrue(auth.iniciarSesion("admin", "") is Resultado.Error)
    }

    @Test
    fun tresIntentosFallidosBloqueanYLuegoSeDesbloquea() {
        val auth = auth()
        repeat(2) { assertTrue(auth.iniciarSesion("admin", "mala") is Resultado.Error) }
        val tercero = auth.iniciarSesion("admin", "mala")
        assertTrue(tercero is Resultado.Error)

        // Aunque la clave sea correcta, sigue bloqueado
        assertTrue(auth.iniciarSesion("admin", "Admin123") is Resultado.Error)
        assertNull(auth.sesionActual)

        // Pasado el tiempo de bloqueo vuelve a funcionar
        ahoraSimulado += ServicioAutenticacion.BLOQUEO_MS + 1
        assertTrue(auth.iniciarSesion("admin", "Admin123") is Resultado.Exito)
    }

    @Test
    fun cerrarSesion_dejaSinUsuario() {
        val auth = auth()
        auth.iniciarSesion("admin", "Admin123")
        auth.cerrarSesion()
        assertNull(auth.sesionActual)
    }

    // ---------------------------------------------------------------- recuperación de contraseña

    @Test
    fun recuperarContrasena_flujoCompleto() {
        val auth = auth()
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito<String>).valor
        assertEquals(6, codigo.length)

        val cambio = auth.restablecerClave("admin@pizzeria.cl", codigo, "Nueva2026", "Nueva2026")
        assertTrue(cambio is Resultado.Exito)

        assertTrue(auth.iniciarSesion("admin", "Admin123") is Resultado.Error)
        assertTrue(auth.iniciarSesion("admin", "Nueva2026") is Resultado.Exito)
    }

    @Test
    fun recuperarContrasena_correoInexistente() {
        assertTrue(auth().solicitarCodigo("nadie@correo.com") is Resultado.Error)
    }

    @Test
    fun recuperarContrasena_codigoIncorrectoYSeInvalidaTrasVariosErrores() {
        val auth = auth()
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito<String>).valor
        val equivocado = if (codigo == "000000") "111111" else "000000"

        repeat(ServicioAutenticacion.MAX_ERRORES_CODIGO) {
            assertTrue(auth.restablecerClave("admin@pizzeria.cl", equivocado, "Nueva2026", "Nueva2026") is Resultado.Error)
        }
        // El código ya no sirve ni siquiera si ahora se escribe bien
        assertTrue(auth.restablecerClave("admin@pizzeria.cl", codigo, "Nueva2026", "Nueva2026") is Resultado.Error)
    }

    @Test
    fun recuperarContrasena_codigoVencido() {
        val auth = auth()
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito<String>).valor
        ahoraSimulado += ServicioAutenticacion.VIGENCIA_CODIGO_MS + 1
        assertTrue(auth.restablecerClave("admin@pizzeria.cl", codigo, "Nueva2026", "Nueva2026") is Resultado.Error)
    }

    @Test
    fun recuperarContrasena_claveDebilOConfirmacionDistinta() {
        val auth = auth()
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito<String>).valor
        assertTrue(auth.restablecerClave("admin@pizzeria.cl", codigo, "abc", "abc") is Resultado.Error)
        assertTrue(auth.restablecerClave("admin@pizzeria.cl", codigo, "Nueva2026", "Otra2026") is Resultado.Error)
        // Tras esos errores el código sigue siendo válido
        assertTrue(auth.restablecerClave("admin@pizzeria.cl", codigo, "Nueva2026", "Nueva2026") is Resultado.Exito)
    }

    @Test
    fun reglasDeContrasenaNueva() {
        assertNotNull(ServicioAutenticacion.errorClaveNueva("corta1"))
        assertNotNull(ServicioAutenticacion.errorClaveNueva("sinnumeros"))
        assertNotNull(ServicioAutenticacion.errorClaveNueva("12345678"))
        assertNotNull(ServicioAutenticacion.errorClaveNueva("con espacio1"))
        assertNull(ServicioAutenticacion.errorClaveNueva("Valida2026"))
    }

    // ---------------------------------------------------------------- clientes

    @Test
    fun actualizarCliente_cambiaSusDatosYLosDeSusPedidos() {
        val repo = repoConDatos()
        val juan = repo.obtenerClientes().first()

        val resultado = repo.actualizarCliente(juan, "Juan Pérez", "juan@gmail.com", "+56912345678", "Calle Nueva 99")
        assertTrue(resultado is Resultado.Exito)

        assertEquals("Juan Pérez", repo.obtenerClientes().first().nombre)
        val pedidosDeJuan = repo.obtenerPedidos().filter { it.cliente.correo == "juan@gmail.com" }
        assertEquals(2, pedidosDeJuan.size)
        assertTrue(pedidosDeJuan.all { it.cliente.nombre == "Juan Pérez" && it.cliente.direccion == "Calle Nueva 99" })
    }

    @Test
    fun actualizarCliente_noPermiteDuplicarOtroCliente() {
        val repo = repoConDatos()
        val ana = repo.obtenerClientes()[1]
        val resultado = repo.actualizarCliente(ana, "Juan Perez", "juan@gmail.com", "+56955556666", "X")
        assertTrue(resultado is Resultado.Error)
    }

    @Test
    fun actualizarCliente_rechazaDatosInvalidos() {
        val repo = repoConDatos()
        val juan = repo.obtenerClientes().first()
        assertTrue(repo.actualizarCliente(juan, "", "juan@gmail.com", "+56912345678", "X") is Resultado.Error)
        assertTrue(repo.actualizarCliente(juan, "Juan", "correo-malo", "+56912345678", "X") is Resultado.Error)
    }

    @Test
    fun eliminarCliente_conPedidosEnCursoFalla() {
        val repo = repoConDatos()
        val juan = repo.obtenerClientes().first()
        assertTrue(repo.eliminarCliente(juan) is Resultado.Error)
        assertEquals(2, repo.obtenerClientes().size)
    }

    @Test
    fun eliminarCliente_sinPedidosFuncionaYPuedeVolverARegistrarse() {
        val repo = repoConDatos()
        val ana = repo.obtenerClientes()[1]
        assertTrue(repo.eliminarCliente(ana) is Resultado.Exito)
        assertEquals(1, repo.obtenerClientes().size)
        assertTrue(repo.registrarCliente("Ana Soto", "ana@gmail.com", "+56955556666") is Resultado.Exito)
    }

    @Test
    fun eliminarCliente_conPedidosTerminadosConservaElHistorial() {
        val repo = repoConDatos()
        val juan = repo.obtenerClientes().first()
        repo.obtenerPedidos().forEach { repo.cambiarEstado(it.idPedido, EstadoPedido.CANCELADO) }

        assertTrue(repo.eliminarCliente(juan) is Resultado.Exito)
        assertEquals(2, repo.obtenerPedidos().size)
    }

    // ---------------------------------------------------------------- pedidos

    @Test
    fun eliminarPedido_liberaAlRepartidorYDejaDeExistir() {
        val repo = repoConDatos()
        val id = repo.obtenerPedidos().first().idPedido
        repo.cambiarEstado(id, EstadoPedido.EN_CAMINO)
        assertEquals(1, repo.obtenerRepartidores().count { !it.disponible })

        assertTrue(repo.eliminarPedido(id) is Resultado.Exito)
        assertNull(repo.obtenerPedido(id))
        assertTrue(repo.obtenerRepartidores().all { it.disponible })
        assertTrue(repo.eliminarPedido(id) is Resultado.Error)
    }

    @Test
    fun eliminarPedidoEntregado_noLiberaAUnRepartidorQueYaSeReasigno() {
        val repo = repoConDatos()
        val (primero, segundo) = repo.obtenerPedidos().map { it.idPedido }
        repo.cambiarEstado(primero, EstadoPedido.EN_CAMINO)
        repo.cambiarEstado(primero, EstadoPedido.ENTREGADO)
        // El mismo repartidor queda libre y se asigna al segundo pedido
        repo.cambiarEstado(segundo, EstadoPedido.EN_CAMINO)

        repo.eliminarPedido(primero)
        assertEquals(1, repo.obtenerRepartidores().count { !it.disponible })
    }

    // ---------------------------------------------------------------- historial

    @Test
    fun historial_registraCreacionCambiosCancelacionYEliminacion() {
        val repo = repoConDatos()
        val id = repo.obtenerPedidos().first().idPedido

        repo.cambiarEstado(id, EstadoPedido.LISTO)
        repo.cambiarEstado(id, EstadoPedido.CANCELADO)
        repo.eliminarPedido(id)

        val tipos = repo.obtenerHistorial().map { it.tipo }
        assertTrue(TipoEvento.CREADO in tipos)
        assertTrue(TipoEvento.ESTADO in tipos)
        assertTrue(TipoEvento.CANCELADO in tipos)
        assertTrue(TipoEvento.ELIMINADO in tipos)
        assertTrue(TipoEvento.CLIENTE in tipos)
    }

    @Test
    fun historial_seFiltraPorTipoClienteYNumeroDePedido() {
        val repo = repoConDatos()
        val id = repo.obtenerPedidos().first().idPedido
        repo.cambiarEstado(id, EstadoPedido.LISTO)
        val eventos = repo.obtenerHistorial()

        val soloEstados = eventos.filtrarHistorial(tipo = TipoEvento.ESTADO)
        assertEquals(1, soloEstados.size)
        assertTrue(soloEstados.first().detalle.contains("→"))

        assertTrue(eventos.filtrarHistorial(texto = "ana").all { it.cliente.lowercase().contains("ana") })
        assertTrue(eventos.filtrarHistorial(texto = "#$id").all { it.idPedido == id })
        // Lo más nuevo aparece primero
        val ids = eventos.filtrarHistorial().map { it.id }
        assertEquals(ids.sortedDescending(), ids)
    }

    // ---------------------------------------------------------------- recordatorios

    @Test
    fun recordatorios_avisanSoloUnaVezLosPedidosDetenidos() {
        val repo = repoConDatos()
        val ahora = System.currentTimeMillis()
        val umbral = 60_000L

        // Recién creados: todavía no corresponde avisar
        assertTrue(repo.pedidosParaRecordar(ahora, umbral).isEmpty())

        // Pasado el tiempo se avisa de los dos pedidos pendientes
        val tarde = ahora + 2 * umbral
        assertEquals(2, repo.pedidosParaRecordar(tarde, umbral).size)

        // No se repite el aviso
        assertTrue(repo.pedidosParaRecordar(tarde + umbral, umbral).isEmpty())
        assertTrue(repo.obtenerHistorial().any { it.tipo == TipoEvento.RECORDATORIO })
    }

    @Test
    fun recordatorios_unCambioDeEstadoReiniciaLaEspera_yIgnoraPedidosEnCamino() {
        val repo = repoConDatos()
        val (primero, segundo) = repo.obtenerPedidos().map { it.idPedido }
        val umbral = 60_000L
        val tarde = System.currentTimeMillis() + 2 * umbral

        repo.pedidosParaRecordar(tarde, umbral) // ya avisó de ambos

        repo.cambiarEstado(primero, EstadoPedido.LISTO)   // vuelve a quedar pendiente
        repo.cambiarEstado(segundo, EstadoPedido.LISTO)
        repo.cambiarEstado(segundo, EstadoPedido.EN_CAMINO) // en camino ya no se recuerda

        val avisados = repo.pedidosParaRecordar(tarde + 5 * umbral, umbral).map { it.idPedido }
        assertEquals(listOf(primero), avisados)
    }

    // ---------------------------------------------------------------- filtros y ordenamiento

    private fun repoConVariosPedidos(): RepositorioPizzeria {
        val repo = repoConDatos()
        val ana = repo.obtenerClientes()[1]
        repo.crearPedido(ana, repo.productos[4], 3) // Coca-Cola (bebida) -> pedido #3
        repo.crearPedido(ana, repo.productos[1], 1) // Margarita -> pedido #4
        repo.cambiarEstado(4, EstadoPedido.CANCELADO)
        return repo
    }

    @Test
    fun organizarPedidos_filtraPorEstadoCategoriaYTexto() {
        val pedidos = repoConVariosPedidos().obtenerPedidos()

        assertEquals(listOf(4), pedidos.organizarPedidos(estado = EstadoPedido.CANCELADO).map { it.idPedido })
        assertEquals(listOf(3), pedidos.organizarPedidos(categoria = CategoriaProducto.BEBIDA).map { it.idPedido })
        assertEquals(setOf(3, 4), pedidos.organizarPedidos(texto = "ana").map { it.idPedido }.toSet())
        assertEquals(listOf(2), pedidos.organizarPedidos(texto = "combo").map { it.idPedido })
        assertEquals(listOf(1), pedidos.organizarPedidos(texto = "#1").map { it.idPedido })
        assertTrue(pedidos.organizarPedidos(texto = "zzz").isEmpty())
    }

    @Test
    fun organizarPedidos_ordenaPorFechaMontoYCliente() {
        val pedidos = repoConVariosPedidos().obtenerPedidos()

        assertEquals(listOf(4, 3, 2, 1), pedidos.organizarPedidos(orden = OrdenPedido.RECIENTES).map { it.idPedido })
        assertEquals(listOf(1, 2, 3, 4), pedidos.organizarPedidos(orden = OrdenPedido.ANTIGUOS).map { it.idPedido })

        val mayor = pedidos.organizarPedidos(orden = OrdenPedido.MONTO_MAYOR).map { it.calcularTotal() }
        assertEquals(mayor.sortedDescending(), mayor)
        val menor = pedidos.organizarPedidos(orden = OrdenPedido.MONTO_MENOR).map { it.calcularTotal() }
        assertEquals(menor.sortedBy { it }, menor)

        val porCliente = pedidos.organizarPedidos(orden = OrdenPedido.CLIENTE).map { it.cliente.nombre }
        assertEquals("Ana Soto", porCliente.first())
    }

    @Test
    fun organizarClientes_buscaYOrdena() {
        val clientes = repoConDatos().obtenerClientes()

        assertEquals(listOf("Ana Soto", "Juan Perez"), clientes.organizarClientes().map { it.nombre })
        assertEquals(
            listOf("Juan Perez", "Ana Soto"),
            clientes.organizarClientes(orden = OrdenCliente.NOMBRE_ZA).map { it.nombre }
        )
        assertEquals(listOf("Ana Soto"), clientes.organizarClientes(texto = "ana@").map { it.nombre })
        assertFalse(clientes.organizarClientes(texto = "sur").isEmpty()) // dirección "Calle Sur 45"
    }
}
