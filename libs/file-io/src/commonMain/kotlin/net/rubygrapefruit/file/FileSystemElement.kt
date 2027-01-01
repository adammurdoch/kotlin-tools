package net.rubygrapefruit.file

/**
 * Represents a live element in the file system.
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
     * Returns a snapshot of the current permissions of this element.
     * When this is a [SymLink], returns the permissions of the symlink itself, rather than the permissions of the symlink's target.
     *
     * @throws FileSystemException When this element does not support [FileSystemCapability.PosixPermissions].
     */
    @Throws(FileSystemException::class)
    fun posixPermissions(): PosixPermissions

    /**
     * Sets the permissions of this element.
     * When this is a [SymLink], sets the permissions of the symlink itself, rather than the permissions of the symlink's target.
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
