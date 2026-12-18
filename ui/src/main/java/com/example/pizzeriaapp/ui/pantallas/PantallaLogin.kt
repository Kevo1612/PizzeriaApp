package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.datos.ServicioAutenticacion
import com.example.pizzeriaapp.ui.animaciones.Animaciones
import com.example.pizzeriaapp.ui.componentes.Titulo
import com.example.pizzeriaapp.ui.componentes.contenidoResponsivo
import com.example.pizzeriaapp.ui.viewmodel.PizzeriaViewModel
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.Validaciones
import com.example.ui.R

/** Pasos de la pantalla de acceso. */
enum class ModoAcceso { INGRESO, SOLICITAR_CODIGO, NUEVA_CLAVE }

/**
 * EFT – Paso 1: inicio de sesión y recuperación de contraseña.
 * Cambiar de formulario hace un Fade (Crossfade) entre uno y otro.
 */
@Composable
fun PantallaLogin(viewModel: PizzeriaViewModel) {
    var modo by rememberSaveable { mutableStateOf(ModoAcceso.INGRESO) }
    var correoRecuperacion by rememberSaveable { mutableStateOf("") }
    var codigoSimulado by rememberSaveable { mutableStateOf("") }
    var aviso by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .contenidoResponsivo()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logotipo de la pizzería",
                modifier = Modifier.size(110.dp)
            )
            Text(
                text = "Pizzería",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Crossfade(
                targetState = modo,
                animationSpec = tween(Animaciones.FADE_IN_PANTALLA),
                label = "acceso"
            ) { actual ->
                when (actual) {
                    ModoAcceso.INGRESO -> FormularioIngreso(
                        aviso = aviso,
                        onIngresar = { usuario, clave -> viewModel.iniciarSesion(usuario, clave) },
                        onOlvido = {
                            aviso = null
                            modo = ModoAcceso.SOLICITAR_CODIGO
                        }
                    )

                    ModoAcceso.SOLICITAR_CODIGO -> FormularioSolicitud(
                        correoInicial = correoRecuperacion,
                        onSolicitar = { correo ->
                            when (val resultado = viewModel.solicitarCodigo(correo)) {
                                is Resultado.Exito -> {
                                    correoRecuperacion = correo.trim()
                                    codigoSimulado = resultado.valor
                                    modo = ModoAcceso.NUEVA_CLAVE
                                    null
                                }
                                is Resultado.Error -> resultado.mensaje
                            }
                        },
                        onVolver = { modo = ModoAcceso.INGRESO }
                    )

                    ModoAcceso.NUEVA_CLAVE -> FormularioNuevaClave(
                        correo = correoRecuperacion,
                        codigoSimulado = codigoSimulado,
                        onCambiar = { codigo, nueva, confirmacion ->
                            when (val resultado =
                                viewModel.restablecerClave(correoRecuperacion, codigo, nueva, confirmacion)) {
                                is Resultado.Exito -> {
                                    aviso = "Contraseña actualizada. Ya puedes iniciar sesión."
                                    modo = ModoAcceso.INGRESO
                                    null
                                }
                                is Resultado.Error -> resultado.mensaje
                            }
                        },
                        onReenviar = {
                            when (val resultado = viewModel.solicitarCodigo(correoRecuperacion)) {
                                is Resultado.Exito -> {
                                    codigoSimulado = resultado.valor
                                    null
                                }
                                is Resultado.Error -> resultado.mensaje
                            }
                        },
                        onVolver = { modo = ModoAcceso.INGRESO }
                    )
                }
            }
        }
    }
}

@Composable
private fun CampoClave(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    error: String? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun FormularioIngreso(
    aviso: String?,
    onIngresar: (String, String) -> String?,
    onOlvido: () -> Unit
) {
    var usuario by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Titulo("Iniciar sesión")

                aviso?.let {
                    Text(it, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                }

                OutlinedTextField(
                    value = usuario,
                    onValueChange = {
                        usuario = it
                        error = null
                    },
                    label = { Text("Usuario o correo") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                CampoClave(
                    valor = clave,
                    onCambio = {
                        clave = it
                        error = null
                    },
                    etiqueta = "Contraseña",
                    error = error
                )

                Button(
                    onClick = { error = onIngresar(usuario, clave) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Ingresar") }

                TextButton(onClick = onOlvido, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("¿Olvidaste tu contraseña?")
                }
            }
        }

        // Ayuda para la evaluación: cuentas de ejemplo
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Cuentas de prueba", fontWeight = FontWeight.Bold)
                Text("Personal: admin / Admin123", style = MaterialTheme.typography.bodyMedium)
                Text("Cliente: juan / Cliente123", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun FormularioSolicitud(
    correoInicial: String,
    onSolicitar: (String) -> String?,
    onVolver: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf(correoInicial) }
    var error by remember { mutableStateOf<String?>(null) }
    val errorFormato = if (correo.isNotEmpty()) Validaciones.mensajeErrorCorreo(correo) else null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Titulo("Recuperar contraseña")
            Text(
                "Escribe el correo de tu cuenta. Te enviaremos un código de 6 dígitos.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = correo,
                onValueChange = {
                    correo = it
                    error = null
                },
                label = { Text("Correo") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = (error ?: errorFormato) != null,
                supportingText = { (error ?: errorFormato)?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { error = onSolicitar(correo) },
                enabled = errorFormato == null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enviar código") }
            TextButton(onClick = onVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Volver a iniciar sesión")
            }
        }
    }
}

@Composable
private fun FormularioNuevaClave(
    correo: String,
    codigoSimulado: String,
    onCambiar: (codigo: String, nueva: String, confirmacion: String) -> String?,
    onReenviar: () -> String?,
    onVolver: () -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val errorNueva = if (nueva.isNotEmpty()) ServicioAutenticacion.errorClaveNueva(nueva) else null
    val errorConfirmacion =
        if (confirmacion.isNotEmpty() && confirmacion != nueva) "Las contraseñas no coinciden." else null

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // La app no envía correos de verdad: el "correo" se muestra aquí
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Correo simulado para $correo", fontWeight = FontWeight.Bold)
                Text(
                    "Tu código de recuperación es $codigoSimulado (vale por 10 minutos).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Titulo("Nueva contraseña")

                OutlinedTextField(
                    value = codigo,
                    onValueChange = {
                        codigo = it.filter(Char::isDigit).take(6)
                        error = null
                    },
                    label = { Text("Código de 6 dígitos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                CampoClave(
                    valor = nueva,
                    onCambio = {
                        nueva = it
                        error = null
                    },
                    etiqueta = "Nueva contraseña",
                    error = errorNueva
                )
                CampoClave(
                    valor = confirmacion,
                    onCambio = {
                        confirmacion = it
                        error = null
                    },
                    etiqueta = "Repite la contraseña",
                    error = errorConfirmacion
                )

                Button(
                    onClick = { error = onCambiar(codigo, nueva, confirmacion) },
                    enabled = codigo.length == 6 && errorNueva == null && nueva.isNotEmpty() &&
                        confirmacion == nueva,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cambiar contraseña") }

                TextButton(
                    onClick = { error = onReenviar() },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Reenviar código") }
                TextButton(onClick = onVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Volver a iniciar sesión")
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
