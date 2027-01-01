package net.rubygrapefruit.file

/**
 * Represents an element in the file system.
 */
sealed interface FileSystemElement : HasPath {
    /**
     * Returns the parent of this element, or null if this element is the root of the file system
     */
    val parent: Directory?

    /**
     * Returns a snapshot of the current metadata of this element. Does not follow symlinks.
     */
    fun metadata(): Result<ElementMetadata>

    /**
     * Returns a snapshot of the current permissions of this element. Does not follow symlinks.
     *
     * @throws FileSystemException When this element does not support [FileSystemCapability.PosixPermissions].
     */
    @Throws(FileSystemException::class)
    fun posixPermissions(): PosixPermissions

    /**
     * Sets the permissions of this element. When this element is a symlink, the permissions of the symlink itself are changed.
     *
     * @throws FileSystemException When this element does not support both [FileSystemCapability.PosixPermissions] and [FileSystemCapability.SetSymLinkPosixPermissions].
     */
    @Throws(FileSystemException::class)
    fun setPermissions(permissions: PosixPermissions)

    /**
     * Does this file system element have the given capability?
     */
    fun supports(capability: FileSystemCapability): Boolean
}
