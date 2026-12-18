package com.example.pizzeriaapp.ui.navegacion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.componentes.MensajeFlotante
import com.example.pizzeriaapp.ui.componentes.NotificacionProgreso
import com.example.pizzeriaapp.datos.Sesion
import com.example.pizzeriaapp.ui.pantallas.PantallaClientes
import com.example.pizzeriaapp.ui.pantallas.PantallaHistorial
import com.example.pizzeriaapp.ui.pantallas.PantallaInicio
import com.example.pizzeriaapp.ui.pantallas.PantallaLogin
import com.example.pizzeriaapp.ui.pantallas.PantallaNuevoPedido
import com.example.pizzeriaapp.ui.pantallas.PantallaPedidos
import com.example.pizzeriaapp.ui.pantallas.PantallaProductos
import com.example.pizzeriaapp.ui.pantallas.PantallaRepartidores

/**
 * Raíz de la interfaz (Semana 6):
 *  - Barra superior con un DropdownMenu para navegar entre pantallas.
 *  - Fade In al abrir la app y Fade In/Out al cambiar de pantalla (AnimatedVisibility).
 *  - Notificación de progreso mientras se cargan datos desde el módulo de datos.
 *
 * Semana 8: [onAbrirActividad] permite que la app abra algunas opciones del menú en su
 * propia Activity (intent explícito). Si devuelve true, la navegación interna se omite.
 */
