package net.rubygrapefruit.file

import java.io.File

/**
 * Converts this JVM [File] to an [ElementPath]
 */
fun File.elementPath(): ElementPath = toPath().elementPath()

/**
 * Converts this JVM file to a `Directory`
 */
fun File.dir(): Directory = toPath().dir()

/**
 * Converts this JVM file to a `RegularFile`
 */
fun File.file(): RegularFile = toPath().file()
