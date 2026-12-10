package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.HasJvmTarget
import net.rubygrapefruit.plugins.app.internal.RealizedJvmTarget
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmSingleComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            JvmComponentBasePlugin.applyRules(builder)
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.() -> HasJvmTarget) {
            ComponentBasePlugin.start(project) { platformContributions, realizedTargets ->
                val product = factory()
                platformContributions.register(product)
                val kotlin = project.extensions.getByType(KotlinJvmProjectExtension::class.java)
                realizedTargets.register(RealizedJvmTarget(kotlin.target, product))
                product
            }
        }
    }
}