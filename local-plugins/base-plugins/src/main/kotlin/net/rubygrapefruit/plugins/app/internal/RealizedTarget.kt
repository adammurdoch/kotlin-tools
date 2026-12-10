package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinTarget

sealed interface RealizedTarget {
    val kotlin: KotlinTarget
    val target: HasTarget
}