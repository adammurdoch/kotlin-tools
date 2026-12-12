package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.EmbeddedJvmLauncher
import net.rubygrapefruit.plugins.app.internal.tasks.RuntimeModulePath
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import kotlin.io.path.pathString

class JvmApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.jvm")
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(ApplicationBasePlugin::class.java)

            componentRegistry.each<MutableJvmApplication> {
                derive { app ->
                    JvmComponentBasePlugin.addApiConstraints(target, "implementation")

                    val jarTask = tasks.named("jar", Jar::class.java)
                    val runtimeClasspath = configurations.getByName("runtimeClasspath")

                    val classesDir = files(tasks.named("compileKotlin", KotlinCompile::class.java).map { it.destinationDirectory })

                    val moduleInfo = extensions.getByType(JvmModuleRegistry::class.java).inspectClassPathsFor(app.module, classesDir, null, runtimeClasspath)
                    val moduleInfoCp = moduleInfo.moduleInfoClasspath

                    val runtimeModulePath = tasks.register("runtimeModulePath", RuntimeModulePath::class.java) {
                        it.classpath.from(runtimeClasspath)
                        it.inferredModulesFile.set(moduleInfo.inferredModulesFile)
                        it.outputDirectory.set(layout.buildDirectory.dir("jvm/module-path"))
                    }

                    val sourceSet = extensions.getByType(SourceSetContainer::class.java).getByName("main")
                    sourceSet.output.dir(moduleInfoCp)

                    app.runtimeModulePath.from(jarTask.map { it.archiveFile })
                    app.runtimeModulePath.from(runtimeModulePath.map { it.outputDirectory.asFileTree.matching { it.include("*.jar") } })

                    JvmComponentBasePlugin.parallelTests(target)
                }
            }
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val baseRules = ComponentBasePlugin.applyRules(builder)

                val jvmRules = JvmComponentBasePlugin.applyRules(builder)
                jvmRules.jvmTargets.forEachInstance<MutableJvmApplication> { app ->
                    app.targetJvmVersion.convention(Versions.apps.jvm.version)
                }

                JvmSingleComponentBasePlugin.applyRules(builder)

                val appRules = ApplicationBasePlugin.applyRules(builder)
                builder.product.forEachInstance<MutableJvmApplication> { app ->
                    baseRules.realizedTargets.forEachInstance<RealizedJvmTarget> { target ->
                        applyRules(builder, app, target)
                    }

                    appRules.distributions.forEachInstance<HasEmbeddedJvm> { dist ->
                        println("-> embedded dist: $dist")
                        val embeddedJvmTask = builder.project.tasks.register("embeddedJvm", EmbeddedJvmLauncher::class.java) { t ->
                            t.imageDirectory.set(project.layout.buildDirectory.dir("embedded-jvm"))
                            t.module.set(app.module.name)
                            t.modulePath.from(app.runtimeModulePath)
                            val toolchainService = project.extensions.getByType(JavaToolchainService::class.java)
                            val launcher = toolchainService.launcherFor { spec ->
                                spec.languageVersion.set(app.targetJvmVersion.map { JavaLanguageVersion.of(it) })
                            }
                            t.jlinkPath.set(launcher.map { it.executablePath.asFile.toPath().parent.resolve("jlink").pathString })
                        }
                        dist.withImage {
                            includeDir("jvm", embeddedJvmTask.flatMap { task -> task.imageDirectory })
                        }
                        dist.javaLauncherPath.set("jvm/bin/java")
                    }
                }

                DefaultRules
            }
        }

        fun applyRules(builder: ComponentBasePlugin.Builder, app: MutableJvmApplication, target: RealizedJvmTarget): TargetRules {
            return target.apply {
                val appRules = ApplicationBasePlugin.applyRules(builder, target)
                val mainFunction = app.mainClass.map { DeclaredMainClass(it) as JvmAppEntryPoint }.orElse(appRules.applicationMainFunction.map { DiscoveredEntryPoint(it) })
                val productionClasses = builder.project.objects.fileCollection()
                target.compilations.forEach { compilation ->
                    productionClasses.from(compilation.kotlin.output.classesDirs)
                }
                builder.componentRegistry.registerNestedIfNotAlready(RealizedJvmApplication(mainFunction, productionClasses))
                DefaultTargetRules(mainFunction, productionClasses)
            }
        }

        interface Rules

        private object DefaultRules : Rules

        interface TargetRules {
            val mainFunction: Provider<JvmAppEntryPoint>
            val productionClasses: FileCollection
        }

        private class DefaultTargetRules(override val mainFunction: Provider<JvmAppEntryPoint>, override val productionClasses: FileCollection) : TargetRules
    }
}