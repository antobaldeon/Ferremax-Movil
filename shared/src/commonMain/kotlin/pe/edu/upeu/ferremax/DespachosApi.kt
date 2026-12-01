package pe.edu.upeu.ferremax

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal expect fun motorHttp(): HttpClientEngine
internal expect val direccionBackend: String

@Serializable
internal data class DespachoDto(
    val id: Long,
    val producto: String,
    val cantidad: Int,
    val almacen: String,
    @SerialName("fecha_despacho") val fechaDespacho: String,
    val destinatario: String,
    val estado: String,
)

@Serializable
private data class ListadoDespachos(val contenido: List<DespachoDto>)

internal object DespachosApi {
    private val cliente = HttpClient(motorHttp()) {
        expectSuccess = true
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun listar(): List<DespachoDto> =
        cliente.get("$direccionBackend/api/despachos").body<ListadoDespachos>().contenido
}
