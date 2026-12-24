package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.BuildType.Release
import org.gradle.api.Project
import org.gradle.api.attributes.Usage
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider

open class NativeBinaries(private val project: Project) {
    private val executables = DefaultProducer<RealizedNativeExecutable>()

    fun executable(executable: RealizedNativeExecutable) {
        executables.register(executable)
    }

    fun publishBinaries() {
        executables.forEach { executable ->
            if (executable.canBuildOnHost && executable.buildType == Release) {
                project.configurations.create("outgoingNativeBinary${executable.machine.alias}") {
                    it.attributes.attribute(Usage.USAGE_ATTRIBUTE, project.objects.named(Usage::class.java, "native-binary-${executable.machine.kotlinTarget}"))
                    it.isCanBeResolved = false
                    it.isCanBeConsumed = true
                    it.outgoing.artifact(executable.binaryFile)
                }
            }
        }
    }

    fun binaryFor(target: KotlinTargetMachine, notation: Any): Provider<RegularFile> {
        val nativeBinary = project.configurations.create("nativeBinaries${target.alias}") {
            it.attributes.attribute(
                Usage.USAGE_ATTRIBUTE,
                project.objects.named(Usage::class.java, "native-binary-${target.kotlinTarget}")
            )
            it.isCanBeResolved = true
            it.isCanBeConsumed = false
        }
        project.dependencies.add(nativeBinary.name, notation)
        return project.layout.file(nativeBinary.elements.map { it.first().asFile })
    }

    fun binaryFor(notation: Any): Provider<RegularFile> {
        return binaryFor(NativeMachine.current, notation)
    }
}