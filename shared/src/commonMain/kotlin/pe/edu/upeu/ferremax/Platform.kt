package pe.edu.upeu.ferremax

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform