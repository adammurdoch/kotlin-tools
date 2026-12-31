package net.rubygrapefruit.file

enum class FileSystemCapability {
    /**
     * Can POSIX permission be queried or modified?
     */
    PosixPermissions,

    /**
     * Can POSIX permissions be modified on a symlink (rather than the target of the symlink)?
     */
    SetSymLinkPosixPermissions,

    /**
     * Can the target of a symlink be read?
     */
    ReadSymlink,

    ResolveSymlinkWithMissingTarget
}