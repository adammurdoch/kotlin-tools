package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinTarget

class RealizedMachineTarget(override val kotlin: KotlinTarget, override val target: HasMachineTarget): RealizedTarget()
