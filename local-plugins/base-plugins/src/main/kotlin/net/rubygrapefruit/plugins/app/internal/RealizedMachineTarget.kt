package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

class RealizedMachineTarget(override val kotlin: KotlinNativeTarget, override val target: HasMachineTarget) : RealizedTarget()
