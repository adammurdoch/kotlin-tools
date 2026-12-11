package net.rubygrapefruit.plugins.app.internal

interface Extensible<SELF> {
    fun <T : Any> apply(type: Class<T>, factory: SELF.() -> T): T
}

inline fun <reified T : Any, S> Extensible<S>.apply(noinline factory: S.() -> T): T {
    return apply(T::class.java, factory)
}

abstract class DefaultExtensible<SELF> : Extensible<SELF> {
    private val applied = mutableMapOf<Class<*>, Any>()

    protected abstract val self: SELF

    override fun <T : Any> apply(type: Class<T>, factory: SELF.() -> T): T {
        return applied.getOrPut(type) { self.factory() } as T
    }
}