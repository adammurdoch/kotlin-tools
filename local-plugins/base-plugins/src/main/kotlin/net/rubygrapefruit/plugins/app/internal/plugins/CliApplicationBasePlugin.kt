package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.InstallDistribution
import java.io.File

class CliApplicationBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                builder.product.expectIsInstance<_, MutableApplication> { app ->
                    val installation = project.objects.newInstance(DefaultMutableInstallation::class.java)
                    app.localInstallation.set(installation)
                    app.installations.add(app.localInstallation)

                    val targetDirectory = File(System.getProperty("user.home"), "bin")
                    installation.installDirectory.fileProvider(app.appName.map { name -> targetDirectory.resolve("images/$name") })
                    installation.launcherFile.fileProvider(app.devDistribution.flatMap { dist ->
                        (dist as MutableDistribution).effectiveLauncherFilePath.map { path ->
                            targetDirectory.resolve("links/${path.substringAfterLast("/")}")
                        }
                    })

                    val install = project.tasks.register("install", InstallDistribution::class.java) { task ->
                        task.description = "Installs the application"
                        task.devDistribution.set(app.devDistribution.map { it.outputs })
                        task.releaseDistribution.set(app.releaseDistribution.map { it.outputs })
                        task.targetImageDirectory.set(installation.installDirectory)
                        task.targetLauncherLink.set(installation.launcherFile)
                    }
                    installation.imageOutputDirectory.set(install.flatMap { it.targetImageDirectory })
                    installation.launcherOutputFile.set(install.flatMap { it.targetLauncherLink })
                }

                DefaultRules
            }
        }

        interface Rules

        private object DefaultRules : Rules
    }
}