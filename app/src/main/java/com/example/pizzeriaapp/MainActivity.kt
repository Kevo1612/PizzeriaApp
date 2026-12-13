package com.example.pizzeriaapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.ui.navegacion.Pantalla
import com.example.pizzeriaapp.ui.navegacion.PizzeriaApp
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

class MainActivity : ComponentActivity() {

    // ViewModel del módulo ui: conecta la lógica Kotlin (módulo datos) con la pantalla.
    // Al vivir en el ViewModel, la pantalla actual y los datos sobreviven a la rotación.
    private val viewModel: PizzeriaViewModel by viewModels()

    // Semana 8: permiso para mostrar notificaciones (Android 13+)
    private val permisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* sin acción */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            PizzeriaAppTheme {
                // Barra superior con menú, animaciones Fade In/Out y notificaciones de progreso.
                // Semana 8: algunas opciones del menú se abren en su propia Activity.
                PizzeriaApp(viewModel = viewModel, onAbrirActividad = ::abrirActividad)
            }
        }
    }

    /** Intent explícito hacia otra Activity. Devuelve true si la pantalla se abrió aparte. */
    private fun abrirActividad(pantalla: Pantalla): Boolean {
        val destino = when (pantalla) {
            Pantalla.NUEVO_PEDIDO -> NuevoPedidoActivity::class.java
            Pantalla.PEDIDOS -> PedidosActivity::class.java
            Pantalla.REPARTIDORES -> RepartidoresActivity::class.java
            else -> return false
        }
        startActivity(Intent(this, destino))
        return true
    }
}
