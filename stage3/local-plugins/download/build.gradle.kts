plugins {
    id("net.rubygrapefruit.stage2.jvm.lib")
}

//group = versions.libs.group

library {
    module.name = "net.rubygrapefruit.tools.download"
    targetJvmVersion = 11
    dependencies {
        implementation(project(":machine-info"))
    }
}
