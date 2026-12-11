import net.rubygrapefruit.plugins.app.extensions.ProductComposition

plugins {
    id("net.rubygrapefruit.jvm.ui-app")
}

val sourceGeneratorTask = tasks.register<SourceGeneratorTask>("generateMain") {
    outputDir = layout.buildDirectory.dir("generated/main")
}

extensions.getByType(ProductComposition::class.java).jvm {
    addGeneratedSourceSet("launcher", sourceGeneratorTask.flatMap { it.outputDir })
}

abstract class SourceGeneratorTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun exec() {
        val dir = outputDir.get().asFile
        dir.deleteRecursively()
        val sourceFile = dir.resolve("sample/Generated.kt")
        sourceFile.parentFile.mkdirs()
        sourceFile.bufferedWriter().use { writer ->
            writer.write(
                """
                package sample
                
                fun not_yet_main() {
                    println("Generated JVM UI main class")
                    Greeting().log()
                }
            """.trimIndent()
            )
        }
    }
}