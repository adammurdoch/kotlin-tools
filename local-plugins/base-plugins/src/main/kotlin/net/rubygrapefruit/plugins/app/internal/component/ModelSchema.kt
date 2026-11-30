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
    fun apply(project: Project): RootObject<T>
}

interface RootObject<in T : Any> {
    fun register(value: T)
}

object Schemas {
    fun create(vararg extends: ModelSchema): ModelSchema {
        return DefaultModelSchema(extends.filterIsInstance<DefaultModelSchema>())
    }

    private class DefaultModelSchema(val extends: List<DefaultModelSchema>) : ModelSchema, Collections {
        override val root: ObjectSchema
            field = DefaultObjectSchema()

        override fun <T : Any> type(type: Class<T>): ModelType<T> {
            return DefaultModelType(type, this)
        }

        override fun visitCollections(visitor: (DefaultObjectCollection<*>) -> Unit) {
            for (schema in extends) {
                schema.visitCollections(visitor)
            }
            root.visitCollections(visitor)
        }
    }

    private class DefaultObjectSchema : ObjectSchema {
        private val collections = mutableListOf<DefaultObjectCollection<*>>()

        override fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T> {
            val collection = DefaultObjectCollection<T>(name)
            collections.add(collection)
            return collection
        }

        override fun <S : Any> project(type: Class<S>): ObjectSource<S> {
            return CastingObjectSource()
        }

        fun visitCollections(visitor: (DefaultObjectCollection<*>) -> Unit) {
            collections.forEach(visitor)
        }
    }

    private interface Collections {
        fun visitCollections(visitor: (DefaultObjectCollection<*>) -> Unit)
    }

    private class DefaultModelType<in T : Any>(
        private val modelType: Class<T>,
        private val collections: Collections
    ) : ModelType<T>, TypeRegistrations {
        override fun isRegistered(type: Class<*>): Boolean {
            return modelType.isAssignableFrom(type)
        }

        override fun apply(project: Project): RootObject<T> {
            val registry = project.extensions.create("componentRegistry", ComponentRegistry::class.java, this)
            return DefaultRootObject(registry, project, collections)
        }
    }

    private class DefaultRootObject<in T : Any>(
        private val componentRegistry: ComponentRegistry,
        private val project: Project,
        private val collections: Collections
    ) : RootObject<T> {
        override fun register(value: T) {
            componentRegistry.register(value)
            project.afterEvaluate {
                println("-> START $value")
                collections.visitCollections { collection ->
                    println("  -> REALIZE $collection")
                }
            }
        }
    }

    private class CastingObjectSource<T : Any>() : ObjectSource<T> {
        override fun <S : Any> map(map: (T) -> S): ObjectSource<S> {
            return CastingObjectSource()
        }
    }

    private class DefaultObjectCollection<T : Any>(val name: String) : ObjectCollection<T> {
        override fun toString(): String {
            return "Collection($name)"
        }

        override fun take(source: ObjectSource<T>) {
        }

        override fun takeAll(source: ObjectSource<List<T>>) {
        }
    }
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

