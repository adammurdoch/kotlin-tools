package net.rubygrapefruit.plugins.app.internal

class DefaultBrowserLibrary : PlatformContribution, HasMainSource, HasBrowserTarget {
    override val main = DefaultHasDependencies("jsMain")
}