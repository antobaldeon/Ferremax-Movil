package pe.edu.upeu.ferremax

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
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
fun App() {
    val modelo = viewModel { DespachosViewModel() }
    val estado by modelo.estado.collectAsStateWithLifecycle()

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeContentPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Despachos de hoy", style = MaterialTheme.typography.headlineSmall)
                when (val actual = estado) {
                    EstadoDespachos.Cargando -> CircularProgressIndicator()
                    EstadoDespachos.Vacio -> {
                        Text("No hay despachos para hoy.")
                        Button(onClick = modelo::cargar) { Text("Actualizar") }
                    }
                    EstadoDespachos.Error -> {
                        Text("No se pudieron cargar los despachos.")
                        Button(onClick = modelo::cargar) { Text("Reintentar") }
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
