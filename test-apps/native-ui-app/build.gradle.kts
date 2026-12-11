plugins {
    id("net.rubygrapefruit.native.ui-app")
}

application {
    test {
        implementation(versions.test.coordinates)
    }
}
