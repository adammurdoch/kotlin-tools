package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.mpp.Executable
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

class MultiPlatformApplicationBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                project.extensions.create("executables", NativeBinaries::class.java)

                val baseRules = ComponentBasePlugin.applyRules(builder)
                MultiPlatformComponentBasePlugin.applyRules(builder)
                val appRules = ApplicationBasePlugin.applyRules(builder)

                builder.product.expectIsInstance<_, MutableMultiPlatformApplication> { app ->
                    baseRules.realizedTargets.forEachInstance<RealizedMachineTarget> { target ->
                        applyRules(appRules, builder, app, target)
                    }
                }
                DefaultRules
            }
        }

        private fun applyRules(
            appRules: ApplicationBasePlugin.Rules,
            builder: ComponentBasePlugin.Builder,
            app: MutableMultiPlatformApplication,
            target: RealizedMachineTarget
        ): TargetRules {
            return target.apply {
                val appTargetRules = appRules.applyRules(target)
                val entryPoint = app.entryPoint.map { DeclaredEntryPoint(it) as AppEntryPoint }.orElse(appTargetRules.applicationMainFunction.map { DiscoveredEntryPoint(it) })
                val machine = target.target.target
                val canBuild = NativeMachine.current.canBuild(machine)
                val binaries = target.kotlin.binaries
                binaries.executable()

                val executables = DefaultProducer<RealizedNativeExecutable>()
                executables.forEach { executable ->
                    builder.project.extensions.getByType(NativeBinaries::class.java).executable(executable)
                }

                for (executable in binaries.withType(Executable::class.java)) {
                    val binaryFile = builder.project.layout.file(executable.linkTaskProvider.map { it.binary.outputFile })
                    val buildType = when (executable.buildType) {
                        NativeBuildType.DEBUG -> BuildType.Debug
                        NativeBuildType.RELEASE -> BuildType.Release
                    }
                    executables.register(RealizedNativeExecutable(canBuild, machine, buildType, executable, entryPoint, binaryFile))
                }

                DefaultTargetRules(executables, entryPoint)
            }
        }
    }

    interface Rules {
        fun applyRules(target: RealizedMachineTarget): TargetRules
    }

    private object DefaultRules : Rules {
        override fun applyRules(target: RealizedMachineTarget): TargetRules {
            return target.applied()
        }
    }

    interface TargetRules {
        val entryPoint: Provider<AppEntryPoint>
        val executables: Producer<RealizedNativeExecutable>
    }

    private class DefaultTargetRules(override val executables: Producer<RealizedNativeExecutable>, override val entryPoint: Provider<AppEntryPoint>) : TargetRules
}