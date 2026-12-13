package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.utilidades.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la lógica de la Semana 8: estados de pedido, repartidores y avisos. */
class RepositorioPizzeriaTest {

    private fun repoConDatos() = RepositorioPizzeria().also { it.cargarDatosIniciales() }

    @Test
    fun flujoNormalDeEstados() {
        assertEquals(EstadoPedido.LISTO, EstadoPedido.EN_PREPARACION.siguiente())
        assertEquals(EstadoPedido.EN_CAMINO, EstadoPedido.LISTO.siguiente())
        assertEquals(EstadoPedido.ENTREGADO, EstadoPedido.EN_CAMINO.siguiente())
        assertEquals(null, EstadoPedido.ENTREGADO.siguiente())
        assertEquals(null, EstadoPedido.CANCELADO.siguiente())
        assertTrue(EstadoPedido.CANCELADO.esFinal)
    }

    @Test
    fun enCaminoAsignaRepartidorYEntregadoLoLibera() {
        val repo = repoConDatos()
        val id = repo.obtenerPedidos().first().idPedido

        assertTrue(repo.cambiarEstado(id, EstadoPedido.EN_CAMINO) is Resultado.Exito)
        assertNotNull(repo.obtenerPedido(id)?.repartidor)
        assertEquals(1, repo.obtenerRepartidores().count { !it.disponible })

        assertTrue(repo.cambiarEstado(id, EstadoPedido.ENTREGADO) is Resultado.Exito)
        assertEquals(0, repo.obtenerRepartidores().count { !it.disponible })
    }

    @Test
    fun cancelarLiberaRepartidorYNoSePuedeVolverAModificar() {
        val repo = repoConDatos()
        val id = repo.obtenerPedidos().first().idPedido
        repo.cambiarEstado(id, EstadoPedido.EN_CAMINO)

        assertTrue(repo.cambiarEstado(id, EstadoPedido.CANCELADO) is Resultado.Exito)
        assertTrue(repo.obtenerRepartidores().all { it.disponible })
        assertTrue(repo.cambiarEstado(id, EstadoPedido.EN_CAMINO) is Resultado.Error)
    }

    @Test
    fun sinRepartidoresDisponiblesDaError() {
        val repo = repoConDatos()
        val cliente = repo.obtenerClientes().first()
        // Hay 3 repartidores: se crean 4 pedidos y se envían todos
        val ids = (1..4).map {
            (repo.crearPedido(cliente, repo.productos[1], 1) as Resultado.Exito<Pedido>).valor.idPedido
        }
        val resultados = ids.map { repo.cambiarEstado(it, EstadoPedido.EN_CAMINO) }
        assertEquals(3, resultados.count { it is Resultado.Exito })
        assertEquals(1, resultados.count { it is Resultado.Error })
    }

    @Test
    fun pedidoInexistenteDaError() {
        assertTrue(repoConDatos().cambiarEstado(999, EstadoPedido.LISTO) is Resultado.Error)
    }

    @Test
    fun losPedidosCancelados_noCuentanEnElResumen() {
        val repo = repoConDatos()
        val antes = repo.resumenPedidos()
        val id = repo.obtenerPedidos().first().idPedido
        repo.cambiarEstado(id, EstadoPedido.CANCELADO)
        val despues = repo.resumenPedidos()
        assertEquals(antes.totalPedidos - 1, despues.totalPedidos)
        assertTrue(despues.totalVendido < antes.totalVendido)
    }

    @Test
    fun obtenerPedidosEntregaCopias() {
        val repo = repoConDatos()
        val a = repo.obtenerPedidos().first()
        val b = repo.obtenerPedidos().first()
        assertNotSame(a, b)
        repo.cambiarEstado(a.idPedido, EstadoPedido.LISTO)
        assertEquals(EstadoPedido.EN_PREPARACION, a.estado) // la copia anterior no cambia
        assertEquals(EstadoPedido.LISTO, repo.obtenerPedido(a.idPedido)?.estado)
    }

    @Test
    fun losOyentesRecibenAvisoDeCambios() {
        val repo = repoConDatos()
        var avisos = 0
        val oyente: () -> Unit = { avisos++ }
        repo.agregarOyente(oyente)

        repo.cambiarEstado(repo.obtenerPedidos().first().idPedido, EstadoPedido.LISTO)
        assertEquals(1, avisos)

        repo.quitarOyente(oyente)
        repo.cambiarEstado(repo.obtenerPedidos().first().idPedido, EstadoPedido.EN_CAMINO)
        assertEquals(1, avisos)
        assertTrue(repo.datosCargados)
    }
}
