package com.mohitarora.dualclone

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Lint does not fail the build here, so this test keeps every translation complete and safe to format. */
class TranslationParityTest {

    private val res = File("src/main/res")
    private val placeholder = Regex("""%(\d+\$)?(\.\d+)?[sdf]""")

    /** Resource name to the placeholders it takes. A plural reports its "other" form, which every language has. */
    private fun read(folder: String, translatableOnly: Boolean): Map<String, List<String>> {
        val files = File(res, folder).listFiles { f -> f.name.startsWith("strings") }.orEmpty()
        return files.flatMap { file ->
            val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
            val nodes = root.childNodes
            (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
                .filterNot { translatableOnly && it.getAttribute("translatable") == "false" }
                .map { element ->
                    val text = if (element.tagName == "plurals") {
                        val items = element.getElementsByTagName("item")
                        (0 until items.length).map { items.item(it) as Element }.first { it.getAttribute("quantity") == "other" }.textContent
                    } else {
                        element.textContent
                    }
                    element.getAttribute("name") to placeholder.findAll(text).map { it.value }.sorted().toList()
                }
        }.toMap()
    }

    @Test
    fun everyTranslationHasTheSameStringsAndPlaceholdersAsEnglish() {
        val english = read("values", translatableOnly = true)
        val folders = res.listFiles { f -> f.name.startsWith("values-") && File(f, "strings.xml").exists() }.orEmpty()
        assertEquals(listOf("values-zh-rCN"), folders.map { it.name }.sorted())
        folders.forEach { folder ->
            val translated = read(folder.name, translatableOnly = false)
            assertEquals("${folder.name} names", english.keys.sorted(), translated.keys.sorted())
            english.forEach { (name, args) -> assertEquals("${folder.name} $name", args, translated[name]) }
        }
    }
}
