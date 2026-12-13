package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.JvmCliApplication
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.LauncherBashScript
import net.rubygrapefruit.plugins.app.internal.tasks.LauncherBatScript
import net.rubygrapefruit.plugins.app.internal.tasks.NativeBinary
import org.gradle.api.Plugin
import org.gradle.api.Project

private const val LIB_DIR_PATH = "lib"

@Suppress("unused")
class JvmCliApplicationPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            plugins.apply(JvmApplicationBasePlugin::class.java)
            plugins.apply(CliApplicationBasePlugin::class.java)

            componentRegistry.each<DefaultJvmCliApplication> {
                each<HasLauncherScripts> {
                    require<RealizedJvmApplication> {
                        derive { dist, app, realizedApp ->
                            val libNames = app.runtimeModulePath.elements.map { it.map { f -> f.asFile.name } }
                            val mainClass = realizedApp.mainFunction.map { it.ownerJvmClassName() }

                            // Generate the scripts per distribution, because each distribution may have a different `java` path
                            val bashScript = tasks.register(dist.taskName("bashLauncher"), LauncherBashScript::class.java) {
                                it.scriptFile.set(layout.buildDirectory.file(dist.buildDirName("scripts") + "/launcher.sh"))
                                it.module.set(app.module.name)
                                it.mainClass.set(mainClass)
                                it.libsDirPath.set(LIB_DIR_PATH)
                                it.javaLauncherPath.set(dist.javaLauncherPath)
                                it.modulePath.set(libNames)
                            }
                            val batScript = tasks.register(dist.taskName("batLauncher"), LauncherBatScript::class.java) {
                                it.scriptFile.set(layout.buildDirectory.file(dist.buildDirName("scripts") + "/launcher.bat"))
                                it.module.set(app.module.name)
                                it.mainClass.set(mainClass)
                                it.libsDirPath.set(LIB_DIR_PATH)
                                it.javaLauncherPath.set(dist.javaLauncherPath)
                                it.modulePath.set(libNames)
                            }

                            dist.withImage {
                                includeFilesInDir(LIB_DIR_PATH, app.runtimeModulePath)
                            }

                            if (NativeMachine.current is Windows) {
                                dist.launcherFile.set(batScript.flatMap { it.scriptFile })
                                dist.launcherFilePath.set(app.appName.map { "$it.bat" })
                                dist.withImage {
                                    includeFile(app.appName, bashScript.flatMap { it.scriptFile })
                                }
                            } else {
                                dist.launcherFile.set(bashScript.flatMap { it.scriptFile })
                                dist.withImage {
                                    includeFile(app.appName.map { "$it.bat" }, batScript.flatMap { it.scriptFile })
                                }
                            }
                        }
                    }
                }
            }

            JvmSingleComponentBasePlugin.start(project) {
                val baseRules = ComponentBasePlugin.applyRules(this)
                val appRules = ApplicationBasePlugin.applyRules(this)
                JvmApplicationBasePlugin.applyRules(this)

                product.forEachInstance<DefaultJvmCliApplication> { app ->
                    project.afterEvaluate {
                        val dist = when (app.launcher) {
                            is JvmApplicationLauncher.Scripts -> app.distributionContainer.add("noJvm", true, DefaultHasLauncherScriptsDistribution::class.java)
                            is JvmApplicationLauncher.EmbeddedJvm ->
                                // TODO - the target machine is not necessarily the host machine; it depends on the JVM being used to run jlink
                                // Should add distribution for each target, which should be declared
                                app.distributionContainer.add(
                                    null,
                                    true,
                                    true,
                                    true,
                                    NativeMachine.current,
                                    BuildType.Release,
                                    DefaultHasEmbeddedJvmAndLauncherScriptsDistribution::class.java
                                )

                            is JvmApplicationLauncher.NativeBinary ->
                                app.distributionContainer.add(
                                    null,
                                    true,
                                    true,
                                    true,
                                    NativeMachine.current,
                                    BuildType.Release,
                                    DefaultHasLauncherExecutableDistribution::class.java
                                )
                        }
                        appRules.incomingDistributions.register(dist)
                    }

                    baseRules.realizedTargets.forEachInstance<RealizedJvmTarget> {
                        val appTargetRules = JvmApplicationBasePlugin.applyRules(this, app, it)
                        appRules.distributions.forEachInstance<HasLauncherExecutable> { dist ->
                            println("-> app $app dist $dist: add native binary")
                            val binaryTask = tasks.registering<NativeBinary>("nativeBinary") {
                                launcherFile.set(layout.buildDirectory.file("native-binary/launcher"))
                                module.set(app.module.name)
                                mainClass.set(appTargetRules.mainFunction.map { it.ownerJvmClassName() })
                                javaVersion.set(app.targetJvmVersion)
                                modulePath.from(app.runtimeModulePath)
                            }
                            dist.launcherFilePath.set(app.appName.map { appName -> NativeMachine.current.exeName(appName) })
                            val projectDirectory = layout.projectDirectory
                            dist.launcherFile.set(binaryTask.flatMap { task -> task.launcherFile.map { projectDirectory.file(NativeMachine.current.exeName(it.asFile.absolutePath)) } })
                        }
                    }
                }

                extensions.create(
                    JvmCliApplication::class.java,
                    "application",
                    DefaultJvmCliApplication::class.java
                ) as DefaultJvmCliApplication
            }
        }
    }
}
