package net.rubygrapefruit.plugins.app.internal

interface HasMainSource : HasPlatformTarget {
    val main: HasDependencies
}