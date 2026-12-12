package net.rubygrapefruit.plugins.app.internal

sealed class JvmApplicationLauncher {
    object Scripts: JvmApplicationLauncher()
    object EmbeddedJvm: JvmApplicationLauncher()
    object NativeBinary: JvmApplicationLauncher()
}