package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.BuildType.Release
import org.gradle.api.Project
import org.gradle.api.attributes.Usage

abstract class NativeBinaries(private val project: Project) {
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
}