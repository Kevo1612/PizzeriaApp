package com.example.pizzeriaapp.ui.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.pizzeriaapp.datos.Sesion

/**
 * Pantallas de la aplicación. Cada una tiene el título de la barra superior,
 * el texto de su opción en el menú desplegable y un ícono representativo.
 */
enum class Pantalla(
    val titulo: String,
    val opcionMenu: String,
    val descripcion: String,
    val icono: ImageVector
) {
    INICIO(
        titulo = "Pizzería",
        opcionMenu = "Inicio",
        descripcion = "Resumen general",
        icono = Icons.Filled.Home
    ),
    CLIENTES(
        titulo = "Clientes",
        opcionMenu = "Gestión de clientes",
        descripcion = "Registrar y listar clientes",
        icono = Icons.Filled.People
    ),
    PRODUCTOS(
        titulo = "Productos",
        opcionMenu = "Productos y nuevo pedido",
        descripcion = "Catálogo y registro de pedidos",
        icono = Icons.Filled.LocalPizza
    ),
    // Semana 8: estas tres opciones se abren en su propia Activity (ver MainActivity)
    NUEVO_PEDIDO(
        titulo = "Nuevo pedido",
        opcionMenu = "Formulario de pedido",
        descripcion = "Registrar un pedido con validación",
        icono = Icons.Filled.AddShoppingCart
    ),
    PEDIDOS(
        titulo = "Pedidos",
        opcionMenu = "Pedidos realizados",
        descripcion = "Listado, estados y resumen de ventas",
        icono = Icons.Filled.Receipt
    ),
    REPARTIDORES(
        titulo = "Repartidores",
        opcionMenu = "Repartidores",
        descripcion = "Seguimiento de entregas",
        icono = Icons.Filled.LocalShipping
    ),
    // EFT: registro de actividades (quién hizo qué y cuándo)
    HISTORIAL(
        titulo = "Historial",
        opcionMenu = "Historial de actividades",
        descripcion = "Registro de pedidos, estados y recordatorios",
        icono = Icons.Filled.History
    )
}

/**
 * EFT: qué pantallas puede usar cada perfil. El personal usa todas; un cliente solo
 * consulta el inicio, sus pedidos y su historial.
 */
fun Pantalla.permitidaPara(sesion: Sesion?): Boolean = when {
    sesion == null -> false
    sesion.esPersonal -> true
    else -> this == Pantalla.INICIO || this == Pantalla.PEDIDOS || this == Pantalla.HISTORIAL
}
