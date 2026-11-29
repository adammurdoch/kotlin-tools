package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.NativeBinary
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.TaskProvider

@Suppress("unused")
class NativeBinaryJvmLauncherPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply(ApplicationBasePlugin::class.java)

            componentRegistry.each<DefaultJvmCliApplication> {
                each<JvmCliApplicationDist> {
                    prepare { dist, app ->
                        val binDist = app.distributionContainer.add(
                            null,
                            true,
                            true,
                            true,
                            NativeMachine.current,
                            BuildType.Release,
                            DefaultHasLauncherExecutableDistribution::class.java
                        )
                        dist.dist = binDist
                    }
                }
            }

            componentRegistry.each<MutableJvmApplication> {
                each<RealizedJvmApplication> {
                    derive { realizedApp, app ->
                        val binaryTask = tasks.registering<NativeBinary>("nativeBinary") {
                            launcherFile.set(layout.buildDirectory.file("native-binary/launcher"))
                            module.set(app.module.name)
                            mainClass.set(realizedApp.mainFunction.map { it.ownerJvmClassName() })
                            javaVersion.set(app.targetJvmVersion)
                            modulePath.from(app.runtimeModulePath)
                        }
                        registerSibling(LauncherExecutable(binaryTask))
                    }
                }

                each<HasLauncherExecutable> {
                    require<LauncherExecutable> {
                        derive { dist, app, exe ->
                            dist.launcherFilePath.set(app.appName.map { appName -> NativeMachine.current.exeName(appName) })
                            val projectDirectory = layout.projectDirectory
                            dist.launcherFile.set(exe.binaryTask.flatMap { task -> task.launcherFile.map { projectDirectory.file(NativeMachine.current.exeName(it.asFile.absolutePath)) } })
                        }
                    }
                }
            }
        }
    }
}

private class LauncherExecutable(val binaryTask: TaskProvider<NativeBinary>)
