package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.JvmModule
import org.gradle.api.provider.Provider

interface HasJvmTarget : HasTarget {
    val module: JvmModule

    val targetJvmVersion: Provider<Int>
}