package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation

class RealizedCompilation(val kotlin: KotlinCompilation<*>, val target: HasTarget, val kspTaskName: String)
