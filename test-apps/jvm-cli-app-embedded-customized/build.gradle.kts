plugins {
    id("net.rubygrapefruit.jvm.cli-app")
    id("net.rubygrapefruit.jvm.embedded-jvm")
}

application {
    appName = "app"
    mainClass = "sample.MainKt"
    module.name = "sample.app"
    targetJvmVersion = 21

    embeddedJvm()
    dependencies {
        implementation(project(":kmp-lib-customized"))
        implementation(project(":kmp-lib-render-customized"))
        implementation(project(":jvm-lib-customized"))
    }
    test {
        implementation(versions.test.coordinates)
    }
}
