package net.rubygrapefruit.plugins.app.internal.component

import org.gradle.api.Project

interface ModelSchema {
    val root: ObjectSchema

    /**
     * Registers a top level type.
     */
    fun <T : Any> type(type: Class<T>): ModelType<T>
}

inline fun <reified T : Any> ModelSchema.type(): ModelType<T> {
    return type(T::class.java)
}

interface ObjectSchema {
    fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T>

    fun <S : Any> project(type: Class<S>): ObjectSource<S>
}

inline fun <reified T : Any> ObjectSchema.collection(name: String): ObjectCollection<T> {
    return collection(name, T::class.java)
}

inline fun <reified T : Any> ObjectSchema.project(): ObjectSource<T> {
    return project(T::class.java)
}

interface ObjectSource<T : Any> {
    fun <S : Any> map(map: (T) -> S): ObjectSource<S>
}

interface ObjectCollection<T : Any> {
    fun take(source: ObjectSource<T>)
    fun takeAll(source: ObjectSource<List<T>>)
}

interface ModelType<in T : Any> {
    fun apply(project: Project)
}

object Schemas {
    fun create(vararg extends: ModelSchema): ModelSchema {
        return DefaultModelSchema()
    }

    private class DefaultModelSchema : ModelSchema, TypeRegistrations {
        private val types = mutableSetOf<Class<*>>()

        override val root: ObjectSchema
            field = DefaultObjectSchema()

        override fun <T : Any> type(type: Class<T>): ModelType<T> {
            types.add(type)
            return DefaultModelType(this)
        }

        override fun isRegistered(type: Class<*>): Boolean {
            if (types.contains(type)) {
                return true
            }
            for (candidate in types) {
                if (candidate.isAssignableFrom(type)) {
                    types.add(type)
                    return true
                }
            }

            return false
        }
    }

    private class DefaultObjectSchema : ObjectSchema {
        override fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T> {
            return DefaultObjectCollection()
        }

        override fun <S : Any> project(type: Class<S>): ObjectSource<S> {
            return CastingObjectSource()
        }
    }

    private class DefaultModelType<in T : Any>(private val registrations: TypeRegistrations) : ModelType<T> {
        override fun apply(project: Project) {
            project.extensions.create("componentRegistry", ComponentRegistry::class.java, registrations)
        }
    }

    private class CastingObjectSource<T : Any>() : ObjectSource<T> {
        override fun <S : Any> map(map: (T) -> S): ObjectSource<S> {
            return CastingObjectSource()
        }
    }

    private class DefaultObjectCollection<T : Any>() : ObjectCollection<T> {
        override fun take(source: ObjectSource<T>) {
        }

        override fun takeAll(source: ObjectSource<List<T>>) {
        }
    }
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

