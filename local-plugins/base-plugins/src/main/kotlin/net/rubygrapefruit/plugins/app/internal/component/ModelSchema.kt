package net.rubygrapefruit.plugins.app.internal.component

import org.gradle.api.Project

object ModelSchema {
    private val applied = mutableSetOf<Class<*>>()
    private val registrations = DefaultTypeRegistrations()

    /**
     * Applies a set of rules, if not already applied
     */
    fun apply(type: Class<out Rules>) {
        if (applied.add(type)) {
            val rules = type.getConstructor().newInstance()
            rules.run {
                registrations.apply()
            }
        }
    }

    inline fun <reified T : Rules> apply() {
        apply(T::class.java)
    }

    /**
     * Creates a [ComponentRegistry] for the given project.
     */
    fun componentRegistry(project: Project): ComponentRegistry {
        return project.extensions.create("componentRegistry", ComponentRegistry::class.java, registrations)
    }

    interface Builder {
        /**
         * Registers a top level type.
         */
        fun type(type: Class<*>)
    }

    interface Rules {
        fun Builder.apply()
    }
}

/**
 * Registers a top level type.
 */
inline fun <reified T> ModelSchema.Builder.type() {
    type(T::class.java)
}

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

private class DefaultTypeRegistrations : TypeRegistrations, ModelSchema.Builder {
    private val types = mutableSetOf<Class<*>>()

    override fun type(type: Class<*>) {
        types.add(type)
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

