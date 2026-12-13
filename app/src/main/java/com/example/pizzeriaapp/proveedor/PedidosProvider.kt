package com.example.pizzeriaapp.proveedor

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.example.pizzeriaapp.datos.Pedido
import com.example.pizzeriaapp.datos.RepositorioPizzeria
import com.example.pizzeriaapp.proveedor.PedidosContract.Col

/**
 * Content Provider de solo lectura que comparte los pedidos con otras aplicaciones
 * (por ejemplo, para exportarlos y gestionarlos fuera de la app).
 * El acceso externo exige el permiso [PedidosContract.PERMISO_LEER] (ver AndroidManifest).
 *
 *   content://com.example.pizzeriaapp.provider/pedidos       -> todos los pedidos
 *   content://com.example.pizzeriaapp.provider/pedidos/{id}  -> un pedido
 */
class PedidosProvider : ContentProvider() {

    private companion object {
        const val PEDIDOS = 1
        const val PEDIDO_ID = 2
    }

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(PedidosContract.AUTORIDAD, "pedidos", PEDIDOS)
        addURI(PedidosContract.AUTORIDAD, "pedidos/#", PEDIDO_ID)
    }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        PEDIDOS -> PedidosContract.TIPO_LISTA
        PEDIDO_ID -> PedidosContract.TIPO_ITEM
        else -> null
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val repositorio = RepositorioPizzeria.compartido
        repositorio.cargarDatosIniciales() // si el proceso arrancó solo por el provider

        var lista = repositorio.obtenerPedidos()
        when (matcher.match(uri)) {
            PEDIDOS -> Unit
            PEDIDO_ID -> {
                val id = ContentUris.parseId(uri).toInt()
                lista = lista.filter { it.idPedido == id }
            }
            else -> throw IllegalArgumentException("URI desconocida: $uri")
        }

        val columnas: Array<out String> = projection ?: Col.TODAS
        columnas.forEach { require(it in Col.TODAS) { "Columna desconocida: $it" } }

        val cursor = MatrixCursor(columnas)
        lista.forEach { pedido ->
            val fila = filaDe(pedido)
            cursor.addRow(Array(columnas.size) { fila[columnas[it]] })
        }
        cursor.setNotificationUri(context!!.contentResolver, uri)
        return cursor
    }

    private fun filaDe(p: Pedido): Map<String, Any?> = mapOf(
        Col.ID to p.idPedido,
        Col.CLIENTE to p.cliente.nombre,
        Col.CORREO to p.cliente.correo,
        Col.TELEFONO to p.cliente.telefono,
        Col.PRODUCTOS to p.productos.joinToString("; ") { "${it.producto.nombre} x${it.cantidad}" },
        Col.SUBTOTAL to p.calcularSubtotal(),
        Col.DESCUENTO to p.calcularDescuento(),
        Col.TOTAL to p.calcularTotal(),
        Col.ESTADO to p.estado.etiqueta,
        Col.FECHA to p.fecha.toString(),
        Col.REPARTIDOR to p.repartidor?.nombre
    )

    // Provider de solo lectura: los pedidos se crean y modifican solo desde la app.
    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("El provider es de solo lectura")

    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("El provider es de solo lectura")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("El provider es de solo lectura")
}
