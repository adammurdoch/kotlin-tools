package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinTarget

class RealizedJvmTarget(override val kotlin: KotlinTarget, override val target: HasJvmTarget) : RealizedTarget()