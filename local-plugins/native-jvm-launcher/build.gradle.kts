import net.rubygrapefruit.plugins.app.internal.NativeBinaries
import org.gradle.kotlin.dsl.support.serviceOf

plugins {
    id("net.rubygrapefruit.native.cli-app")
}

group = versions.plugins.group

application {
    macOS {
        dependencies {
            implementation(project(":ui-app-bootstrap"))
        }
    }
    // This is a hack: the Kotlin plugin was attempting to download the native distributions on Linux and Windows, even though they are not targets.
    // Seems to be related to the c-interop for macOS causing some parts of the Kotlin build to be disabled, but not all of them.
    // Adding dummy targets seems to resolve this
    nativeDesktop()
}

kotlin {
    macosArm64 {
        compilations.getByName("main") {
            cinterops.create("jni") {
                val includeDirs = serviceOf<JavaToolchainService>().launcherFor {
                    languageVersion = JavaLanguageVersion.of(21)
                }.map { launcher ->
                    listOf(
                        launcher.metadata.installationPath.file("include"),
                        launcher.metadata.installationPath.file("include/darwin")
                    )
                }
                includeDirs(includeDirs)
            }
        }
    }
}

extensions.getByType(NativeBinaries::class.java).publishBinaries()
