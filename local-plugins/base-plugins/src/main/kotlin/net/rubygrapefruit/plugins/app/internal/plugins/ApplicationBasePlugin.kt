package net.rubygrapefruit.plugins.app.internal.plugins

import com.google.devtools.ksp.gradle.KspAATask
import kotlinx.serialization.json.Json
import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.Distributions
import net.rubygrapefruit.plugins.app.internal.tasks.ShowApplication
import net.rubygrapefruit.plugins.app.metadata.MainFunction
import net.rubygrapefruit.plugins.app.metadata.Names
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import java.io.Serializable

class ApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyBasePlugin()
            plugins.apply("com.google.devtools.ksp")

            repositories.mavenCentral()

            componentRegistry.each<HasMainFunction> {
                derive { function ->
                    val kspTask = tasks.named(function.kspTaskName, KspAATask::class.java)
                    val mainFunction = kspTask.flatMap {
                        it.kspConfig.resourceOutputDir.map {
                            val metadataFile = it.file(Names.metadataFileName + ".json").asFile
                            val functions = Json.decodeFromString<List<MainFunction>>(metadataFile.readText())
                            when (functions.size) {
                                1 -> functions.first()
                                0 -> throw IllegalStateException("Did not find any main() functions")
                                else -> throw IllegalStateException("Found ${functions.size} main() functions, expected one")
                            }
                        }
                    }
                    register(ApplicationMainFunction(mainFunction))
                }
            }

            componentRegistry.each<MutableApplication> {
                initialize { app ->
                    app.appName.convention(project.name)
                }

                derive { app ->
                    project.tasks.register("dist", Distributions::class.java) { task ->
                        task.devDistribution.set(app.devDistribution.map { dist -> DefaultDistributionOutputs(dist.outputs.imageDirectory, dist.outputs.launcherFile) })
                        task.releaseDistribution.set(app.releaseDistribution.map { dist -> DefaultDistributionOutputs(dist.outputs.imageDirectory, dist.outputs.launcherFile) })
                        task.allDistributions.set(app.distributions.map { dists ->
                            dists.filterIsInstance<BuildableDistribution>().map { dist -> DefaultDistributionOutputs(dist.outputs.imageDirectory, dist.outputs.launcherFile) }
                        })
                    }
                    project.tasks.register("showApplication", ShowApplication::class.java) { task ->
                        task.app.set(project.provider { app.metadata() })
                    }
                }

                each<MutableDistribution> {
                    prepare { dist, app ->
                        val imageBaseDirName = app.distributionContainer.dev.map {
                            // This distribution is the development distribution
                            if (it == dist) {
                                "dist"
                            } else {
                                "dist-images/${dist.name}"
                            }
                        }.orElse("dist-images/${dist.name}")

                        dist.imageDirectory.convention(project.layout.buildDirectory.dir(imageBaseDirName))
                        dist.launcherFilePath.convention(app.appName)
                        dist.rootDirPath.convention(".")

                        dist.distTask.configure { t ->
                            val canBuild = dist.canBuildOnHostMachine
                            t.onlyIf {
                                canBuild
                            }
                            t.description = "Builds the distribution image"
                            t.group = "Distribution"
                            t.imageDirectory.set(dist.imageDirectory)
                            t.rootDirPath.set(dist.rootDirPath)
                        }

                        dist.imageOutputDirectory.set(dist.distTask.flatMap { t -> t.imageDirectory })
                        dist.launcherOutputFile.set(dist.distTask.flatMap { t -> t.imageDirectory.file(dist.effectiveLauncherFilePath) })
                    }
                }

                each<HasDistributionImage> {
                    prepare { dist, _ ->
                        dist.distTask.configure { t ->
                            t.includeFile(dist.launcherFilePath, dist.launcherFile)
                        }
                    }
                }
            }
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val baseRules = ComponentBasePlugin.applyRules(this)
                baseRules.realizedTargets.forEach { target ->
                    // This has to be done eagerly
                    project.dependencies.add(target.target.kspConfigurationName, Versions.libs.coordinates("source-processor"))
                }

                val collected = project.objects.listProperty(TargetMain::class.java)
                baseRules.realizedTargets.forEach { target ->
                    target.compilations.forEach { compilation ->
                        val kotlinTargetName = target.kotlin.name
                        builder.project.afterEvaluate {
                            println("-> compilation for ${target.target}: ${compilation.kotlin}")
                            val kspTask = project.tasks.named(compilation.kspTaskName, KspAATask::class.java)
                            val mainFunctions = kspTask.flatMap {
                                it.kspConfig.resourceOutputDir.map {
                                    val metadataFile = it.file(Names.metadataFileName + ".json").asFile
                                    Json.decodeFromString<List<MainFunction>>(metadataFile.readText()).map {
                                        TargetMain(it, kotlinTargetName)
                                    }
                                }
                            }
                            collected.addAll(mainFunctions)
                        }
                    }
                }

                val mainFunction = collected.map { functions ->
                    val noTargets = functions.map { it.mainFunction }.distinct()
                    when (noTargets.size) {
                        1 -> noTargets.first()
                        0 -> throw IllegalStateException("Did not find any main() functions")
                        else -> throw IllegalStateException("Found ${noTargets.size} main() functions, expected one")
                    }
                }

//                builder.project.afterEvaluate {
//                    builder.componentRegistry.registerNestedIfNotAlready(ApplicationMainFunction(mainFunction))
//                }

                DefaultRules(mainFunction)
            }
        }

        private data class TargetMain(val mainFunction: MainFunction, val kotlinTarget: String) : Serializable

        interface Rules {
            val applicationMainFunction: Provider<MainFunction>
        }

        private class DefaultRules(override val applicationMainFunction: Provider<MainFunction>) : Rules
    }
}