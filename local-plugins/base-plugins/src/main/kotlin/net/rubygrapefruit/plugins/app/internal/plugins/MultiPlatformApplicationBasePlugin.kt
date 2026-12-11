package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.plugin.mpp.Executable
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

class MultiPlatformApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            componentRegistry.each<RealizedNativeMachineApplication> {
                derive { target ->
                    val binaries = target.target.binaries
                    binaries.executable()
                    for (executable in binaries.withType(Executable::class.java)) {
                        val binaryFile = project.layout.file(executable.linkTaskProvider.map { it.binary.outputFile })
                        val buildType = when (executable.buildType) {
                            NativeBuildType.DEBUG -> BuildType.Debug
                            NativeBuildType.RELEASE -> BuildType.Release
                        }
                        val machine = target.machine
                        registerSibling(RealizedNativeExecutable(target.canBuildOnHost, machine, buildType, executable, target.entryPoint, binaryFile))
                    }
                }
            }
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            val baseRules = ComponentBasePlugin.applyRules(builder)
            MultiPlatformComponentBasePlugin.applyRules(builder)
            ApplicationBasePlugin.applyRules(builder)

            builder.product.forEachInstance<MutableMultiPlatformApplication> { app ->
                baseRules.realizedTargets.forEachInstance<RealizedMachineTarget> { target ->
                    val appRules = ApplicationBasePlugin.applyRules(builder, target)
                    val entryPoint = app.entryPoint.map { DeclaredEntryPoint(it) as AppEntryPoint }.orElse(appRules.applicationMainFunction.map { DiscoveredEntryPoint(it) })
                    val machine = target.target.target
                    val canBuild = NativeMachine.current.canBuild(machine)
                    val kotlinTarget = target.kotlin
                    val realizedApp = RealizedNativeMachineApplication(canBuild, machine, entryPoint, kotlinTarget)
                    builder.componentRegistry.registerNestedIfNotAlready(realizedApp)
                }
            }
        }
    }
}