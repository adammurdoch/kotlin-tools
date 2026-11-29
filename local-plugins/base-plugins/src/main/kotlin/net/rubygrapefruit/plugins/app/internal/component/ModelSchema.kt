package net.rubygrapefruit.plugins.app.internal.component

import org.gradle.api.Project

interface TypeRegistrations {
    fun isRegistered(type: Class<*>): Boolean
}

object ModelSchema {
    private val registrations = DefaultTypeRegistrations()

    /**
     * Registers a top level type.
     */
    fun type(type: Class<*>) {
        registrations.type(type)
    }

    /**
     * Registers a top level type.
     */
    inline fun <reified T> type() {
        type(T::class.java)
    }

    /**
     * Creates a [ComponentRegistry] for the given project.
     */
    fun componentRegistry(project: Project): ComponentRegistry {
        return project.extensions.create("componentRegistry", ComponentRegistry::class.java, registrations)
    }
}

private class DefaultTypeRegistrations : TypeRegistrations {
    private val types = mutableSetOf<Class<*>>()

    fun type(type: Class<*>) {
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

