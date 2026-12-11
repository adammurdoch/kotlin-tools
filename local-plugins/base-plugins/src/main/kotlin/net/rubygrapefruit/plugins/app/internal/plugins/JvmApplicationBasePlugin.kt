package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.RuntimeModulePath
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

class JvmApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.jvm")
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(ApplicationBasePlugin::class.java)
            plugins.apply(JvmComponentBasePlugin::class.java)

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

//                each<ApplicationMainFunction> {
//                    derive { function, app ->
//                        val mainFunction = app.mainClass.map { DeclaredMainClass(it) as JvmAppEntryPoint }.orElse(function.mainFunction.map { DiscoveredEntryPoint(it) })
//                        registerSibling(RealizedJvmApplication(mainFunction))
//                    }
//                }
            }
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            val baseRules = ComponentBasePlugin.applyRules(builder)

            val jvmRules = JvmComponentBasePlugin.applyRules(builder)
            jvmRules.jvmTargets.forEachInstance<MutableJvmApplication> { app ->
                app.targetJvmVersion.convention(Versions.apps.jvm.version)
            }

            JvmSingleComponentBasePlugin.applyRules(builder)

            ApplicationBasePlugin.applyRules(builder)
            builder.product.forEachInstance<MutableJvmApplication> { app ->
                baseRules.realizedTargets.forEach { target ->
                    val appRules = ApplicationBasePlugin.applyRules(builder, target)
                    val mainFunction = app.mainClass.map { DeclaredMainClass(it) as JvmAppEntryPoint }.orElse(appRules.applicationMainFunction.map { DiscoveredEntryPoint(it) })
                    builder.componentRegistry.registerNestedIfNotAlready(RealizedJvmApplication(mainFunction))
                }
            }
        }
    }
}