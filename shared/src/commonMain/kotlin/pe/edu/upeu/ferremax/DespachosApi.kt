package pe.edu.upeu.ferremax

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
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

@Serializable
internal data class SolicitudDespacho(
    val producto: String,
    val cantidad: Int,
    val almacen: String,
    @SerialName("fecha_despacho") val fecha: String,
    val destinatario: String,
)

@Serializable
private data class RespuestaError(val campo: String? = null, val mensaje: String? = null)

internal data class ErrorEdicion(val mensaje: String, val campo: String? = null)

internal object DespachosApi {
    private val cliente = HttpClient(motorHttp()) {
        expectSuccess = true
        install(HttpTimeout) { requestTimeoutMillis = 10_000 }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun listar(): List<DespachoDto> =
        cliente.get("$direccionBackend/api/despachos").body<ListadoDespachos>().contenido

    suspend fun guardar(id: Long?, solicitud: SolicitudDespacho) {
        val url = "$direccionBackend/api/despachos"
        if (id == null) {
            cliente.post(url) {
                contentType(ContentType.Application.Json)
                setBody(solicitud)
            }
        } else {
            cliente.put("$url/$id") {
                contentType(ContentType.Application.Json)
                setBody(solicitud)
            }
        }
    }

    suspend fun eliminar(id: Long) {
        cliente.delete("$direccionBackend/api/despachos/$id")
    }

    suspend fun traducir(error: Exception): ErrorEdicion {
        if (error !is ResponseException) return ErrorEdicion("Revisa tu conexión e inténtalo de nuevo.")
        val respuesta = try {
            error.response.body<RespuestaError>()
        } catch (cancelacion: kotlinx.coroutines.CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            null
        }
        val mensaje = respuesta?.mensaje ?: when (error.response.status.value) {
            400 -> "Revisa los datos del formulario."
            404 -> "El despacho ya no existe."
            409 -> "El estado del despacho impide realizar el cambio."
            else -> "El servidor no pudo completar la operación."
        }
        return ErrorEdicion(mensaje, respuesta?.campo)
    }
}
