package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.internal.component.ObjectSink
import org.gradle.api.file.Directory
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.SetProperty

class NativeApplicationTargets(
    private val objects: ObjectFactory,
    private val platforms: ObjectSink<PlatformContribution>,
    generatedSource: SetProperty<Directory>
) {
    private val commonMain = DefaultSourceSet("commonMain", generatedSource)
    private val commonTest = DefaultHasDependencies("commonTest")
    val common = DefaultPlatformContribution(commonMain, commonTest)
    private val osComponents = mutableMapOf<OperatingSystem, DefaultOperatingSystemTargetApplication>()

    fun otherPlatforms(): List<PlatformContribution> {
        // The others are registered via an ObjectSink
        return listOf(common)
    }

    fun forOperatingSystem(operatingSystem: OperatingSystem): DefaultOperatingSystemTargetApplication {
        return osComponents.getOrPut(operatingSystem) {
            val component = objects.newInstance(DefaultOperatingSystemTargetApplication::class.java, operatingSystem)
            platforms.register(component)
            component
        }
    }
}