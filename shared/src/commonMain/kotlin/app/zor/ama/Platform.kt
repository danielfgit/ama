package app.zor.ama

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform