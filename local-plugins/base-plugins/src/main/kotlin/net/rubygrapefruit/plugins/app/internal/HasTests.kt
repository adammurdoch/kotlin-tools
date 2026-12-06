package net.rubygrapefruit.plugins.app.internal

interface HasTests : HasPlatformTarget {
    val test: HasDependencies
}