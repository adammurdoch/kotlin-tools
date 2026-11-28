package net.rubygrapefruit.cli.parser

import net.rubygrapefruit.cli.terminal.Output

internal class DefaultRequiredOption<OUT>(
    private val flags: List<String>,
    private val names: List<String>,
    private val type: StringTypeInternal<OUT>,
    private val summary: String?,
    private val valueName: String
) : AbstractParser<OUT>(), Option<OUT> {
    private val expecting = "option " + flags.maxBy { it.length }

    override fun usage(): UsageInternal {
        return OptionUsage()
    }

    override fun completion(): Completion {
        return OptionCompletion()
    }

    override fun edges(consumer: (ParseEdge) -> Unit) {
        consumer(OptionEdgeWithValue(flags, names, expecting, type))
    }

    private inner class OptionUsage : UsageInternal.OptionUsage {
        override fun writeTo(quoted: Boolean, output: Output) {
            writeChoices(quoted, output, flags) { flag ->
                output.write("$flag <$valueName>")
            }
        }

        override fun writeOptionUsageTo(output: Output) {
            writeList(output, flags) { flag ->
                output.write("$flag <$valueName>")
            }
        }

        override fun writeOptionSummaryTo(output: Output) {
            output.writeNullable(summary)
        }
    }

    private inner class OptionCompletion : Completion {
        override fun options(visitor: (Completion.OptionCompletion) -> Unit) {
            visitor(Completion.OptionCompletion(flags))
        }
    }
}