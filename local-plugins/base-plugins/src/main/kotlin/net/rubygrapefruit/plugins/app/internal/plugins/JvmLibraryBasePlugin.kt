package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.DefaultJvmLibrary
import net.rubygrapefruit.plugins.app.internal.forEachInstance

class JvmLibraryBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            val rules = JvmComponentBasePlugin.applyRules(builder)
            rules.jvmTargets.forEachInstance<DefaultJvmLibrary> { lib ->
                lib.targetJvmVersion.convention(Versions.libs.jvm.version)
            }
        }
    }
}