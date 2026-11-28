package net.rubygrapefruit.cli.parser

import net.rubygrapefruit.cli.Runnable
import net.rubygrapefruit.cli.terminal.Output

internal class CompletionAction(private val appName: String, private val parser: ParserInternal<*>) : Runnable {
    override fun Runnable.Context.run() {
        run(output)
    }

    fun run(output: Output) {
        output.apply {
            writeLine("# Generated ZSH completion script")
            writeLine("# Use `source <this-script>` to enable completion for application '$appName'")

            val functionName = "_${appName}_complete"

            writeLine()
            writeLine("compdef $functionName $appName")

            writeLine()
            writeLine("function $functionName() {")

            write("  _arguments -C")
            parser.completion().options { option ->
                for (flag in option.flags) {
                    writeLine("  \\")
                    write("    ")
                    write(flag)
                }
            }
            writeLine()

            writeLine("}")
        }
    }
}