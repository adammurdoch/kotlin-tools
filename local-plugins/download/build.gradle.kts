plugins {
    id("net.rubygrapefruit.convention.base-jvm-lib")
}

library {
    module.name = "net.rubygrapefruit.tools.download"
    targetJvmVersion = 11
    dependencies {
        implementation(project(":machine-info"))
    }
}
