package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.JvmCliApplication
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.type
import net.rubygrapefruit.plugins.app.internal.tasks.LauncherBashScript
import net.rubygrapefruit.plugins.app.internal.tasks.LauncherBatScript
import org.gradle.api.Plugin
import org.gradle.api.Project

private const val LIB_DIR_PATH = "lib"

@Suppress("unused")
class JvmCliApplicationPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            val root = type.apply(project)

            plugins.apply(JvmApplicationBasePlugin::class.java)
            plugins.apply(CliApplicationBasePlugin::class.java)

            componentRegistry.each<DefaultJvmCliApplication> {
                derive {
                    register(JvmCliApplicationDist())
                }

                each<JvmCliApplicationDist> {
                    derive { dist, app ->
                        val declaredDist = dist.dist
                        if (declaredDist == null) {
                            val dist = app.distributionContainer.add("noJvm", true, DefaultHasLauncherScriptsDistribution::class.java)
                            registerSibling(dist)
                        } else {
                            registerSibling(declaredDist)
                        }
                    }
                }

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

            val app = extensions.create(JvmCliApplication::class.java, "application", DefaultJvmCliApplication::class.java)
            root.register(app)
        }
    }

    companion object {
        val schema = Schemas.create(ComponentBasePlugin.schema, JvmComponentBasePlugin.schema)
        val type = schema.type<JvmCliApplication>()
    }
}

class JvmCliApplicationDist {
    var dist: MutableDistribution? = null
}