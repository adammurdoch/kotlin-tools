pluginManagement {
    includeBuild("../stage2")
    includeBuild("../stage3")
}
plugins {
    id("net.rubygrapefruit.kotlin-base")
    id("net.rubygrapefruit.stage2.included-build")
}

include("build-constants")
include("basics")
include("bytecode")
include("machine-info")
include("cpu-info")
include("download")
include("settings-plugins")
include("model")
include("samples")
include("documentation")
include("release")
include("app-metadata")
include("source-processor")
include("base-plugins")
include("app-bootstrap")
include("ui-app-bootstrap")
include("native-jvm-launcher")
include("launcher-plugins")
include("test-app-plugins")
