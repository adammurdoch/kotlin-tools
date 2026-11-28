package net.rubygrapefruit.cli.parser

import net.rubygrapefruit.cli.terminal.Output

internal class AllOfParser<OUT>(
    private val parsers: List<ParserInternal<*>>,
    private val summary: String?,
    private val map: (List<ParseEdge.EndOfInput>) -> OUT
) : AbstractParser<OUT>() {

    override fun edges(consumer: (ParseEdge) -> Unit) {
        val elements = parsers.mapIndexed { index, element ->
            val edges = mutableListOf<ParseEdge>()
            element.edges(edges::add)
            ElementNode(index, edges)
        }
        ElementNodes(elements, 0, map).edges(consumer)
    }

    override fun usage(): UsageInternal {
        return AllOfUsage()
    }

    override fun completion(): Completion {
        return AllOfCompletion()
    }

    private inner class AllOfUsage : UsageInternal {
        private val usages = parsers.map { it.usage() }

        override val isEmpty: Boolean
            get() = usages.isEmpty()

        override fun options(): List<UsageInternal.OptionUsage> {
            return usages.flatMap { it.options() }
        }

        override fun positionals(): List<UsageInternal.PositionalUsage> {
            return usages.flatMap { it.positionals() }
        }

        override fun writeTo(quoted: Boolean, output: Output) {
            if (usages.size == 1) {
                usages.first().writeTo(quoted, output)
            } else {
                usages.forEachIndexed { index, parser ->
                    if (index > 0) {
                        output.write(" ")
                    }
                    parser.writeTo(true, output)
                }
            }
        }

        override fun writeSummaryTo(output: Output) {
            output.writeNullable(summary)
        }
    }

    private inner class AllOfCompletion: Completion {
        private val completions = parsers.map { it.completion() }

        override fun options(visitor: (Completion.OptionCompletion) -> Unit) {
            for (completion in completions) {
                completion.options(visitor)
            }
        }
    }

    private class ElementNodes(val elements: List<ElementNode>, val positionalIndex: Int, val map: (List<ParseEdge.EndOfInput>) -> Any?) : ParseNode {
        fun next(element: ElementNode, next: ParseNode, newPositionalIndex: Int): ParseNode {
            val edges = mutableListOf<ParseEdge>()
            next.edges(edges::add)
            val newElement = ElementNode(element.index, edges)
            val newElements = elements.toMutableList()
            newElements[element.index] = newElement
            return ElementNodes(newElements, newPositionalIndex, map)
        }

        override fun edges(consumer: (ParseEdge) -> Unit) {
            var addPositional = false
            for (index in elements.indices) {
                val element = elements[index]
                var elementHasPositional = false
                var elementHasEndOfInput = false
                if (!addPositional && index == positionalIndex) {
                    addPositional = true
                }
                for (edge in element.edges) {
                    when (edge) {
                        is ParseEdge.Matcher -> {
                            if (edge.positional) {
                                if (addPositional) {
                                    consumer(ElementMatcher(element, edge, this))
                                    elementHasPositional = true
                                }
                            } else {
                                consumer(ElementMatcher(element, edge, this))
                            }
                        }

                        is ParseEdge.Failed -> {
                            if (edge.positional) {
                                if (addPositional) {
                                    consumer(edge)
                                    elementHasPositional = true
                                }
                            } else {
                                consumer(edge)
                            }
                        }

                        is ParseEdge.EndOfInput -> {
                            // Hold back until all elements allow end of input
                            elementHasEndOfInput = true
                        }

                        else -> {
                            consumer(edge)
                        }
                    }
                }
                if (addPositional) {
                    addPositional = !elementHasPositional || elementHasEndOfInput
                }
            }
            if (elements.all { it.endOfInput != null }) {
                consumer(MappedResult(elements.map { it.endOfInput!! }, map))
            }
        }
    }

    private class ElementNode(val index: Int, val edges: List<ParseEdge>) {
        val endOfInput = edges.filterIsInstance<ParseEdge.EndOfInput>().firstOrNull()
    }

    private class ElementMatcher(val element: ElementNode, val edge: ParseEdge.Matcher, val owner: ElementNodes) : ParseEdge.Matcher {
        override val positional: Boolean
            get() = edge.positional

        override val expectingValue: List<String>
            get() = edge.expectingValue

        override val expectingArgument: String?
            get() = edge.expectingArgument

        override fun maybeClaimUnrecognized(args: InputArgs): ParseEdge.Claimed? {
            return edge.maybeClaimUnrecognized(args)
        }

        override fun next(args: InputArgs): ParseEdge.Transition {
            val transition = edge.next(args)
            return when (transition) {
                is ParseEdge.Transition.NotMatched -> transition
                is ParseEdge.Transition.Matched -> {
                    val nextIndex = if (edge.positional) element.index else owner.positionalIndex
                    ParseEdge.Transition.Matched(transition.count, owner.next(element, transition.next, nextIndex))
                }
            }
        }
    }

    private class MappedResult(val elements: List<ParseEdge.EndOfInput>, val map: (List<ParseEdge.EndOfInput>) -> Any?) : ParseEdge.EndOfInput {
        override fun maybeClaimUnrecognized(args: InputArgs): ParseEdge.Claimed? {
            return elements.firstNotNullOfOrNull { it.maybeClaimUnrecognized(args) }
        }

        override fun value(): Any? {
            return map(elements)
        }
    }
}