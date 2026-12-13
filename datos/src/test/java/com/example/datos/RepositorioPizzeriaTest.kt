package com.example.datos

import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.utilidades.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas unitarias de los resúmenes que la app muestra mientras
 * aparece el indicador de progreso ("Generando resumen...").
 */
class RepositorioPizzeriaTest {

    private lateinit var repo: RepositorioPizzeria

    @Before
    fun setUp() {
        repo = RepositorioPizzeria()
        repo.cargarDatosIniciales()
    }

    @Test
    fun cargaInicial_creaDosClientesYDosPedidos() {
        assertEquals(2, repo.obtenerClientes().size)
        assertEquals(2, repo.obtenerPedidos().size)
    }

    @Test
    fun cargaInicial_noDuplicaDatosSiSeLlamaDosVeces() {
        repo.cargarDatosIniciales()
        assertEquals(2, repo.obtenerClientes().size)
    }

    @Test
    fun resumenClientes_cuentaClientesConPedidos() {
        val resumen = repo.resumenClientes()
        assertEquals(2, resumen.totalClientes)
        assertEquals(1, resumen.clientesConPedidos)
        assertEquals("Juan Perez", resumen.mejorCliente?.nombre)
    }

    @Test
    fun resumenPedidos_calculaTotalesYProductoMasVendido() {
        val resumen = repo.resumenPedidos()
        // Pepperoni x2 = 17.980 + Combo Familiar 15.990 con 20% de promoción = 12.792
        assertEquals(2, resumen.totalPedidos)
        assertEquals(30772.0, resumen.totalVendido, 0.01)
        assertEquals(3198.0, resumen.totalDescuentos, 0.01)
        assertEquals("Pepperoni", resumen.productoMasVendido)
        assertEquals(15386.0, resumen.ticketPromedio, 0.01)
    }

    @Test
    fun resumenPedidos_sinPedidos_devuelveCeros() {
        val vacio = RepositorioPizzeria().resumenPedidos()
        assertEquals(0, vacio.totalPedidos)
        assertEquals(0.0, vacio.ticketPromedio, 0.0)
        assertNull(vacio.productoMasVendido)
    }

    @Test
    fun registrarCliente_duplicado_devuelveError() {
        val resultado = repo.registrarCliente("Juan Perez", "juan@gmail.com", "+56912345678")
        assertTrue(resultado is Resultado.Error)
    }
}
