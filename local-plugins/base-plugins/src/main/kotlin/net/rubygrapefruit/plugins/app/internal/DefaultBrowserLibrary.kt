package net.rubygrapefruit.plugins.app.internal

class DefaultBrowserLibrary : HasBrowserTarget, HasMainSource {
    override val main = DefaultHasDependencies("jsMain")
}