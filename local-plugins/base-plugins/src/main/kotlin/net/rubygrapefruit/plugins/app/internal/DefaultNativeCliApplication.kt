package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.Dependencies
import net.rubygrapefruit.plugins.app.NativeCliApplication
import net.rubygrapefruit.plugins.app.NativeComponent
import net.rubygrapefruit.plugins.app.internal.component.ObjectSink
import org.gradle.api.Project
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ProviderFactory
import javax.inject.Inject

abstract class DefaultNativeCliApplication @Inject constructor(
    private val componentRegistry: MultiPlatformComponentRegistry,
    objects: ObjectFactory,
    providers: ProviderFactory,
    platforms: ObjectSink<PlatformContribution>,
    project: Project
) : MutableMultiPlatformApplication, NativeCliApplication, HasTargets {
    private val appTargets = NativeApplicationTargets(objects, platforms, generatedSource)

    override val distributionContainer = DistributionContainer(project.tasks, objects, providers)

    override fun visitOtherPlatforms(visitor: (PlatformContribution) -> Unit) {
        appTargets.visitOtherPlatforms(visitor)
    }

    override fun macOS(config: NativeComponent<Dependencies>.() -> Unit) {
        register(OperatingSystem.MacOS).config()
    }

    override fun nativeDesktop() {
        for (os in OperatingSystem.desktop) {
            register(os)
        }
    }

    private fun register(operatingSystem: OperatingSystem): DefaultOperatingSystemTargetApplication {
        componentRegistry.forOperatingSystem(operatingSystem)
        return appTargets.forOperatingSystem(operatingSystem)
    }

    override fun common(config: Dependencies.() -> Unit) {
        appTargets.common.main.dependencies.config()
    }

    override fun test(config: Dependencies.() -> Unit) {
        appTargets.common.test.dependencies.config()
    }
}
