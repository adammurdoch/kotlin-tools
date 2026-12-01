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

interface ObjectSource<out T : Any> {
    fun <S : Any> stream(map: (T) -> List<S>): ObjectStream<S>
}

interface ObjectStream<out T : Any> {
    fun <S : Any> flatMap(map: (T) -> List<S>): ObjectStream<S>
}

interface ObjectSink<in T : Any> {
    fun register(value: T)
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

interface ObjectCollection<T : Any> {
    fun take(source: ObjectSource<T>)
    fun takeAll(source: ObjectStream<T>)

    /**
     * Action is eagerly executed for each element in the collection
     */
    fun applyToProject(action: Project.(T) -> Unit)

    fun <S : Any> mapEach(map: (T) -> S): ObjectStream<S>
    fun <S : Any> filter(type: Class<S>): ObjectStream<S>
}

inline fun <reified T : Any> ObjectCollection<*>.filter(): ObjectStream<T> {
    return filter(T::class.java)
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

    private class DefaultModelSchema(val extends: List<DefaultModelSchema>) : ModelSchema, Routes {
        override val root: ObjectSchema
            field = DefaultObjectSchema()

        // All routes that consume the root object, including inherited routes
        private var allRoutes: List<Routing<*>>? = null

        override fun <T : Any> type(type: Class<T>): ModelType<T> {
            return DefaultModelType(type, this)
        }

        override fun routes(): List<Routing<*>> {
            if (allRoutes == null) {
                val allSchemas = extends + this
                val allRoutes = allSchemas.flatMap { it.ownRoutes() }
                val allCollections = allSchemas.flatMap { it.ownCollections() }
                for (collection in allCollections) {
                    if (allRoutes.find { it.collection == collection } != null) {
                        continue
                    }
                    if (allCollections.find { it.routes.find { it.collection == collection } != null } != null) {
                        continue
                    }
                    throw IllegalStateException("Don't know how to calculate the values of $collection")
                }
                this.allRoutes = allRoutes
            }
            return allRoutes!!
        }

        fun ownRoutes(): List<Routing<*>> {
            return root.routes()
        }

        fun ownCollections(): List<DefaultObjectCollection<*>> {
            return root.collections()
        }
    }

    private class DefaultObjectSchema : ObjectSchema, ObjectSourceOwner {
        private val collections = mutableListOf<DefaultObjectCollection<*>>()
        private val routes = mutableListOf<Routing<*>>()
        private var finalized = false

        fun routes(): List<Routing<*>> {
            finalized = true
            return routes
        }

        fun collections(): List<DefaultObjectCollection<*>> {
            return collections
        }

        override fun <T : Any> collection(name: String, type: Class<T>): ObjectCollection<T> {
            require(!finalized)
            val collection = DefaultObjectCollection<T>(name)
            collections.add(collection)
            return collection
        }

        override fun <T : Any> route(routing: Routing<T>) {
            require(!finalized)
            routes.add(routing)
        }

        override fun <S : Any> project(type: Class<S>): ObjectSource<S> {
            return CastingSource(this, type)
        }
    }

    private interface Routes {
        fun routes(): List<Routing<*>>
    }

    private class DefaultModelType<in T : Any>(
        private val modelType: Class<T>,
        private val routes: Routes
    ) : ModelType<T>, TypeRegistrations {
        override fun isRegistered(type: Class<*>): Boolean {
            return modelType.isAssignableFrom(type)
        }

        override fun apply(project: Project): RootObject<T> {
            val registry = project.extensions.create("componentRegistry", ComponentRegistry::class.java, this)
            val rootObject = DefaultRootObject<T>(registry, routes, project)
            project.afterEvaluate {
                rootObject.checkSet()
            }
            return rootObject
        }
    }

    private class DefaultRootObject<in T : Any>(
        private val componentRegistry: ComponentRegistry,
        private val routes: Routes,
        private val project: Project
    ) : RootObject<T>, CollectionOwner {
        private val states = mutableMapOf<ObjectCollection<*>, CollectionState<*>>()
        private var value: T? = null

        override fun register(value: T) {
            componentRegistry.register(value)
            this.value = value
            start(value)
        }

        override fun <T : Any> sink(collection: ObjectCollection<T>): ObjectSink<T> {
            return stateFor(collection as DefaultObjectCollection<*>) as ObjectSink<T>
        }

        override fun <T : Any> stateFor(collection: DefaultObjectCollection<T>): CollectionState<T> {
            return states.getOrPut(collection) { CollectionState(collection, this) } as CollectionState<T>
        }

        fun checkSet() {
            if (value == null) {
                throw IllegalStateException("No root object registered for $project")
            }
        }

        override fun <T : Any> registerElement(value: T, action: Project.(T) -> Unit) {
            project.action(value)
            // Don't register the root object as a descendent of itself
            // This check is here because some root objects implement PlatformContribution and end up being used as the result
            if (value != this.value) {
                componentRegistry.registerNested(value)
            }
        }

        private fun start(value: Any) {
            println("-> START $value")
            for (routing in routes.routes()) {
                println("  -> push root to ${routing.collection}")
                val state = stateFor(routing.collection)
                routing.addToCollectionUntyped(value, state)
            }
        }
    }

    private interface CollectionOwner {
        fun <T : Any> registerElement(value: T, action: Project.(T) -> Unit)

        fun <T : Any> stateFor(collection: DefaultObjectCollection<T>): CollectionState<T>
    }

    /**
     * Per object tree state
     */
    private class CollectionState<T : Any>(val collection: DefaultObjectCollection<T>, val owner: CollectionOwner) : ObjectSink<T> {
        override fun register(value: T) {
            println("  -> collection $collection add $value")
            owner.registerElement(value, collection.projectAction)
            for (routing in collection.routes) {
                println("  -> push from $collection to ${routing.collection}")
                routing.addToCollectionUntyped(value, owner.stateFor(routing.collection))
            }
        }
    }

    private interface ObjectSourceOwner {
        fun <T : Any> route(routing: Routing<T>)
    }

    private sealed interface AttachedObjectSource<out T : Any> : ObjectSource<T> {
        val owner: ObjectSourceOwner

        fun getFrom(root: Any): T
    }

    private class CastingSource<T : Any>(override val owner: ObjectSourceOwner, val type: Class<T>) : AttachedObjectSource<T> {
        override fun getFrom(root: Any): T {
            return type.cast(root)
        }

        override fun <S : Any> stream(map: (T) -> List<S>): ObjectStream<S> {
            return MapValueToCollectionStream(owner, this, map)
        }
    }

    private sealed interface AttachedObjectStream<out T : Any> : ObjectStream<T> {
        val owner: ObjectSourceOwner

        fun getFrom(root: Any): List<T>

        override fun <S : Any> flatMap(map: (T) -> List<S>): ObjectStream<S> {
            return FlatMapStream(owner, this, map)
        }
    }

    private class MapValueToCollectionStream<IN : Any, OUT : Any>(
        override val owner: ObjectSourceOwner,
        val source: AttachedObjectSource<IN>,
        val map: (IN) -> List<OUT>
    ) : AttachedObjectStream<OUT> {
        override fun getFrom(root: Any): List<OUT> {
            return map(source.getFrom(root))
        }
    }

    private class FlatMapStream<IN : Any, OUT : Any>(override val owner: ObjectSourceOwner, val source: AttachedObjectStream<IN>, val map: (IN) -> List<OUT>) :
        AttachedObjectStream<OUT> {
        override fun getFrom(root: Any): List<OUT> {
            return source.getFrom(root).flatMap(map)
        }
    }

    private class MapEachStream<IN : Any, OUT : Any>(override val owner: ObjectSourceOwner, val map: (IN) -> OUT) : AttachedObjectStream<OUT> {
        override fun getFrom(root: Any): List<OUT> {
            return listOf(map(root as IN))
        }
    }

    private class FilterEachStream<OUT : Any>(override val owner: ObjectSourceOwner, val type: Class<OUT>) : AttachedObjectStream<OUT> {
        override fun getFrom(root: Any): List<OUT> {
            return if (type.isInstance(root)) {
                listOf(type.cast(root))
            } else {
                emptyList()
            }
        }
    }

    private interface Routing<T : Any> {
        /**
         * Pushes to the given collection
         */
        val collection: DefaultObjectCollection<T>

        fun addToCollectionUntyped(value: Any, collection: CollectionState<*>) {
            addToCollection(value as T, collection as CollectionState<T>)
        }

        /**
         * Adds items to this collection based on the given value.
         */
        fun addToCollection(value: T, collection: CollectionState<T>)

        class Take<T : Any>(val source: AttachedObjectSource<T>, override val collection: DefaultObjectCollection<T>) : Routing<T> {
            override fun addToCollection(value: T, collection: CollectionState<T>) {
                val mapped = source.getFrom(value)
                collection.register(mapped)
            }
        }

        class TakeEach<T : Any>(val source: AttachedObjectStream<T>, override val collection: DefaultObjectCollection<T>) : Routing<T> {
            override fun addToCollection(value: T, collection: CollectionState<T>) {
                val mapped = source.getFrom(value)
                for (item in mapped) {
                    collection.register(item)
                }
            }
        }
    }

    private class DefaultObjectCollection<T : Any>(val name: String) : ObjectCollection<T>, ObjectSourceOwner {
        var projectAction: Project.(T) -> Unit = {}
            private set

        val routes: List<Routing<*>>
            field = mutableListOf<Routing<*>>()

        override fun toString(): String {
            return "Collection($name)"
        }

        override fun take(source: ObjectSource<T>) {
            val attachedSource = source as AttachedObjectSource<T>
            attachedSource.owner.route(Routing.Take(attachedSource, this))
        }

        override fun takeAll(source: ObjectStream<T>) {
            val attachedSource = source as AttachedObjectStream<T>
            attachedSource.owner.route(Routing.TakeEach(attachedSource, this))
        }

        override fun applyToProject(action: Project.(T) -> Unit) {
            val previous = projectAction
            projectAction = {
                previous(it)
                action(it)
            }
        }

        override fun <T : Any> route(routing: Routing<T>) {
            routes.add(routing)
        }

        override fun <S : Any> mapEach(map: (T) -> S): ObjectStream<S> {
            return MapEachStream(this, map)
        }

        override fun <S : Any> filter(type: Class<S>): ObjectStream<S> {
            return FilterEachStream(this, type)
        }
    }
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

