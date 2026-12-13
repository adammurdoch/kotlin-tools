package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

internal class MultiPlatformSourceSets(private val kotlin: KotlinMultiplatformExtension, private val sourceSets: SourceSets) : Consumer<HasPlatformTarget> {
    private val desktopSourceSets = mutableSetOf<String>()
    private var desktopMain: KotlinSourceSet? = null
    private var desktopTest: KotlinSourceSet? = null
    private var unixMain: KotlinSourceSet? = null
    private var unixTest: KotlinSourceSet? = null

    override fun register(value: HasPlatformTarget) {
        when (value) {
            is HasJvmTarget -> {
                addDesktopSourceSet("jvmMain", "jvmTest")
            }

            is HasOsTarget -> {
                attachNativeSourceSets() // native source sets depend on desktop source sets
                when (value.target) {
                    is OperatingSystem.Linux -> addUnixSourceSet("linuxMain", "linuxTest")
                    is OperatingSystem.MacOS -> addUnixSourceSet("macosMain", "macosTest")
                    is OperatingSystem.Windows -> {}
                }
            }
        }
    }

    private fun addDesktopSourceSet(main: String, test: String) {
        createDesktopSourceSet()
        if (desktopSourceSets.add(main)) {
            sourceSets.withSourceSet(main) { sourceSet, _ ->
                sourceSet.dependsOn(desktopMain!!)
            }
        }
        if (desktopSourceSets.add(test)) {
            sourceSets.withSourceSet(test) { sourceSet, _ ->
                sourceSet.dependsOn(desktopTest!!)
            }
        }
    }

    private fun createDesktopSourceSet() {
        if (desktopMain == null) {
            kotlin.applyDefaultHierarchyTemplate()
            val desktopMain = kotlin.sourceSets.maybeCreate("desktopMain")
            sourceSets.withSourceSet("commonMain") { sourceSet, _ ->
                desktopMain.dependsOn(sourceSet)
            }
            this.desktopMain = desktopMain
            val desktopTest = kotlin.sourceSets.maybeCreate("desktopTest")
            sourceSets.withSourceSet("commonTest") { sourceSet, _ ->
                desktopTest.dependsOn(sourceSet)
            }
            this.desktopTest = desktopTest
        }
    }

    private fun attachNativeSourceSets() {
        addDesktopSourceSet("nativeMain", "nativeTest")
    }

    private fun addUnixSourceSet(main: String, test: String) {
        if (unixMain == null) {
            val unixMain = kotlin.sourceSets.maybeCreate("unixMain")
            sourceSets.withSourceSet("nativeMain") { sourceSet, _ ->
                unixMain.dependsOn(sourceSet)
            }
            val unixTest = kotlin.sourceSets.maybeCreate("unixTest")
            sourceSets.withSourceSet("nativeTest") { sourceSet, _ ->
                unixTest.dependsOn(sourceSet)
            }
            this.unixMain = unixMain
            this.unixTest = unixTest
        }
        sourceSets.withSourceSet(main) { sourceSet, _ ->
            sourceSet.dependsOn(unixMain!!)
        }
        sourceSets.withSourceSet(test) { sourceSet, _ ->
            sourceSet.dependsOn(unixTest!!)
        }
    }
}