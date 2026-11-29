package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.JvmLibrary
import net.rubygrapefruit.plugins.app.internal.DefaultJvmLibrary
import net.rubygrapefruit.plugins.app.internal.DefaultTopLevelJvmLibrary
import net.rubygrapefruit.plugins.app.internal.JvmModuleRegistry
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.type
import net.rubygrapefruit.plugins.app.internal.componentRegistry
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.SourceSetContainer
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

class JvmLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("java-library")
            plugins.apply("org.jetbrains.kotlin.jvm")
            plugins.apply(LibraryBasePlugin::class.java)

            type.apply(project)

            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(JvmComponentBasePlugin::class.java)

            val lib = extensions.create(
                JvmLibrary::class.java,
                "library",
                DefaultTopLevelJvmLibrary::class.java,
                "main",
                "test"
            ) as DefaultJvmLibrary
            componentRegistry.register(lib)

            JvmComponentBasePlugin.addApiConstraints(this, "api")

            val runtimeClasspath = configurations.getByName("runtimeClasspath")
            val apiConfig = configurations.getByName("api")

            val apiClasspath = configurations.create("apiClasspath")
            apiClasspath.extendsFrom(apiConfig)

            val classesDir = files(tasks.named("compileKotlin", KotlinCompile::class.java).map { it.destinationDirectory })

            val moduleInfoCp = extensions.getByType(JvmModuleRegistry::class.java)
                .inspectClassPathsFor(lib.module, classesDir, apiClasspath, runtimeClasspath)
                .moduleInfoClasspath

            val sourceSet = extensions.getByType(SourceSetContainer::class.java).getByName("main")
            sourceSet.output.dir(moduleInfoCp)

            JvmComponentBasePlugin.parallelTests(this)
        }
    }

    companion object {
        val schema = Schemas.create(ComponentBasePlugin.schema)
        val type = schema.type<JvmLibrary>()
    }
}