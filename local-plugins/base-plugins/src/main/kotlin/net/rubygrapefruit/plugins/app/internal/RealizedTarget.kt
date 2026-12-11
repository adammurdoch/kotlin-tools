package net.rubygrapefruit.plugins.app.internal

import org.jetbrains.kotlin.gradle.plugin.KotlinTarget

sealed class RealizedTarget : DefaultExtensible<RealizedTarget>() {
    abstract val kotlin: KotlinTarget
    abstract val target: HasTarget

    override val self: RealizedTarget
        get() = this

    val compilations: Producer<RealizedCompilation>
        field = ReplayingProducer<RealizedCompilation>()

    val incomingCompilations: Consumer<RealizedCompilation>
        get() = compilations
}