package net.rubygrapefruit.plugins.app.internal

interface HasMainSource : PlatformContribution {
    val main: HasDependencies
}