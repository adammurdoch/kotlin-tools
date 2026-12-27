import net.rubygrapefruit.plugins.app.internal.NativeBinaries

plugins {
    id("net.rubygrapefruit.native.cli-app")
}

application {
    nativeDesktop()
    common {
        implementation(project(":cli-app"))
        implementation(project(":stream-io"))
        implementation(project(":file-io"))
        implementation(project(":process"))
    }
}

extensions.getByType(NativeBinaries::class.java).publishBinaries()
