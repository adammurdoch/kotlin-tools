package net.rubygrapefruit.cli.parser

sealed interface Completion {
    fun options(visitor: (OptionCompletion) -> Unit) {
    }

    class OptionCompletion(val flags: List<String>)

    object Nothing : Completion
}