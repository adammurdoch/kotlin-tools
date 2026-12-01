package net.rubygrapefruit.plugins.app.internal

interface Consumer<in T : Any> {
    fun register(value: T)

    fun <S : T> then(consumer: Consumer<S>): Consumer<S> {
        val self = this
        return object : Consumer<S> {
            override fun register(value: S) {
                self.register(value)
                consumer.register(value)
            }
        }
    }

    fun <S> forEach(type: Class<S>, action: (S) -> Unit): Consumer<T> {
        val self = this
        return object : Consumer<T> {
            override fun register(value: T) {
                if (type.isInstance(value)) {
                    action(type.cast(value))
                }
                self.register(value)
            }
        }
    }

    object NoOp : Consumer<Any> {
        override fun register(value: Any) {
        }

        override fun <S : Any> then(consumer: Consumer<S>): Consumer<S> {
            return consumer
        }
    }
}

inline fun <reified S : Any, T : Any> Consumer<T>.forEach(noinline action: (S) -> Unit): Consumer<T> = forEach(S::class.java, action)

interface Producer<out T : Any> {
    fun forEach(consumer: Consumer<T>)
}

class BufferingProducer<T : Any> : Producer<T>, Consumer<T> {
    private var values: MutableList<T>? = mutableListOf()
    private var consumer: Consumer<T> = Consumer.NoOp

    override fun forEach(consumer: Consumer<T>) {
        this.consumer = this.consumer.then(consumer)
    }

    fun forward() {
        val values = values
        if (values != null) {
            this.values = null
            for (value in values) {
                consumer.register(value)
            }
        }
    }

    override fun register(value: T) {
        val values = values
        if (values != null) {
            values.add(value)
        } else {
            consumer.register(value)
        }
    }
}
