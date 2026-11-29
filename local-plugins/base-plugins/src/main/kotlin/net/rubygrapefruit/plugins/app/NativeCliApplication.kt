package net.rubygrapefruit.plugins.app

interface NativeCliApplication : NativeApplication {
    /**
     * Adds the native desktops (macOS, Linux, Windows) as a target, if not already.
     */
    fun nativeDesktop()

    /**
     * Adds macOS as a target, if not already, and configures it.
     */
    fun macOS(config: NativeComponent<Dependencies>.() -> Unit = {})
}