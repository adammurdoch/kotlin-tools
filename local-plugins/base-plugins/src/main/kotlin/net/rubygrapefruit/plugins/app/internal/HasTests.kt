package net.rubygrapefruit.plugins.app.internal

interface HasTests : PlatformContribution {
    val test: HasDependencies
}