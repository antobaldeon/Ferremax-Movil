package pe.edu.upeu.ferremax

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface EstadoDespachos {
    data object Cargando : EstadoDespachos
    data object Vacio : EstadoDespachos
    data object Error : EstadoDespachos
    data class Datos(val despachos: List<DespachoDto>) : EstadoDespachos
}

internal class DespachosViewModel : ViewModel() {
    private val _estado = MutableStateFlow<EstadoDespachos>(EstadoDespachos.Cargando)
    val estado = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.value = EstadoDespachos.Cargando
        viewModelScope.launch {
            try {
                val despachos = DespachosApi.listar()
                _estado.value = if (despachos.isEmpty()) EstadoDespachos.Vacio else EstadoDespachos.Datos(despachos)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _estado.value = EstadoDespachos.Error
            }
        }
    }
}
