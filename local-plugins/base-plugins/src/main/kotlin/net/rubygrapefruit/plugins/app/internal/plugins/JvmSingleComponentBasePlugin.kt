package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.HasJvmTarget
import net.rubygrapefruit.plugins.app.internal.RealizedJvmTarget
import net.rubygrapefruit.plugins.app.internal.apply
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import kotlin.math.max

class JvmSingleComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.jvm")
            plugins.apply(ComponentBasePlugin::class.java)
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                JvmComponentBasePlugin.applyRules(builder)

                // Run tests in parallel
                project.tasks.named("test", Test::class.java) {
                    it.maxParallelForks = max(1, Runtime.getRuntime().availableProcessors() / 3)
                }

                DefaultRules
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.() -> HasJvmTarget) {
            ComponentBasePlugin.start(project) { rules ->
                val product = factory()
                rules.incomingPlatforms.register(product)
                val kotlin = project.extensions.getByType(KotlinJvmProjectExtension::class.java)
                rules.incomingRealizedTargets.register(RealizedJvmTarget(kotlin.target, product))
                product
            }
        }
    }

    interface Rules

    private object DefaultRules : Rules
}