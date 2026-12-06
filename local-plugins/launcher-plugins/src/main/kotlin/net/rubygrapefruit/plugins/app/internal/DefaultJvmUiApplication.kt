package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.Dependencies
import net.rubygrapefruit.plugins.app.JvmModule
import net.rubygrapefruit.plugins.app.JvmUiApplication
import net.rubygrapefruit.plugins.app.extensions.ProductComposition
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.Directory
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import org.gradle.api.tasks.Nested
import javax.inject.Inject

abstract class DefaultJvmUiApplication @Inject constructor(
    objects: ObjectFactory,
    providers: ProviderFactory,
    project: Project
) : DefaultUiApplication(objects, providers, project), MutableJvmApplication, JvmUiApplication, PlatformContribution, HasTests, HasMainSource, HasMainFunction, ProductComposition,
    HasJvmSourceSets {
    override val main = DefaultJvmSourceSet("main", generatedSource, generatedResources)
    override val test: HasDependencies = DefaultHasDependencies("test")
    override val runtimeModulePath: ConfigurableFileCollection = objects.fileCollection()
    private val composition = JvmTargetComposition()

    @get:Nested
    abstract override val module: JvmModule

    override val kspConfigurationName: String
        get() = "ksp"

    override val kspTaskName: String
        get() = "kspKotlin"

    override fun dependencies(config: Dependencies.() -> Unit) {
        main.dependencies.config()
    }

    override fun test(config: Dependencies.() -> Unit) {
        test.dependencies.config()
    }

    override fun visitOtherSourceSets(visitor: (HasJvmSourceSets.JvmSourceSetDefinition) -> Unit) {
        composition.sourceSets.forEach(visitor)
    }

    override fun jvm(config: ProductComposition.TargetComposition.() -> Unit) {
        composition.config()
    }

    private class JvmTargetComposition : ProductComposition.TargetComposition {
        val sourceSets = mutableListOf<HasJvmSourceSets.JvmSourceSetDefinition>()

        override fun addGeneratedSourceSet(name: String, srcDir: Provider<Directory>) {
            sourceSets.add(HasJvmSourceSets.JvmSourceSetDefinition(name, srcDir))
        }
    }
}