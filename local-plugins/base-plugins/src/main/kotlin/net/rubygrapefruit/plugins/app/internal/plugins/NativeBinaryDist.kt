package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.NativeBinary
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskProvider

internal class NativeBinaryDist(
    private val app: DefaultJvmCliApplication,
    private val mainFunction: Provider<JvmAppEntryPoint>,
    private val project: Project
) : Consumer<HasLauncherExecutable> {
    private var nativeBinary: TaskProvider<NativeBinary>? = null

    override fun register(value: HasLauncherExecutable) {
        value.launcherFilePath.set(app.appName.map { appName -> NativeMachine.current.exeName(appName) })
        val projectDirectory = project.layout.projectDirectory
        value.launcherFile.set(nativeBinary().flatMap { task -> task.launcherFile.map { projectDirectory.file(NativeMachine.current.exeName(it.asFile.absolutePath)) } })
    }

    private fun nativeBinary(): TaskProvider<NativeBinary> {
        if (nativeBinary == null) {
            nativeBinary = project.tasks.registering<NativeBinary>("nativeBinary") {
                launcherFile.set(project.layout.buildDirectory.file("native-binary/launcher"))
                module.set(app.module.name)
                mainClass.set(mainFunction.map { it.ownerJvmClassName() })
                javaVersion.set(app.targetJvmVersion)
                modulePath.from(app.runtimeModulePath)
            }
        }
        return nativeBinary!!
    }
}