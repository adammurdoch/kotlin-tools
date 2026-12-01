package net.rubygrapefruit.plugins.app.internal

import org.gradle.api.provider.Provider

interface HasJvmTarget {
    val targetJvmVersion: Provider<Int>
}