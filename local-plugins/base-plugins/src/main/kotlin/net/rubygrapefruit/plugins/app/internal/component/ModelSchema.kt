package net.rubygrapefruit.plugins.app.internal.component

import org.gradle.api.Project

interface ModelSchema {
    /**
     * Registers a top level type.
     */
    fun <T : Any> type(type: Class<T>): ModelType<T>
}

inline fun <reified T : Any> ModelSchema.type(): ModelType<T> {
    return type(T::class.java)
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

    private class DefaultModelType<in T : Any>(private val registrations: TypeRegistrations) : ModelType<T> {
        override fun apply(project: Project) {
            project.extensions.create("componentRegistry", ComponentRegistry::class.java, registrations)
        }
    }
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

