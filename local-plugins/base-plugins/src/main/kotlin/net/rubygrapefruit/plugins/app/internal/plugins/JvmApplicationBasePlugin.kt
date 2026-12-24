package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.RuntimeModulePath
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.FileCollection
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmExtension

class JvmApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply(JvmSingleComponentBasePlugin::class.java)
            plugins.apply(ApplicationBasePlugin::class.java)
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
                builder.product.expectIsInstance<_, MutableJvmApplication> { app ->
                    JvmComponentBasePlugin.addApiConstraints(project, "implementation")

                    val runtimeClasspath = project.configurations.getByName("runtimeClasspath")

                    val classesDir = project.extensions.getByType(KotlinJvmExtension::class.java).target.compilations.getByName("main").output.classesDirs

                    val moduleInfo = JvmModuleRegistry(project).inspectClassPathsFor(app.module, classesDir, null, runtimeClasspath)

                    val sourceSet = project.extensions.getByType(SourceSetContainer::class.java).getByName("main")
                    sourceSet.output.dir(moduleInfo.moduleInfoClasspath)

                    val runtimeModulePath = project.tasks.register("runtimeModulePath", RuntimeModulePath::class.java) {
                        it.classpath.from(runtimeClasspath)
                        it.inferredModulesFile.set(moduleInfo.inferredModulesFile)
                        it.outputDirectory.set(project.layout.buildDirectory.dir("jvm/module-path"))
                    }

                    val jarTask = project.tasks.named("jar", Jar::class.java)
                    app.runtimeModulePath.from(jarTask.map { it.archiveFile })
                    app.runtimeModulePath.from(runtimeModulePath.map { it.outputDirectory.asFileTree.matching { it.include("*.jar") } })

                    baseRules.realizedTargets.forEachInstance<RealizedJvmTarget> { target ->
                        applyRules(appRules, builder, app, target)
                    }

                    appRules.distributions.forEachInstance<HasEmbeddedJvm>(EmbeddedJvmDist(app, project))
                }

                DefaultRules
            }
        }

        private fun applyRules(appRules: ApplicationBasePlugin.Rules, builder: ComponentBasePlugin.Builder, app: MutableJvmApplication, target: RealizedJvmTarget): TargetRules {
            return target.apply {
                val appTargetRules = appRules.applyRules(target)
                val mainFunction = app.mainClass.map { DeclaredMainClass(it) as JvmAppEntryPoint }.orElse(appTargetRules.applicationMainFunction.map { DiscoveredEntryPoint(it) })

                val productionClasses = builder.project.objects.fileCollection()
                target.compilations.forEach { compilation ->
                    productionClasses.from(compilation.kotlin.output.classesDirs)
                }

                DefaultTargetRules(mainFunction, productionClasses)
            }
        }
    }

    interface Rules {
        fun applyRules(target: RealizedJvmTarget): TargetRules
    }

    private object DefaultRules : Rules {
        override fun applyRules(target: RealizedJvmTarget): TargetRules {
            return target.applied()
        }
    }

    interface TargetRules {
        val mainFunction: Provider<JvmAppEntryPoint>
        val productionClasses: FileCollection
    }

    private class DefaultTargetRules(override val mainFunction: Provider<JvmAppEntryPoint>, override val productionClasses: FileCollection) : TargetRules
}