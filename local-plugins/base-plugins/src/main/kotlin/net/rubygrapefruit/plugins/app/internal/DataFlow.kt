package net.rubygrapefruit.plugins.app.internal

interface Consumer<in T : Any> {
    fun register(value: T)

    fun registerAll(values: List<T>) {
        for (value in values) {
            register(value)
        }
    }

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

    fun <S : Any> filter(type: Class<S>): Producer<S> {
        val producer = DefaultProducer<S>()
        forEachInstance(type, producer)
        return producer
    }
}

inline fun <reified T : Any> Producer<*>.forEachInstance(noinline action: (T) -> Unit) {
    forEachInstance(T::class.java, action)
}

inline fun <reified T : Any> Producer<*>.forEachInstance(consumer: Consumer<T>) {
    forEachInstance(T::class.java, consumer)
}

inline fun <reified T : Any> Producer<*>.filter(): Producer<T> {
    return filter(T::class.java)
}

class DefaultProducer<T : Any> : Producer<T>, Consumer<T> {
    private var consumer: Consumer<T> = Consumer.NoOp
    private val values = mutableListOf<T>()

    override fun forEach(consumer: Consumer<T>) {
        consumer.registerAll(values)
        this.consumer = this.consumer.then(consumer)
    }

    override fun register(value: T) {
        values.add(value)
        consumer.register(value)
    }
}

class BufferingProducer<T : Any> : Producer<T>, Consumer<T> {
    private var hold = true
    private val values = mutableListOf<T>()
    private var consumer: Consumer<T> = Consumer.NoOp

    /**
     * Consumer does not receive notifications until [forward] is called.
     */
    override fun forEach(consumer: Consumer<T>) {
        consumer.registerAll(values)
        this.consumer = this.consumer.then(consumer)
    }

    fun forward() {
        if (hold) {
            hold = false
            consumer.registerAll(values)
        }
    }

    override fun register(value: T) {
        values.add(value)
        if (!hold) {
            consumer.register(value)
        }
    }
}

interface Reference<T : Any> {
    fun expect(action: (T) -> Unit)

    fun <S : T> expect(type: Class<S>, action: (S) -> Unit)
}

inline fun <T : Any, reified S : T> Reference<T>.expectIsInstance(noinline action: (S) -> Unit) {
    expect(S::class.java, action)
}

class DefaultReference<T : Any> : Reference<T> {
    private var value: T? = null
    private var consumer: Consumer<T> = Consumer.NoOp

    fun register(value: T) {
        this.value = value
        consumer.register(value)
        consumer = Consumer.NoOp
    }

    override fun <S : T> expect(type: Class<S>, action: (S) -> Unit) {
        val consumer = object : Consumer<T> {
            override fun register(value: T) {
                action(type.cast(value))
            }
        }
        expect(consumer)
    }

    override fun expect(action: (T) -> Unit) {
        val consumer = Consumer.forEach(action)
        expect(consumer)
    }

    fun expect(consumer: Consumer<T>) {
        val value = value
        if (value != null) {
            consumer.register(value)
        }
        this.consumer = this.consumer.then(consumer)
    }
}