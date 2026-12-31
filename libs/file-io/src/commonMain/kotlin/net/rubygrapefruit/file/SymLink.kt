package net.rubygrapefruit.file

/**
 * A symlink in the file system.
 */
interface SymLink : FileSystemElement {
    override val parent: Directory

    /**
     * Reads the symlink's target.
     *
     * @throws SymlinkPermissionException When the current process does not have permission to read the symlink.
     * @throws FileSystemException When this symlink does not support [FileSystemCapability.ReadSymlink].
     * @throws FileSystemException When the symlink cannot be read for some other reason.
     */
    @Throws(FileSystemException::class)
    fun readSymLink(): String

    /**
     * Resolves this symlink to its target element. Follows symlinks to reach something that is not a symlink
     *
     * Note that this method can still be called when this symlink does not support [FileSystemCapability.ReadSymlink].
     */
    fun resolve(): Result<ElementSnapshot> {
        var current = this
        while (true) {
            val path = current.readSymLink()
            val target = current.parent.path.resolve(path)
            val snapshot = target.snapshot()
            if (snapshot is Success && snapshot.get().metadata is SymlinkMetadata) {
                current = parent.symLink(target.absolutePath)
            } else {
                return snapshot
            }
        }
    }

    /**
     * Creates a symlink or updates its target.
     *
     * Note that this method is not guaranteed to be atomic.
     */
    @Throws(FileSystemException::class)
    fun writeSymLink(target: String)
}