@Composable
fun PizzeriaApp(
    viewModel: PizzeriaViewModel,
    onAbrirActividad: (Pantalla) -> Boolean = { false }
) {
    // EFT: sin sesión iniciada se muestra el acceso; al ingresar o salir hay un Fade entre ambos
    val sesion by viewModel.sesion.observeAsState()
    Crossfade(
        targetState = sesion != null,
        animationSpec = tween(Animaciones.FADE_IN_PANTALLA),
        label = "sesion"
    ) { conSesion ->
        if (conSesion) {
            PizzeriaPrincipal(viewModel, onAbrirActividad, sesion)
        } else {
            PantallaLogin(viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PizzeriaPrincipal(
    viewModel: PizzeriaViewModel,
    onAbrirActividad: (Pantalla) -> Boolean,
    sesion: Sesion?
) {
    val navegar: (Pantalla) -> Unit = { destino ->
        if (!onAbrirActividad(destino)) viewModel.navegarA(destino)
    }
    val pantallaActual by viewModel.pantallaActual.observeAsState(Pantalla.INICIO)
    val carga by viewModel.carga.observeAsState()
    val mensaje by viewModel.mensaje.observeAsState()

    // El botón "atrás" del teléfono vuelve al inicio en vez de cerrar la app
    BackHandler(enabled = pantallaActual != Pantalla.INICIO) {
        viewModel.navegarA(Pantalla.INICIO)
    }

    // Fade In al iniciar: el estado parte en false y su objetivo es true,
    // así AnimatedVisibility anima la entrada en la primera composición.
    val entradaInicial = remember { MutableTransitionState(false).apply { targetState = true } }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(pantallaActual.titulo, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    if (pantallaActual != Pantalla.INICIO) {
                        IconButton(onClick = { viewModel.navegarA(Pantalla.INICIO) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver al inicio"
                            )
                        }
                    }
                },
                actions = {
                    MenuPrincipal(
                        pantallaActual = pantallaActual,
                        sesion = sesion,
                        habilitado = carga == null,
                        onNavegar = navegar,
                        onRecargar = viewModel::recargarDatos,
                        onCerrarSesion = viewModel::cerrarSesion
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(
                visibleState = entradaInicial,
                enter = fadeIn(animationSpec = tween(Animaciones.FADE_IN_INICIAL))
            ) {
                ContenedorPantallas(
                    pantallaActual = pantallaActual,
                    sesion = sesion,
                    viewModel = viewModel,
                    onNavegar = navegar
                )
            }

            // Mensajes de éxito/error con Fade In/Out
            MensajeFlotante(
                mensaje = mensaje,
                onOcultar = viewModel::limpiarMensaje,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Notificación de progreso sobre el contenido
            NotificacionProgreso(estado = carga)
        }
    }
}

/**
 * Cada pantalla vive dentro de su propio AnimatedVisibility:
 * la pantalla que sale hace Fade Out y la que entra hace Fade In
 * (con un pequeño retraso para que la salida se note antes).
 */
@Composable
private fun ContenedorPantallas(
    pantallaActual: Pantalla,
    sesion: Sesion?,
    viewModel: PizzeriaViewModel,
    onNavegar: (Pantalla) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Solo se preparan las pantallas que el perfil puede usar
        Pantalla.entries.filter { it.permitidaPara(sesion) }.forEach { pantalla ->
            AnimatedVisibility(
                visible = pantallaActual == pantalla,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = Animaciones.FADE_IN_PANTALLA,
                        delayMillis = Animaciones.FADE_OUT_PANTALLA
                    )
                ),
                exit = fadeOut(animationSpec = tween(Animaciones.FADE_OUT_PANTALLA))
            ) {
                when (pantalla) {
                    Pantalla.INICIO -> PantallaInicio(viewModel, onNavegar)
                    Pantalla.CLIENTES -> PantallaClientes(viewModel)
                    Pantalla.PRODUCTOS -> PantallaProductos(viewModel)
                    // Estas tres normalmente se abren en su propia Activity; aquí quedan de respaldo
                    Pantalla.NUEVO_PEDIDO -> PantallaNuevoPedido(viewModel, onPedidoCreado = {
                        viewModel.navegarA(Pantalla.PEDIDOS)
                    })
                    Pantalla.PEDIDOS -> PantallaPedidos(viewModel)
                    Pantalla.REPARTIDORES -> PantallaRepartidores(viewModel)
                    Pantalla.HISTORIAL -> PantallaHistorial(viewModel)
                }
            }
        }
    }
}

/**
 * Menú desplegable (DropdownMenu) accesible desde el botón de la barra superior.
 * Muestra cada funcionalidad con su ícono y marca la pantalla actual.
 */
@Composable
private fun MenuPrincipal(
    pantallaActual: Pantalla,
    sesion: Sesion?,
    habilitado: Boolean,
    onNavegar: (Pantalla) -> Unit,
    onRecargar: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    var expandido by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expandido = true }) {
            Icon(Icons.Filled.Menu, contentDescription = "Abrir menú")
        }

        DropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            // Quién tiene la sesión iniciada
            sesion?.let {
                DropdownMenuItem(
                    text = { Text("${it.nombre} (${it.rol.etiqueta})", fontWeight = FontWeight.SemiBold) },
                    onClick = {},
                    enabled = false
                )
                HorizontalDivider()
            }

            Pantalla.entries.filter { it.permitidaPara(sesion) }.forEach { pantalla ->
                val esActual = pantalla == pantallaActual
                DropdownMenuItem(
                    text = {
                        Text(
                            pantalla.opcionMenu,
                            fontWeight = if (esActual) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = { Icon(pantalla.icono, contentDescription = null) },
                    trailingIcon = {
                        if (esActual) {
                            Icon(Icons.Filled.Check, contentDescription = "Pantalla actual")
                        }
                    },
                    onClick = {
                        expandido = false
                        onNavegar(pantalla)
                    }
                )
            }

            HorizontalDivider()

            DropdownMenuItem(
                text = { Text("Recargar datos") },
                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                enabled = habilitado,
                onClick = {
                    expandido = false
                    onRecargar()
                }
            )

            DropdownMenuItem(
                text = { Text("Cerrar sesión") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                onClick = {
                    expandido = false
                    onCerrarSesion()
                }
            )
        }
    }
}
