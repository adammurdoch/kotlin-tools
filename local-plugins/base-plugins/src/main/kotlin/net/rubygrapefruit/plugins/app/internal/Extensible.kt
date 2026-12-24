package net.rubygrapefruit.plugins.app.internal

interface Extensible<SELF> {
    fun <T : Any> apply(type: Class<T>, factory: SELF.() -> T): T
    fun <T : Any> applied(type: Class<T>): T
}

inline fun <reified T : Any, S> Extensible<S>.apply(noinline factory: S.() -> T): T {
    return apply(T::class.java, factory)
}

inline fun <reified T : Any, S> Extensible<S>.applied(): T {
    return applied(T::class.java)
}

abstract class DefaultExtensible<SELF> : Extensible<SELF> {
    private val applied = mutableMapOf<Class<*>, Any>()

    protected abstract val self: SELF

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> apply(type: Class<T>, factory: SELF.() -> T): T {
        return applied.getOrPut(type) { self.factory() } as T
    }

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> applied(type: Class<T>): T {
        val value = applied[type]
        if (value != null) {
            return value as T
        }
        for ((key, candidate) in applied) {
            if (type.isAssignableFrom(key)) {
                applied[type] = candidate
                return candidate as T
            }
        }

        throw IllegalStateException()
    }
}