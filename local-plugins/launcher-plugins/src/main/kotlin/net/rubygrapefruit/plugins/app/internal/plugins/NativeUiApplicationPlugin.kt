package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.NativeUIApplication
import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.NativeLauncher
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.internal.extensions.stdlib.capitalized
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

@OptIn(ExperimentalKotlinGradlePluginApi::class)
@Suppress("unused")
class NativeUiApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(ApplicationBasePlugin::class.java)

            componentRegistry.each<DefaultNativeUiApplication> {
                each<RealizedNativeMachineApplication> {
                    derive { target, _ ->
                        val generatorTask = tasks.register("launcher${target.machine.kotlinTarget.capitalized()}", NativeLauncher::class.java) {
                            it.sourceDirectory.set(layout.buildDirectory.dir("generated/ui-launcher/${target.machine.kotlinTarget}"))
                            it.packageName.set("ui")
                            it.entryPoint.set(target.entryPoint)
                        }
                        val sourceSet = target.target.compilations.getByName("main").defaultSourceSet
                        sourceSet.generatedKotlin.srcDir(generatorTask.flatMap { it.sourceDirectory })
                        sourceSet.dependencies {
                            implementation(Versions.libs.coordinates("ui-app-bootstrap"))
                        }
                    }
                }
            }

            MultiPlatformComponentBasePlugin.start(project) { platformContributions ->
                val baseRules = ComponentBasePlugin.applyRules(this)
                MultiPlatformApplicationBasePlugin.applyRules(this)
                val uiRules = UiApplicationBasePlugin.applyRules(this)

                product.expectIsInstance<_, DefaultNativeUiApplication> { app ->
                    app.macOS()

                    baseRules.realizedTargets.forEachInstance<RealizedMachineTarget> { target ->
                        val appTargetRules = MultiPlatformApplicationBasePlugin.applyRules(this, app, target)
                        appTargetRules.executables.forEach { executable ->
                            val name = when (executable.buildType) {
                                BuildType.Debug -> executable.buildType.name
                                BuildType.Release -> "unsignedRelease"
                            }
                            executable.executable.entryPoint = "ui.main"
                            val machine = executable.machine
                            val dist = app.distributionContainer.add(
                                name,
                                executable.buildType == BuildType.Debug,
                                false,
                                executable.canBuildOnHost,
                                machine,
                                executable.buildType,
                                DefaultNativeUiAppDistribution::class.java
                            )
                            dist.launcherFile.set(executable.binaryFile)
                            dist.withImage {
                                includeFilesInDir("Resources/Fonts", app.fontFiles)
                            }

                            uiRules.incomingUnsignedDistributions.register(dist)
                        }
                    }
                }

                extensions.create(
                    NativeUIApplication::class.java,
                    "application",
                    DefaultNativeUiApplication::class.java,
                    platformContributions
                )
            }
        }
    }
}