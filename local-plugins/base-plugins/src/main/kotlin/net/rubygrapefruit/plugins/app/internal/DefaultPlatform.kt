package net.rubygrapefruit.plugins.app.internal

class DefaultPlatform(
    override val main: HasDependencies,
    override val test: HasDependencies
) : HasPlatformTarget, HasMainSource, HasTests
