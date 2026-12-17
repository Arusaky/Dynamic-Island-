package com.akira.island.core

import com.akira.island.data.AppLanguage
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Translation tables are data: validate their contract without starting Android. */
class TranslationAssetsTest {
    private val assets = File("src/main/assets/i18n")
    private val placeholders = Regex("\\{\\d+\\}|%(?:\\d+\\$)?(?:\\.\\d+)?[sdf]")
    private val resourcePlaceholders = Regex("\\{\\d+\\}|%%|%(?:\\d+\\$)?(?:\\.\\d+)?[sdf]")
    private val resourceString = Regex("""<string name="([^"]+)">([^<]*)</string>""")

    @Test
    fun translatedTablesCoverExistingStringsAndPreserveFormatting() {
        val baseline = Json.parseToJsonElement(File(assets, "fr.json").readText()).jsonObject.keys
        for (language in listOf("id", "pt", "kk", "fr", "es")) {
            val table = Json.parseToJsonElement(File(assets, "$language.json").readText()).jsonObject
            assertEquals("$language must cover the same strings as the other translations", baseline, table.keys)
            for ((key, value) in table) {
                val text = value.jsonPrimitive.content
                assertTrue("$language has an empty translation for $key", text.isNotBlank())
                assertEquals("$language changed placeholders for $key",
                    placeholders.findAll(key).map { it.value }.sorted().toList(),
                    placeholders.findAll(text).map { it.value }.sorted().toList())
            }
        }
    }

    @Test
    fun extendedTablesIncludeTheExistingCatalogAndPreservePlaceholders() {
        val baseline = Json.parseToJsonElement(File(assets, "fr.json").readText()).jsonObject.keys
        for (language in listOf("tr", "uk", "zh")) {
            val table = Json.parseToJsonElement(File(assets, "$language.json").readText()).jsonObject
            assertTrue("$language must cover the baseline catalog", table.keys.containsAll(baseline))
            for ((key, value) in table) {
                val text = value.jsonPrimitive.content
                assertTrue("$language has an empty translation for $key", text.isNotBlank())
                assertEquals("$language changed placeholders for $key",
                    placeholders.findAll(key).map { it.value }.sorted().toList(),
                    placeholders.findAll(text).map { it.value }.sorted().toList())
            }
        }
    }

    @Test
    fun translatedLanguagesAreSelectable() {
        assertEquals("id", AppLanguage.ID.code)
        assertEquals("pt", AppLanguage.PT.code)
        assertEquals("kk", AppLanguage.KK.code)
        assertEquals("fr", AppLanguage.FR.code)
        assertEquals("es", AppLanguage.ES.code)
        assertEquals("tr", AppLanguage.TR.code)
        assertEquals("uk", AppLanguage.UK.code)
        assertEquals("Українська", AppLanguage.UK.title)
        assertEquals("zh", AppLanguage.ZH.code)
        assertEquals("简体中文", AppLanguage.ZH.title)
        assertTrue("zh" in Lang.codes)
    }

    @Test
    fun simplifiedChineseResourcesCoverBaseStringsAndPreservePlaceholders() {
        for (name in listOf("strings.xml", "settings_screens.xml")) {
            val base = resourceStrings("src/main/res/values/$name")
            val chinese = resourceStrings("src/main/res/values-zh-rCN/$name")
            assertEquals("zh-rCN must define the same $name entries as the base", base.keys, chinese.keys)
            for ((key, source) in base) {
                val text = chinese.getValue(key)
                assertTrue("zh-rCN has an empty $name:$key", text.isNotBlank())
                assertEquals("zh-rCN changed placeholders in $name:$key",
                    resourcePlaceholders.findAll(source).map { it.value }.sorted().toList(),
                    resourcePlaceholders.findAll(text).map { it.value }.sorted().toList())
            }
        }
    }

    private fun resourceStrings(path: String): Map<String, String> =
        resourceString.findAll(File(path).readText()).associate { it.groupValues[1] to it.groupValues[2] }
}
