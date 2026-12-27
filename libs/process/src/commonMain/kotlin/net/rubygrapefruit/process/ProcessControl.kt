package net.rubygrapefruit.process

import kotlinx.io.RawSink
import kotlinx.io.RawSource
import net.rubygrapefruit.file.Directory

internal sealed interface StdOutTarget {
    object Inherit : StdOutTarget
    object RedirectToStdErr : StdOutTarget
    object Pipe : StdOutTarget
}

internal class ProcessStartSpec(
    val commandLine: List<String>,
    val directory: Directory?,
    val stdout: StdOutTarget,
    val receiveStdin: Boolean,
    val checkExitCode: Boolean
)

internal interface ProcessControl {
    val stdout: RawSource

    val stdin: RawSink

    fun waitFor(): Int
}

internal expect fun start(spec: ProcessStartSpec): ProcessControl
