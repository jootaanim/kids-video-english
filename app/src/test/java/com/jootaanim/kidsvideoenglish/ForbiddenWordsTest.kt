package com.jootaanim.kidsvideoenglish

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Asserts that no third-party brand words or assistant-call words appear anywhere in the project
 * (app code, resources for all 10 languages, docs, store assets text, tests, README).
 *
 * The needles are built from character codes so this test file itself also stays clean.
 */
class ForbiddenWordsTest {

    private fun needle(vararg codes: Int): String = String(CharArray(codes.size) { codes[it].toChar() })

    private val needles: List<String> = listOf(
        needle(0x74, 0x6f, 0x73, 0x73),       // 4-letter T word
        needle(0x70, 0x69, 0x63, 0x6b, 0x6c, 0x65),
        needle(0xD1A0, 0xC2A4),               // Korean word 1
        needle(0xD53C, 0xD06C)                // Korean word 2
    )

    private val textExtensions = setOf("kt", "kts", "xml", "md", "html", "css", "js", "txt", "json", "properties", "pro", "py", "gitignore")

    private fun projectRoot(): File {
        val prop = System.getProperty("project.root")
        if (!prop.isNullOrBlank()) {
            val f = File(prop)
            if (f.isDirectory) return f
        }
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile ?: return@repeat
        }
        return File(System.getProperty("user.dir") ?: ".").absoluteFile
    }

    private fun collectFiles(root: File): List<File> {
        val result = mutableListOf<File>()
        if (!root.exists()) return result
        root.walkTopDown()
            .onEnter { dir ->
                val name = dir.name
                name != ".git" && name != "build" && name != ".gradle" && name != ".idea" && name != "wrapper"
            }
            .filter { it.isFile }
            .forEach { file ->
                val ext = file.extension.lowercase()
                if (ext in textExtensions || file.name == ".gitignore") {
                    result += file
                }
            }
        return result
    }

    @Test
    fun noForbiddenWordsAnywhereInProject() {
        val root = projectRoot()
        val files = collectFiles(root)
        assertTrue("Expected to scan many project files, got ${files.size}", files.size >= 20)

        val hits = mutableListOf<String>()
        for (file in files) {
            val text = try {
                file.readText(Charsets.UTF_8)
            } catch (e: Exception) {
                continue
            }
            val lower = text.lowercase()
            for (n in needles) {
                if (lower.contains(n.lowercase())) {
                    hits += "${file.relativeTo(root).path} contains forbidden needle #${needles.indexOf(n)}"
                }
            }
        }
        assertEquals("Forbidden words found: $hits", 0, hits.size)
    }

    @Test
    fun scansTenLanguageResources() {
        val root = projectRoot()
        val resDir = File(root, "app/src/main/res")
        val required = listOf(
            "values", "values-ko", "values-ja", "values-zh-rTW", "values-es",
            "values-pt-rBR", "values-de", "values-fr", "values-in", "values-vi"
        )
        for (dir in required) {
            val strings = File(resDir, "$dir/strings.xml")
            assertTrue("Missing strings.xml for $dir", strings.isFile)
            val text = strings.readText()
            assertTrue("$dir strings.xml is too small", text.length > 1500)
        }
    }
}
