package com.yet.plugins.miniapp

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class MiniAppResourceKeysTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun `key prefix is the last project segment`() {
        assertEquals("snake_", MiniAppResourcePackage.keyPrefix(":game:snake"))
        assertEquals("counter_", MiniAppResourcePackage.keyPrefix(":miniapp:samples:counter"))
    }

    @Test
    fun `reads string, plural, image and file keys`() {
        val root = temporaryFolder.root
        val strings = root.write("base/strings.xml", """<resources><string name="snake_title">S</string></resources>""")
        val plurals = root.write("base/plurals.xml", """<resources><plural name="snake_points"><item quantity="one">1</item></plural></resources>""")
        val image = root.write("images/snake_icon.svg", "<svg/>")
        val file = root.write("files/levels.json", "{}")
        assertEquals(listOf("snake_title"), MiniAppResourceKeys.declaredIn(strings))
        assertEquals(listOf("snake_points"), MiniAppResourceKeys.declaredIn(plurals))
        assertEquals(listOf("snake_icon"), MiniAppResourceKeys.declaredIn(image))
        assertEquals(listOf("levels"), MiniAppResourceKeys.declaredIn(file))
    }

    @Test
    fun `unprefixed keys are violations`() {
        assertEquals(
            listOf(
                "src/commonMain/moko-resources/base/strings.xml: resource 'score' must start with 'snake_'",
                "src/commonMain/moko-resources/images/miniapp_icon.svg: resource 'miniapp_icon' must start with 'snake_'",
            ),
            MiniAppResourceKeys.violations(
                "snake_",
                mapOf(
                    "src/commonMain/moko-resources/images/miniapp_icon.svg" to listOf("miniapp_icon"),
                    "src/commonMain/moko-resources/base/strings.xml" to listOf("snake_title", "score"),
                ),
            ),
        )
    }

    private fun File.write(path: String, text: String): File = resolve(path).also {
        it.parentFile.mkdirs()
        it.writeText(text)
    }
}
