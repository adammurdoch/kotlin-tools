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

    object NoOp : Consumer<Any> {
        override fun register(value: Any) {
        }

        override fun <S : Any> then(consumer: Consumer<S>): Consumer<S> {
            return consumer
        }
    }

    companion object {
        fun <T : Any> forEachInstance(type: Class<T>, action: (T) -> Unit): Consumer<Any> {
            return object : Consumer<Any> {
                override fun register(value: Any) {
                    if (type.isInstance(value)) {
                        action(type.cast(value))
                    }
                }
            }
        }

        fun <T : Any> forEachInstance(type: Class<T>, consumer: Consumer<T>): Consumer<Any> {
            return object : Consumer<Any> {
                override fun register(value: Any) {
                    if (type.isInstance(value)) {
                        consumer.register(type.cast(value))
                    }
                }
            }
        }

        fun <T : Any> forEach(action: (T) -> Unit): Consumer<T> {
            return object : Consumer<T> {
                override fun register(value: T) {
                    action(value)
                }
            }
        }
    }
}

inline fun <reified T : Any> Consumer.Companion.forEachInstance(noinline action: (T) -> Unit): Consumer<Any> = Consumer.forEachInstance(T::class.java, action)

inline fun <reified T : Any> Consumer.Companion.forEachInstance(consumer: Consumer<T>): Consumer<Any> = Consumer.forEachInstance(T::class.java, consumer)

interface Producer<T : Any> {
    fun forEach(consumer: Consumer<T>)

    fun forEach(action: (T) -> Unit) {
        forEach(Consumer.forEach(action))
    }

    fun <S : Any> forEachInstance(type: Class<S>, action: (S) -> Unit) {
        forEach(Consumer.forEachInstance(type, action))
    }

    fun <S : Any> forEachInstance(type: Class<S>, consumer: Consumer<S>) {
        forEach(Consumer.forEachInstance(type, consumer))
    }
}

inline fun <reified T : Any> Producer<*>.forEachInstance(noinline action: (T) -> Unit) {
    forEachInstance(T::class.java, action)
}

inline fun <reified T : Any> Producer<*>.forEachInstance(consumer: Consumer<T>) {
    forEachInstance(T::class.java, consumer)
}

class DefaultProducer<T : Any> : Producer<T>, Consumer<T> {
    private var consumer: Consumer<T> = Consumer.NoOp

    override fun forEach(consumer: Consumer<T>) {
        this.consumer = this.consumer.then(consumer)
    }

    override fun register(value: T) {
        consumer.register(value)
    }
}

class BufferingProducer<T : Any> : Producer<T>, Consumer<T> {
    private var values: MutableList<T>? = mutableListOf()
    private var consumer: Consumer<T> = Consumer.NoOp

    /**
     * Consumer does not receive notifications until [forward] is called.
     */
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
