package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.Dependencies
import net.rubygrapefruit.plugins.app.JvmCliApplication
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ProviderFactory
import javax.inject.Inject

abstract class DefaultJvmCliApplication @Inject constructor(
    objects: ObjectFactory,
    providers: ProviderFactory,
    project: Project
) : DefaultJvmComponent<Dependencies>("test"), MutableJvmApplication, JvmCliApplication, HasMainSource, HasMainFunction {
    override val distributionContainer = DistributionContainer(project.tasks, objects, providers)
    override val runtimeModulePath: ConfigurableFileCollection = objects.fileCollection()

    override val main: HasDependencies = DefaultJvmSourceSet("main", generatedSource, generatedResources)

    var launcher: JvmApplicationLauncher = JvmApplicationLauncher.Scripts

    override val kspConfigurationName: String
        get() = "ksp"

    override val kspTaskName: String
        get() = "kspKotlin"

    override fun embeddedJvm() {
        launcher = JvmApplicationLauncher.EmbeddedJvm
    }

    override fun nativeBinary() {
        launcher = JvmApplicationLauncher.NativeBinary
    }

    override fun dependencies(config: Dependencies.() -> Unit) {
        main.dependencies.config()
    }
}