package net.rubygrapefruit.plugins.app.internal

import org.gradle.api.provider.Provider

class RealizedJvmApplication(val mainFunction: Provider<JvmAppEntryPoint>)