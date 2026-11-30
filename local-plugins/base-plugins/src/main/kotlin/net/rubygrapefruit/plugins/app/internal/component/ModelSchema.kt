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

interface ObjectSource<out T : Any> {
    fun <S : Any> map(map: (T) -> S): ObjectSource<S>
}

interface ObjectSink<in T : Any> {
    fun register(value: T)
}

interface ObjectCollection<T : Any> {
    fun take(source: ObjectSource<T>)
    fun takeAll(source: ObjectSource<List<T>>)
}

interface ModelType<in T : Any> {
    fun apply(project: Project): RootObject<T>
}

/**
 * The state for a specific project, with a single root object.
 */
interface RootObject<in T : Any> {
    fun register(value: T)

    fun <T : Any> sink(collection: ObjectCollection<T>): ObjectSink<T>
}

object Schemas {
    fun create(vararg extends: ModelSchema): ModelSchema {
        val superSchemas = mutableSetOf<DefaultModelSchema>()
        for (schema in extends) {
            val schemaInternal = schema as DefaultModelSchema
            superSchemas.addAll(schemaInternal.extends)
            superSchemas.add(schemaInternal)
        }
        return DefaultModelSchema(superSchemas.toList())
    }

    private class DefaultModelSchema(val extends: List<DefaultModelSchema>) : ModelSchema, Collections {
        override val root: ObjectSchema
            field = DefaultObjectSchema()

        private var flattened = false

        override fun <T : Any> type(type: Class<T>): ModelType<T> {
            return DefaultModelType(type, this)
        }

        fun visitOwnCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            root.visitOwnCollections(visitor)
        }

        override fun visitCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            if (!flattened) {
                for (schema in extends) {
                    schema.visitOwnCollections { collection, sources ->
                        root.addInherited(collection, sources)
                    }
                }
                root.addOwn()
                flattened = true
            }
            root.visitCollections(visitor)
        }
    }

    private class DefaultObjectSchema : ObjectSchema, ObjectSourceOwner {
        private val sources = mutableMapOf<DefaultObjectCollection<*>, MutableList<AttachedObjectSource<*>>>()
        private val inheritedSources = mutableMapOf<DefaultObjectCollection<*>, MutableList<AttachedObjectSource<*>>>()

        override fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T> {
            val collection = DefaultObjectCollection<T>(name)
            sources[collection] = mutableListOf()
            return collection
        }

        fun addInherited(collection: DefaultObjectCollection<*>, sources: List<AttachedObjectSource<*>>) {
            inheritedSources.getOrPut(collection) { mutableListOf() }.addAll(sources)
        }

        fun addOwn() {
            sources.forEach(::addInherited)
        }

        override fun <S : Any> project(type: Class<S>): ObjectSource<S> {
            return CastingObjectSource(this, type)
        }

        override fun <T : Any> requires(collection: DefaultObjectCollection<T>, source: AttachedObjectSource<*>) {
            sources.getOrPut(collection) { mutableListOf() }.add(source)
        }

        fun visitOwnCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            sources.forEach(visitor)
        }

        fun visitCollections(visitor: (DefaultObjectCollection<*>, List<AttachedObjectSource<*>>) -> Unit) {
            inheritedSources.forEach(visitor)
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
            val rootObject = DefaultRootObject<T>(registry, collections, project)
            project.afterEvaluate {
                rootObject.checkSet()
            }
            return rootObject
        }
    }

    private class DefaultRootObject<in T : Any>(
        private val componentRegistry: ComponentRegistry,
        private val collections: Collections,
        private val project: Project
    ) : RootObject<T>, CollectionOwner {
        private val states = mutableMapOf<ObjectCollection<*>, CollectionState<*>>()
        private var value: T? = null

        override fun register(value: T) {
            componentRegistry.register(value)
            this.value = value
            start()
        }

        override fun <T : Any> sink(collection: ObjectCollection<T>): ObjectSink<T> {
            return stateFor(collection) as ObjectSink<T>
        }

        fun <T : Any> stateFor(collection: ObjectCollection<T>): CollectionState<*> {
            return states.getOrPut(collection) { CollectionState(collection, this) }
        }

        fun checkSet() {
            if (value == null) {
                throw IllegalStateException("No root object registered for $project")
            }
        }

        override fun registerElement(value: Any) {
            // Don't register the root object as a descendent of itself
            // This check is here because some root objects implement PlatformContribution and end up being used as the result
            if (value != this.value) {
                componentRegistry.registerNested(value)
            }
        }

        private fun start() {
            val value = value!!
            println("-> START $value")
            collections.visitCollections { collection, sources ->
                if (sources.isEmpty()) {
                    throw IllegalStateException("Don't know how to calculate the value of $collection in $project")
                }
                println("  -> REALIZE $collection using $sources")
                val state = stateFor(collection)
                for (source in sources) {
                    val contribution = source.getFrom(value)
                    if (contribution is List<*>) {
                        for (item in contribution) {
                            state.registerAny(item)
                        }
                    } else {
                        state.registerAny(contribution)
                    }
                }
            }
        }
    }

    private interface CollectionOwner {
        fun registerElement(value: Any)
    }

    private class CollectionState<T : Any>(val collection: ObjectCollection<T>, val owner: CollectionOwner) : ObjectSink<T> {
        fun registerAny(value: Any?) {
            register(value as T)
        }

        override fun register(value: T) {
            println("  -> collection $collection add $value")
            owner.registerElement(value)
        }
    }

    private interface ObjectSourceOwner {
        fun <T : Any> requires(collection: DefaultObjectCollection<T>, source: AttachedObjectSource<*>)
    }

    private sealed interface AttachedObjectSource<out T : Any> : ObjectSource<T> {
        val owner: ObjectSourceOwner

        fun getFrom(root: Any): T

        override fun <S : Any> map(map: (T) -> S): ObjectSource<S> {
            return MappingObjectSource(owner, this, map)
        }
    }

    private class CastingObjectSource<T : Any>(override val owner: ObjectSourceOwner, val type: Class<T>) : AttachedObjectSource<T> {
        override fun getFrom(root: Any): T {
            return type.cast(root)
        }
    }

    private class MappingObjectSource<IN : Any, OUT : Any>(
        override val owner: ObjectSourceOwner,
        val source: AttachedObjectSource<IN>,
        val map: (IN) -> OUT
    ) : AttachedObjectSource<OUT> {
        override fun getFrom(root: Any): OUT {
            return map(source.getFrom(root))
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

