package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.NativeCliApplication
import net.rubygrapefruit.plugins.app.internal.DefaultHasLauncherExecutableDistribution
import net.rubygrapefruit.plugins.app.internal.DefaultNativeCliApplication
import net.rubygrapefruit.plugins.app.internal.RealizedMachineTarget
import net.rubygrapefruit.plugins.app.internal.expectIsInstance
import net.rubygrapefruit.plugins.app.internal.forEachInstance
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("unused")
open class NativeCliApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(CliApplicationBasePlugin::class.java)

            MultiPlatformComponentBasePlugin.start(project) { platformContributions ->
                val baseRules = ComponentBasePlugin.applyRules(this)
                val appRules = ApplicationBasePlugin.applyRules(this)

                MultiPlatformApplicationBasePlugin.applyRules(this)

                product.expectIsInstance<_, DefaultNativeCliApplication> { app ->
                    baseRules.realizedTargets.forEachInstance<RealizedMachineTarget> { target ->
                        val targetAppRules = MultiPlatformApplicationBasePlugin.applyRules(this, app, target)
                        targetAppRules.executables.forEach { executable ->
                            executable.executable.linkTaskProvider.configure { task ->
                                // Need to use reflection as entry point is not exposed as a lazy property
                                val entryPointName = executable.entryPoint.map { it.qualifiedFunctionName() }
                                task.inputs.property("actualEntryPoint", entryPointName)
                                task.doFirst {
                                    val field = task.javaClass.superclass!!.declaredFields.find { it.name == "_entryPoint\$delegate" }
                                    field!!.isAccessible = true
                                    field.set(task, entryPointName)
                                }
                            }

                            val buildType = executable.buildType
                            val machine = executable.machine

                            val distribution = app.distributionContainer.add(
                                buildType.name,
                                buildType == BuildType.Debug,
                                buildType == BuildType.Release,
                                true,
                                machine,
                                buildType,
                                DefaultHasLauncherExecutableDistribution::class.java
                            )
                            distribution.launcherFilePath.set(app.appName.map { machine.exeName(it) })
                            distribution.launcherFile.set(executable.binaryFile)
                            appRules.incomingDistributions.register(distribution)
                        }
                    }
                }

                extensions.create(
                    NativeCliApplication::class.java,
                    "application",
                    DefaultNativeCliApplication::class.java,
                    platformContributions
                )
            }
        }
    }
}