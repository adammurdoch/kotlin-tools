package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.NativeCliApplication
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.type
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("unused")
open class NativeCliApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")

            val root = type.apply(project)

            plugins.apply(CliApplicationBasePlugin::class.java)
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(MultiPlatformComponentBasePlugin::class.java)
            plugins.apply(MultiPlatformAppBasePlugin::class.java)

            componentRegistry.each<DefaultNativeCliApplication> {
                each<RealizedNativeExecutable> {
                    derive { executable, app ->
                        val buildType = executable.buildType
                        val machine = executable.machine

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
                        registerSibling(distribution)
                    }
                }
            }

            val app = extensions.create(
                NativeCliApplication::class.java,
                "application",
                DefaultNativeCliApplication::class.java,
                multiplatformComponents,
                root.sink(ComponentBasePlugin.platformContributions)
            )
            root.register(app)
        }
    }

    companion object {
        val schema = Schemas.create(ComponentBasePlugin.schema, MultiPlatformComponentBasePlugin.schema)
        val type = schema.type<NativeCliApplication>()
    }
}