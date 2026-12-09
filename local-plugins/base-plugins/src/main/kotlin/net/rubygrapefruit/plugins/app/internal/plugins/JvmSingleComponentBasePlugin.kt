package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.RealizedJvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmSingleComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            val jvmRules = JvmComponentBasePlugin.applyRules(builder)
            val kotlin = builder.project.extensions.getByType(KotlinJvmProjectExtension::class.java)
            jvmRules.jvmTargets.forEach { target ->
                jvmRules.realizedTargets.register(RealizedJvmTarget(kotlin.target, target))
            }
        }
    }
}