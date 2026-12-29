package net.rubygrapefruit.file

import net.rubygrapefruit.file.fixtures.AbstractFileTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FileSystemTest : AbstractFileTest() {
    @Test
    fun `can query home and current directories`() {
        assertNotNull(FileSystem.local.currentDirectory)
        assertNotNull(FileSystem.local.userHomeDirectory)
    }

    @Test
    fun `can create directory using path`() {
        val path = fixture.testDir.path.resolve("dir")
        val dir = fileSystem.dir(path)
        assertEquals(path, dir.path)
    }

    @Test
    fun `can create file using path`() {
        val path = fixture.testDir.path.resolve("file")
        val file = fileSystem.file(path)
        assertEquals(path, file.path)
    }
}