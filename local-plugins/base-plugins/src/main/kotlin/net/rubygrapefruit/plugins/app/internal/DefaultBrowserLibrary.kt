package net.rubygrapefruit.plugins.app.internal

class DefaultBrowserLibrary : PlatformContribution, HasBrowserTarget {
    override val main = DefaultHasDependencies("jsMain")
}