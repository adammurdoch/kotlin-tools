import net.rubygrapefruit.plugins.app.internal.NativeBinaries

plugins {
    id("net.rubygrapefruit.kmp.lib")
}

group = versions.libs.group

library {
    jvm {
        test {
            implementation(versions.libs.coordinates("machine-info"))
        }
    }
    nativeDesktop()
    common {
        api(project(":file-io"))
        implementation(project(":stream-io"))
    }
    test {
        implementation(versions.test.coordinates)
        implementation(project(":file-fixtures"))
    }
}

/*
 * Generate a source file containing the location of the test application.
 */
val testBinary = NativeBinaries(project).binaryFor(project(":process-test"))
val outFile = layout.buildDirectory.file("generated-src/commonTest/kotlin/net/rubygrapefruit/process/TestApp.kt")
val generateResource = tasks.register("generateTestResource", GenerateTestResource::class.java) {
    outputFile = outFile
    testPath = testBinary.map { it.asFile.absolutePath }
}

kotlin {
    sourceSets.getByName("commonTest").kotlin.srcDirs(generateResource.map { outFile.get().asFile.parentFile })
}

abstract class GenerateTestResource : DefaultTask() {
    @get:Input
    abstract val testPath: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        outputFile.get().asFile.writeText(
            """
            package net.rubygrapefruit.process
            
            /*
             * THIS IS A GENERATED FILE. DO NOT EDIT.
             */
            object TestApp {
                val path = "${testPath.get().replace("\\", "\\\\")}"
            }
        """.trimIndent()
        )
    }
}