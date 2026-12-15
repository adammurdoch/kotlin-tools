package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.plugins.app.metadata.MainFunction
import java.io.Serializable

sealed interface AppEntryPoint : Serializable {
    val hasParam: Boolean

    fun qualifiedFunctionName(): String
}

sealed interface JvmAppEntryPoint : AppEntryPoint {
    fun ownerJvmClassName(): String
}

class DiscoveredEntryPoint(val packageName: String, val ownerJvmClassName: String?, override val hasParam: Boolean) : JvmAppEntryPoint {
    constructor(mainFunction: MainFunction) : this(mainFunction.packageName, mainFunction.ownerJvmClass, mainFunction.hasParam)

    override fun qualifiedFunctionName(): String {
        return if (packageName.isEmpty()) {
            "main"
        } else {
            "$packageName.main"
        }
    }

    override fun ownerJvmClassName(): String {
        return ownerJvmClassName!!
    }
}

class DeclaredMainClass(val mainClass: String) : JvmAppEntryPoint {
    override val hasParam: Boolean
        get() = true

    override fun qualifiedFunctionName(): String {
        return mainClass.substringBeforeLast(".") + ".main"
    }

    override fun ownerJvmClassName(): String {
        return mainClass
    }
}

class DeclaredEntryPoint(val name: String) : AppEntryPoint {
    override val hasParam: Boolean
        get() = true

    override fun qualifiedFunctionName(): String {
        return name
    }
}
