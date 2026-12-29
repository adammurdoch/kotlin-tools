package net.rubygrapefruit.file

import java.nio.file.Path

/**
 * Converts this JVM [Path] to an [ElementPath]
 */
fun Path.elementPath(): ElementPath = JvmElementPath(toAbsolutePath().normalize())

/**
 * Converts this JVM [Path] to a [Directory]
 */
fun Path.dir(): Directory = JvmDirectory(toAbsolutePath().normalize())

/**
 * Converts this JVM [Path] to a [RegularFile]
 */
fun Path.file(): RegularFile = JvmRegularFile(toAbsolutePath().normalize())
