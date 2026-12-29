package net.rubygrapefruit.file

/**
 * An entry point into the local file system.
 */
interface FileSystem {
    /**
     * The current directory of this process.
     */
    val currentDirectory: Directory

    /**
     * The current user's home directory.
     */
    val userHomeDirectory: Directory

    /**
     * Creates a [Directory] with the given path. Note: does not check whether the file exists or is a regular file.
     */
    fun dir(path: ElementPath): Directory

    /**
     * Creates a [RegularFile] with the given path. Note: does not check whether the file exists or is a regular file.
     */
    fun file(path: ElementPath): RegularFile

    companion object {
        val local: FileSystem get() = fileSystem
    }
}

internal expect val fileSystem: FileSystem
