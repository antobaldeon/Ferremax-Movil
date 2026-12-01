package pe.edu.upeu.ferremax

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private var redLocalDisponible by mutableStateOf(false)
    private val solicitarRedLocal = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        redLocalDisponible = it
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            App(redLocalDisponible) { solicitarRedLocal.launch(PERMISO_RED_LOCAL) }
        }
    }

    override fun onResume() {
        super.onResume()
        redLocalDisponible = Build.VERSION.SDK_INT < 37 ||
            checkSelfPermission(PERMISO_RED_LOCAL) == PackageManager.PERMISSION_GRANTED
    }

    private companion object {
        const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
