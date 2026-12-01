package pe.edu.upeu.ferremax

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

internal actual val direccionBackend = "http://localhost:8080"
internal actual fun motorHttp(): HttpClientEngine = Darwin.create()
