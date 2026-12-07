package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.JvmModule
import net.rubygrapefruit.plugins.app.LibraryDependencies
import net.rubygrapefruit.plugins.app.PluginBundle
import net.rubygrapefruit.plugins.app.internal.component.MutableComponent
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension

internal abstract class DefaultPluginBundle(
    private val pluginDevExtension: GradlePluginDevelopmentExtension
) : PluginBundle, MutableComponent, TopLevelJvmComponent, HasPlatformTarget, HasMainSource {
    abstract override val targetJvmVersion: Property<Int>

    @get:Nested
    abstract override val module: JvmModule

    override val main = DefaultLibrarySourceSet("main", generatedSource)

    override val kspConfigurationName: String
        get() = "ksp"

    override fun plugin(id: String, implementation: String) {
        val pluginDeclaration = pluginDevExtension.plugins.create(id)
        pluginDeclaration.id = id
        pluginDeclaration.implementationClass = implementation
    }

    override fun dependencies(config: LibraryDependencies.() -> Unit) {
        main.dependencies.config()
    }
}