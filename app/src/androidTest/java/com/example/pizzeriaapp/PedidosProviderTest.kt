package com.example.pizzeriaapp


import android.content.ContentUris
import android.content.ContentValues
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaapp.datos.EstadoPedido
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.proveedor.PedidosContract
import com.example.pizzeriaapp.utilidades.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/** Integración: repositorio -> Content Provider -> ContentResolver, en el emulador. */
@RunWith(AndroidJUnit4::class)
class PedidosProviderTest {

    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun providerEntregaLosPedidos() {
        val cursor = contexto.contentResolver.query(PedidosContract.URI_PEDIDOS, null, null, null, null)
        assertNotNull(cursor)
        cursor!!.use {
            assertTrue(it.count >= 2)
            assertTrue(it.columnNames.contains("cliente"))
        }
    }

    @Test
    fun providerIndicaSuTipoMime() {
        assertEquals(
            PedidosContract.TIPO_LISTA,
            contexto.contentResolver.getType(PedidosContract.URI_PEDIDOS)
        )
    }

    @Test
    fun providerEsDeSoloLectura() {
        try {
            contexto.contentResolver.insert(PedidosContract.URI_PEDIDOS, ContentValues())
            fail("Debía lanzar UnsupportedOperationException")
        } catch (e: UnsupportedOperationException) {
            // correcto
        }
    }

    @Test
    fun unCambioDeEstadoSeVeEnElProvider() {
        val repo = RepositorioPizzeria.compartido
        repo.cargarDatosIniciales()
        val creado = repo.crearPedido(repo.obtenerClientes().first(), repo.productos[1], 1)
        val id = (creado as Resultado.Exito).valor.idPedido

        repo.cambiarEstado(id, EstadoPedido.LISTO)

        val uri = ContentUris.withAppendedId(PedidosContract.URI_PEDIDOS, id.toLong())
        contexto.contentResolver.query(uri, null, null, null, null)!!.use {
            assertTrue(it.moveToFirst())
            assertEquals("Listo", it.getString(it.getColumnIndexOrThrow("estado")))
        }
    }
}