package net.rubygrapefruit.plugins.app.extensions

import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider

interface ProductComposition {
    fun jvm(config: TargetComposition.() -> Unit)

    interface TargetComposition {
        /**
         * Adds a generated source set and compilation to this product.
         *
         * The source set depends on the output of the main source set for this target and is bundled into the output of the target.
         */
        fun addGeneratedSourceSet(name: String, srcDir: Provider<Directory>)
    }
}