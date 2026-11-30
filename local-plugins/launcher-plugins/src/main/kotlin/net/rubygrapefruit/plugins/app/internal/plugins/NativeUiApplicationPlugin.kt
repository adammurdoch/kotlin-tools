package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.NativeUIApplication
import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.type
import net.rubygrapefruit.plugins.app.internal.tasks.NativeLauncher
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

@OptIn(ExperimentalKotlinGradlePluginApi::class)
@Suppress("unused")
class NativeUiApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")

            val root = type.apply(project)

            plugins.apply(UiApplicationBasePlugin::class.java)
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(MultiPlatformComponentBasePlugin::class.java)
            plugins.apply(MultiPlatformAppBasePlugin::class.java)

            componentRegistry.each<DefaultNativeUiApplication> {
                initialize { app ->
                    app.entryPoint.convention("main")
                    app.macOS()
                    multiplatformComponents.forOperatingSystem(OperatingSystem.MacOS)
                }

                each<RealizedNativeMachineApplication> {
                    derive { target, _ ->
                        val generatorTask = tasks.register("generate${target.machine.kotlinTarget}Launcher", NativeLauncher::class.java) {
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

                each<RealizedNativeExecutable> {
                    derive { executable, app ->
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
                        registerSibling(dist)
                    }
                }
            }

            val app = extensions.create(
                NativeUIApplication::class.java,
                "application",
                DefaultNativeUiApplication::class.java,
                root.sink(ComponentBasePlugin.platformContributions)
            )
            root.register(app)
        }
    }

    companion object {
        val schema = Schemas.create(ComponentBasePlugin.schema, MultiPlatformComponentBasePlugin.schema)
        val type = schema.type<NativeUIApplication>()
    }
}