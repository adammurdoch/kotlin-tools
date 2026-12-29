package net.rubygrapefruit.file

import net.rubygrapefruit.file.fixtures.AbstractFileTest
import java.io.File
import kotlin.io.path.pathString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JvmExtensionsTest : AbstractFileTest() {
    @Test
    fun `can convert RegularFile to absolute Java File`() {
        val element = fixture.file("file.txt")
        val file = element.file()
        assertEquals(element.absolutePath, file.absolutePath)
        assertTrue(file.isAbsolute)
    }

    @Test
    fun `can convert RegularFile to absolute Java Path`() {
        val element = fixture.file("file.txt")
        val path = element.path()
        assertEquals(element.absolutePath, path.pathString)
        assertTrue(path.isAbsolute)
    }

    @Test
    fun `can convert relative Java File to ElementPath`() {
        val element = fileSystem.currentDirectory.file("file.txt")
        val file = File("file.txt")
        val filePath = file.elementPath()
        assertEquals(element.absolutePath, filePath.absolutePath)
    }

    @Test
    fun `can convert absolute Java File to ElementPath`() {
        val element = fileSystem.currentDirectory.file("file.txt")
        val file = File("file.txt").absoluteFile
        val filePath = file.elementPath()
        assertEquals(element.absolutePath, filePath.absolutePath)
    }

    @Test
    fun `can convert relative Java File to Directory`() {
        val element = fileSystem.currentDirectory.dir("dir")
        val file = File("dir")
        val dir = file.dir()
        assertEquals(element.absolutePath, dir.absolutePath)
    }

    @Test
    fun `can convert relative Java File to RegularFile`() {
        val element = fileSystem.currentDirectory.file("file")
        val file = File("file")
        val regularFile = file.file()
        assertEquals(element.absolutePath, regularFile.absolutePath)
    }

    @Test
    fun `can convert relative Java Path to ElementPath`() {
        val element = fileSystem.currentDirectory.file("file.txt")
        val path = File("file.txt").toPath()
        val filePath = path.elementPath()
        assertEquals(element.absolutePath, filePath.absolutePath)
    }

    @Test
    fun `can convert relative Java Path to Directory`() {
        val element = fileSystem.currentDirectory.dir("dir")
        val path = File("dir").toPath()
        val dir = path.dir()
        assertEquals(element.absolutePath, dir.absolutePath)
    }

    @Test
    fun `can convert relative Java Path to RegularFile`() {
        val element = fileSystem.currentDirectory.file("file")
        val path = File("file").toPath()
        val regularFile = path.file()
        assertEquals(element.absolutePath, regularFile.absolutePath)
    }
}