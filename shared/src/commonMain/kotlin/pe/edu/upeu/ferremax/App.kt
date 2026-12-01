package pe.edu.upeu.ferremax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.key
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun App(redLocalDisponible: Boolean = true, solicitarRedLocal: () -> Unit = {}) {
    if (!redLocalDisponible) {
        MaterialTheme {
            Surface(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.safeContentPadding().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Despachos de hoy", style = MaterialTheme.typography.headlineSmall)
                    Text("Permite el acceso a la red local para conectar con FerreMax.")
                    Button(onClick = solicitarRedLocal) { Text("Permitir acceso") }
                }
            }
        }
        return
    }
    val modelo = viewModel { DespachosViewModel() }
    val estado by modelo.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var formulario by remember { mutableStateOf(false) }
    var seleccionado by remember { mutableStateOf<DespachoDto?>(null) }
    var eliminar by remember { mutableStateOf<DespachoDto?>(null) }
    var eliminando by remember { mutableStateOf(false) }
    val colores = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = Color(0xFFF2BE84))
    } else {
        lightColorScheme(primary = Color(0xFF815021), secondaryContainer = Color(0xFFFFE4C7))
    }

    MaterialTheme(colorScheme = colores) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeContentPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("FerreMax", style = MaterialTheme.typography.headlineMedium)
                Text("Despachos de hoy", style = MaterialTheme.typography.titleMedium)
                Button(onClick = {
                    seleccionado = null
                    formulario = true
                }) { Text("Nuevo despacho") }

                Column(Modifier.weight(1f)) {
                    when (val actual = estado) {
                        EstadoDespachos.Cargando -> CircularProgressIndicator()
                        EstadoDespachos.Vacio -> {
                            Text("No hay despachos para hoy.")
                            TextButton(onClick = modelo::cargar) { Text("Actualizar") }
                        }
                        EstadoDespachos.Error -> {
                            Text("No se pudieron cargar los despachos.")
                            TextButton(onClick = modelo::cargar) { Text("Reintentar") }
                        }
                        is EstadoDespachos.Datos -> LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(actual.despachos, key = { it.id }) { despacho ->
                                Card(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(despacho.producto, style = MaterialTheme.typography.titleMedium)
                                        Text("${despacho.cantidad} unidades · ${despacho.almacen}")
                                        Text(despacho.destinatario)
                                        Text(despacho.estado.replace('_', ' '))
                                        Row {
                                            TextButton(onClick = {
                                                seleccionado = despacho
                                                formulario = true
                                            }) { Text("Editar") }
                                            TextButton(onClick = { eliminar = despacho }) { Text("Eliminar") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                SnackbarHost(avisos)
            }
        }

        if (formulario) {
            key(seleccionado?.id) {
                FormularioDespacho(seleccionado, cerrar = { formulario = false }) {
                    formulario = false
                    modelo.cargar()
                    scope.launch { avisos.showSnackbar("Despacho guardado") }
                }
            }
        }
        eliminar?.let { despacho ->
            AlertDialog(
                onDismissRequest = { if (!eliminando) eliminar = null },
                title = { Text("Eliminar despacho") },
                text = { Text("¿Eliminar el despacho de ${despacho.producto}?") },
                confirmButton = {
                    TextButton(enabled = !eliminando, onClick = {
                        eliminando = true
                        scope.launch {
                            val aviso = try {
                                DespachosApi.eliminar(despacho.id)
                                modelo.cargar()
                                "Despacho eliminado"
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                DespachosApi.traducir(error).mensaje
                            } finally {
                                eliminando = false
                                eliminar = null
                            }
                            avisos.showSnackbar(aviso)
                        }
                    }) { Text("Eliminar") }
                },
                dismissButton = {
                    TextButton(enabled = !eliminando, onClick = { eliminar = null }) { Text("Cancelar") }
                },
            )
        }
    }
}

@Composable
private fun FormularioDespacho(despacho: DespachoDto?, cerrar: () -> Unit, guardado: () -> Unit) {
    var producto by remember { mutableStateOf(despacho?.producto.orEmpty()) }
    var cantidad by remember { mutableStateOf(despacho?.cantidad?.toString().orEmpty()) }
    var destino by remember { mutableStateOf(despacho?.destinatario.orEmpty()) }
    var fecha by remember { mutableStateOf(despacho?.fechaDespacho.orEmpty()) }
    var almacen by remember { mutableStateOf(despacho?.almacen ?: "CENTRAL") }
    var error by remember { mutableStateOf<ErrorEdicion?>(null) }
    var enviando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!enviando) cerrar() },
        title = { Text(if (despacho == null) "Nuevo despacho" else "Editar despacho") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoDespacho("Producto", "producto", producto, { producto = it }, error, !enviando)
                CampoDespacho("Cantidad", "cantidad", cantidad, { cantidad = it }, error, !enviando)
                CampoDespacho("Fecha (AAAA-MM-DD)", "fecha_despacho", fecha, { fecha = it }, error, !enviando)
                CampoDespacho("Destinatario", "destinatario", destino, { destino = it }, error, !enviando)
                Text("Almacén")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (opcion in listOf("CENTRAL", "SUR")) {
                        if (almacen == opcion) Button(enabled = !enviando, onClick = {}) { Text(opcion) }
                        else OutlinedButton(enabled = !enviando, onClick = { almacen = opcion }) { Text(opcion) }
                    }
                }
                if (error?.campo == null || error?.campo == "almacen") {
                    error?.let { Text(it.mensaje, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(enabled = !enviando, onClick = {
                val unidades = cantidad.toIntOrNull()
                if (unidades == null) {
                    error = ErrorEdicion("Escribe una cantidad entera.", "cantidad")
                } else {
                    enviando = true
                    error = null
                    scope.launch {
                        try {
                            DespachosApi.guardar(despacho?.id, SolicitudDespacho(producto.trim(), unidades,
                                almacen, fecha.trim(), destino.trim()))
                            guardado()
                        } catch (cancelacion: CancellationException) {
                            throw cancelacion
                        } catch (fallo: Exception) {
                            error = DespachosApi.traducir(fallo)
                        } finally {
                            enviando = false
                        }
                    }
                }
            }) { Text(if (enviando) "Guardando…" else "Guardar") }
        },
        dismissButton = { TextButton(enabled = !enviando, onClick = cerrar) { Text("Cancelar") } },
    )
}

@Composable
private fun CampoDespacho(
    etiqueta: String, campo: String, valor: String, cambiar: (String) -> Unit,
    error: ErrorEdicion?, editable: Boolean,
) {
    val mensaje = error?.takeIf { it.campo == campo }?.mensaje
    OutlinedTextField(
        value = valor,
        onValueChange = cambiar,
        label = { Text(etiqueta) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = editable,
        isError = mensaje != null,
        supportingText = if (mensaje == null) null else { { Text(mensaje) } },
    )
}
