package pe.edu.upeu.ferremax

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.android.Android

internal actual val direccionBackend = "http://10.0.2.2:8080"
internal actual fun motorHttp(): HttpClientEngine = Android.create()
