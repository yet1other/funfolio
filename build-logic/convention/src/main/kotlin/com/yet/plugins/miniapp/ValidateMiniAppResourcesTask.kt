package com.yet.plugins.miniapp

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Keys declared by moko-resources files: string/plural names and image/file names. */
internal object MiniAppResourceKeys {
    private val declaredName = Regex("""<(?:string|plural)\s+name="([^"]+)"""")

    fun declaredIn(file: File): List<String> = when {
        file.name == "strings.xml" || file.name == "plurals.xml" ->
            declaredName.findAll(file.readText()).map { it.groupValues[1] }.toList()
        file.parentFile?.name == "images" || file.parentFile?.name == "files" -> listOf(file.nameWithoutExtension)
        else -> emptyList()
    }

    fun violations(prefix: String, keysByFile: Map<String, List<String>>): List<String> =
        keysByFile.flatMap { (path, keys) ->
            keys.filterNot { it.startsWith(prefix) }.map { "$path: resource '$it' must start with '$prefix'" }
        }.distinct().sorted()
}

@DisableCachingByDefault(because = "Verification task has no outputs")
internal abstract class ValidateMiniAppResourcesTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resourceFiles: ConfigurableFileCollection
    @get:Input abstract val sourceRootPath: Property<String>
    @get:Input abstract val keyPrefix: Property<String>

    @TaskAction
    fun validate() {
        val root = File(sourceRootPath.get())
        val keysByFile = resourceFiles.files.associate { file ->
            file.relativeTo(root).invariantSeparatorsPath to MiniAppResourceKeys.declaredIn(file)
        }
        val failures = MiniAppResourceKeys.violations(keyPrefix.get(), keysByFile)
        check(failures.isEmpty()) {
            "Mini-app resource keys become app-wide Android resource names and must be namespaced:\n" +
                failures.joinToString("\n")
        }
    }
}
