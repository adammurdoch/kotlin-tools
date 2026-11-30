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

        override fun visitCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            for (schema in extends) {
                schema.visitCollections { collection, sources ->
                    root.visitWithSources(collection, sources, visitor)
                }
            }
            root.visitCollections(visitor)
        }
    }

    private class DefaultObjectSchema : ObjectSchema, ObjectSourceOwner {
        private val collections = mutableListOf<DefaultObjectCollection<*>>()
        private val sources = mutableMapOf<DefaultObjectCollection<*>, MutableList<AttachedObjectSource<*>>>()

        override fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T> {
            val collection = DefaultObjectCollection<T>(name)
            collections.add(collection)
            return collection
        }

        override fun <S : Any> project(type: Class<S>): ObjectSource<S> {
            return CastingObjectSource(this)
        }

        override fun <T : Any> requires(collection: DefaultObjectCollection<T>, source: AttachedObjectSource<*>) {
            sources.getOrPut(collection) { mutableListOf() }.add(source)
        }

        fun visitWithSources(
            collection: DefaultObjectCollection<*>,
            sources: List<AttachedObjectSource<*>>,
            visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit
        ) {
            val ownSources = this.sources.get(collection)
            if (ownSources == null) {
                visitor(collection, sources)
            } else {
                visitor(collection, sources + ownSources)
            }
        }

        fun visitCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            for (collection in collections) {
                visitor(collection, sources.getOrDefault(collection, emptyList()))
            }
        }
    }

    private interface Collections {
        fun visitCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit)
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
                collections.visitCollections { collection, sources ->
                    println("  -> REALIZE $collection using $sources")
                }
            }
        }
    }

    private interface ObjectSourceOwner {
        fun <T : Any> requires(collection: DefaultObjectCollection<T>, source: AttachedObjectSource<*>)
    }

    private sealed interface AttachedObjectSource<T : Any> : ObjectSource<T> {
        val owner: ObjectSourceOwner
    }

    private class CastingObjectSource<T : Any>(override val owner: ObjectSourceOwner) : AttachedObjectSource<T> {
        override fun <S : Any> map(map: (T) -> S): ObjectSource<S> {
            return CastingObjectSource(owner)
        }
    }

    private class DefaultObjectCollection<T : Any>(val name: String) : ObjectCollection<T> {
        override fun toString(): String {
            return "Collection($name)"
        }

        override fun take(source: ObjectSource<T>) {
            val attachedSource = source as AttachedObjectSource<T>
            attachedSource.owner.requires(this, attachedSource)
        }

        override fun takeAll(source: ObjectSource<List<T>>) {
            val attachedSource = source as AttachedObjectSource<List<T>>
            attachedSource.owner.requires(this, attachedSource)
        }
    }
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

