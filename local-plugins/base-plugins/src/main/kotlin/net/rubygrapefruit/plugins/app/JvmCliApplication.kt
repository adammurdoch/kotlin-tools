package net.rubygrapefruit.plugins.app

/**
 * A CLI application that runs on the JVM.
 */
interface JvmCliApplication: JvmApplication {
    /**
     * Include an embedded JVM in the application's distribution.
     *
     * Cannot be used with [nativeBinary]
     */
    fun embeddedJvm()

    /**
     * Generate a native binary to run the application and included it in the application's distribution.
     *
     * Cannot be used with [embeddedJvm]
     */
    fun nativeBinary()
}