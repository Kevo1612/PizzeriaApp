# PizzeriaApp

Aplicación Android para gestionar una pizzería: clientes, productos, pedidos y repartidores.
Desarrollada en **Kotlin** con **Jetpack Compose** y **Material 3** para el curso Desarrollo de Aplicaciones Móviles (PMY2201).

## Funcionalidades
- Registro de clientes y catálogo de productos.
- Formulario de pedido con validación en tiempo real.
- Lista de pedidos con estados (En preparación, Listo, En camino, Entregado, Cancelado): actualizar, cancelar y compartir.
- Seguimiento de repartidores.
- Notificaciones automáticas al cliente cuando el pedido va en camino y cuando llega.

## Componentes de Android (Semana 8)
| Componente | Clase | Uso |
|---|---|---|
| Activity | `MainActivity`, `PedidosActivity`, `NuevoPedidoActivity`, `RepartidoresActivity` | Pantallas, navegación con intents explícitos |
| Service | `SeguimientoPedidoService` | Notificaciones "en camino" y "llegó" en segundo plano |
| Content Provider | `PedidosProvider` | Comparte los pedidos (solo lectura) con el permiso `LEER_PEDIDOS` |
| Broadcast Receiver | `ConexionWifiReceiver` | Avisa y sincroniza al conectarse a Wi-Fi |
| Intents | Implícitos y filtro | Compartir pedido, llamar y enlace `pizzeria://pedido/{id}` |

## Estructura
```
app/          Activities, Service, Content Provider, Receiver y manifest
ui/           Pantallas Compose (pantallas, componentes, navegacion, animaciones, viewmodel)
datos/        Modelos y repositorio (lógica de negocio)
utilidades/   Validaciones, formateo y manejo de resultados
```

## Cómo ejecutarlo
1. Abrir la carpeta en Android Studio y esperar el *Gradle Sync*.
2. Ejecutar el módulo `app` en un emulador o dispositivo (minSdk 26).
3. En Android 13 o superior, aceptar el permiso de notificaciones.

## Cuentas de prueba

| Perfil | Usuario | Contraseña | Correo (para recuperar contraseña) |
|---|---|---|---|
| Personal de la pizzería | `admin` | `Admin123` | admin@pizzeria.cl |
| Cliente | `juan` | `Cliente123` | juan@gmail.com |

El personal gestiona clientes, pedidos y repartidores. El cliente solo ve sus pedidos y su historial.
En "¿Olvidaste tu contraseña?" el código aparece en pantalla como correo simulado.

## Pruebas
- Unitarias: `datos/src/test` (estados de pedido, repartidores y resúmenes).
- Enlace externo: `adb shell am start -a android.intent.action.VIEW -d "pizzeria://pedido/1"`
- Receiver: `adb shell am broadcast -a com.example.pizzeriaapp.ACTION_SINCRONIZAR_PEDIDOS -p com.example.pizzeriaapp`
