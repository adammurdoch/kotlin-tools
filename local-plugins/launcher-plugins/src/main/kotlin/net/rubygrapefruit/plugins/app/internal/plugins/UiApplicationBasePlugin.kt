package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.BuildType
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.tasks.AppIcon
import net.rubygrapefruit.plugins.app.internal.tasks.InfoPlist
import net.rubygrapefruit.plugins.app.internal.tasks.ReleaseDistribution
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Provider

class UiApplicationBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply(ApplicationBasePlugin::class.java)
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            val appRules = ApplicationBasePlugin.applyRules(builder)
            val unsignedDistributions = DefaultProducer<HasUnsignedUiBundle>()

            builder.product.expectIsInstance<_, DefaultUiApplication> { app ->
                val project = builder.project
                app.iconFile.set(project.layout.projectDirectory.file("src/main/Icon1024.png"))

                app.notarizationProfileName.set(project.envVar("APP_NOTARIZATION_PROFILE"))
                app.signingIdentity.set(project.envVar("APP_SIGNING_IDENTITY"))

                val infoPlistTask = project.tasks.register("infoPlist", InfoPlist::class.java) {
                    it.plistFile.set(project.layout.buildDirectory.file("app/Info.plist"))
                    it.bundleName.set(app.capitalizedAppName)
                    it.bundleIdentifier.set(app.capitalizedAppName)
                    it.executableName.set(app.capitalizedAppName)
                    it.iconName.set(app.iconName)
                }

                val iconTask = project.tasks.register("appIcon", AppIcon::class.java) {
                    it.outputIconSet.set(project.layout.buildDirectory.dir("app/app.iconset"))
                    it.outputIcon.set(project.layout.buildDirectory.file("app/app.icns"))
                    it.sourceIcon.set(app.iconFile)
                }

                unsignedDistributions.forEach { dist ->
                    val capitalizedAppName = app.capitalizedAppName
                    dist.rootDirPath.set(capitalizedAppName.map { "$it.app/Contents" })
                    dist.launcherFilePath.set(capitalizedAppName.map { "MacOS/$it" })
                    dist.withImage {
                        includeFile("Info.plist", infoPlistTask.flatMap { it.plistFile })
                        includeFile(
                            app.iconName.map { "Resources/$it" },
                            iconTask.flatMap {
                                if (it.sourceIcon.get().asFile.exists()) {
                                    it.outputIcon
                                } else {
                                    null
                                }
                            })
                    }

                    appRules.incomingDistributions.register(dist)
                    if (dist.buildType == BuildType.Release) {
                        val releaseDist = app.distributionContainer.add(
                            "release",
                            false,
                            true,
                            dist.canBuildOnHostMachine,
                            dist.targetMachine,
                            dist.buildType,
                            DefaultReleaseDistribution::class.java,
                            ReleaseDistribution::class.java
                        )
                        releaseDist.rootDirPath.set(dist.rootDirPath)
                        releaseDist.launcherFilePath.set(dist.launcherFilePath)
                        releaseDist.distTask.configure { t ->
                            t.unsignedImage.set(dist.outputs.imageDirectory)
                            t.signingIdentity.set(app.signingIdentity)
                            t.notarizationProfileName.set(app.notarizationProfileName)
                        }
                        appRules.incomingDistributions.register(releaseDist)
                    }
                }
            }

            return DefaultRules(unsignedDistributions)
        }

        private fun Project.envVar(name: String): Provider<String> {
            return providers.environmentVariable(name)
        }
    }

    interface Rules {
        val incomingUnsignedDistributions: Consumer<HasUnsignedUiBundle>
    }

    private class DefaultRules(override val incomingUnsignedDistributions: Consumer<HasUnsignedUiBundle>) : Rules
}
