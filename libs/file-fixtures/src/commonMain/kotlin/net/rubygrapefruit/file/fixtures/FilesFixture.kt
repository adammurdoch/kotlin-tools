package net.rubygrapefruit.file.fixtures

import net.rubygrapefruit.file.*

class FilesFixture {
    val testDir by lazy {
        val baseDir = FileSystem.local.currentDirectory.dir("build/test files")
        baseDir.createDirectories()
        baseDir.createTemporaryDirectory()
    }

    fun cleanup() {
        // Try to reset the test file permissions
        if (testDir.supports(FileSystemCapability.PosixPermissions)) {
            testDir.visitTopDown {
                when (type) {
                    ElementType.Directory -> toDir().setPermissions(PosixPermissions.readWriteDirectory)
                    ElementType.SymLink -> {
                        val element = toSymLink()
                        if (element.supports(FileSystemCapability.SetSymLinkPosixPermissions)) {
                            element.setPermissions(PosixPermissions.readWriteFile)
                        }
                    }

                    ElementType.RegularFile -> toFile().setPermissions(PosixPermissions.readWriteFile)
                    ElementType.Other -> {}
                }
            }
        }

        testDir.deleteRecursively()
    }

    operator fun invoke(builder: DirFixture.() -> Unit) {
        files(builder)
    }

    fun files(builder: DirFixture.() -> Unit) {
        builder(DirFixture(testDir))
    }

    /**
     * Creates a file.
     */
    fun file(name: String, content: String = "test"): RegularFile {
        val file = testDir.file(name)
        file.parent.createDirectories()
        file.writeText(content)
        return file
    }

    /**
     * Creates a symlink.
     */
    fun symlink(name: String, target: String): SymLink {
        val symLink = testDir.symLink(name)
        symLink.writeSymLink(target)
        return symLink
    }

    /**
     * Creates a directory.
     */
    fun dir(name: String, builder: DirFixture.() -> Unit = {}): Directory {
        val dir = testDir.dir(name)
        dir.createDirectories()
        builder(DirFixture(dir))
        return dir
    }

    class DirFixture(val dir: Directory) {
        fun file(name: String, text: String = "test") {
            val file = dir.file(name)
            file.writeText(text)
        }

        fun dir(name: String, builder: DirFixture.() -> Unit = {}) {
            val subdir = dir.dir(name)
            subdir.createDirectories()
            builder(DirFixture(subdir))
        }

        fun symLink(name: String, path: String) {
            dir.symLink(name).writeSymLink(path)
        }
    }
}