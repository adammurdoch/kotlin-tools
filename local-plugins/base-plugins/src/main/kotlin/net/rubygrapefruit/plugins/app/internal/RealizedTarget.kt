package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinTarget

sealed class RealizedTarget {
    abstract val kotlin: KotlinTarget
    abstract val target: HasTarget

    val compilations: Producer<RealizedCompilation>
        field = ReplayingProducer<RealizedCompilation>()

    val incomingCompilations: Consumer<RealizedCompilation>
        get() = compilations
}