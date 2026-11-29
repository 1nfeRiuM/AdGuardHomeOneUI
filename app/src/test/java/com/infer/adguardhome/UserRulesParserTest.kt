package com.infer.adguardhome

import com.infer.adguardhome.core.model.AdGuardFormatters
import com.infer.adguardhome.core.model.UserRuleKind
import com.infer.adguardhome.core.model.UserRulesParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRulesParserTest {

    @Test
    fun `parses banner categories, notes, rewrite targets, and disabled rules accurately`() {
        val input = listOf(
            "! =========================================",
            "! 1. НЕЙРОСЕТИ И AI",
            "! =========================================",
            "! OpenAI & ChatGPT",
            "||chatgpt.com^\$dnsrewrite=185.58.204.40",
            "! [OFF] ||openai.com^\$dnsrewrite=185.58.204.40",
            "||oaistatic.com^\$dnsrewrite=185.58.204.40",
            "",
            "! =========================================",
            "! 2. ИСКЛЮЧЕНИЯ",
            "! =========================================",
            "@@||api.github.com^",
        )

        val groups = UserRulesParser.parse(input)
        assertEquals(2, groups.size)
        assertEquals("1. НЕЙРОСЕТИ И AI", groups[0].name)
        assertEquals(3, groups[0].rules.size)

        val first = groups[0].rules[0]
        assertEquals("chatgpt.com", first.domain)
        assertEquals(UserRuleKind.REWRITE, first.kind)
        assertEquals("185.58.204.40", first.rewriteTarget)
        assertEquals("OpenAI & ChatGPT", first.note)
        assertTrue(first.enabled)

        val disabled = groups[0].rules[1]
        assertEquals("openai.com", disabled.domain)
        assertFalse(disabled.enabled)

        val targets = UserRulesParser.extractRewriteTargets(groups)
        assertEquals(listOf("185.58.204.40"), targets)

        val serialized = UserRulesParser.serialize(groups)
        val reparsed = UserRulesParser.parse(serialized)
        assertEquals(groups.map { it.name }, reparsed.map { it.name })
        assertEquals(groups[0].rules.map { it.rawRule to it.enabled }, reparsed[0].rules.map { it.rawRule to it.enabled })
    }

    @Test
    fun `auto sort assigns rich categories and matches existing user category headers`() {
        val raw = listOf(
            "||youtube.com^\$dnsrewrite=185.58.204.40",
            "||gemini.google.com^\$dnsrewrite=185.58.204.40",
            "||chatgpt.com^\$dnsrewrite=185.58.204.40",
            "||binance.com^\$dnsrewrite=185.58.204.40",
            "||ozon.ru^",
            "||doubleclick.net^",
            "||custom-unknown.lan^",
        )
        val sorted = UserRulesParser.autoSortAndCategorize(UserRulesParser.parse(raw))
        val ai = sorted.first { it.name == "Нейросети и AI" }
        assertEquals(listOf("chatgpt.com", "gemini.google.com"), ai.rules.map { it.domain })
        assertTrue(sorted.any { it.name == "Видео, музыка и стриминг" })
        assertTrue(sorted.any { it.name == "Финансы, банки и крипто" })
        assertTrue(sorted.any { it.name == "Покупки и маркетплейсы" })
        assertTrue(sorted.any { it.name == "Реклама, трекеры и телеметрия" })
        assertTrue(sorted.any { it.name == "Блокировки" })

        // Smart matching into existing numbered user categories
        val existingCats = listOf("1. НЕЙРОСЕТИ И AI", "2. IT-СЕРВИСЫ И РАЗРАБОТКА")
        val addedAi = UserRulesParser.createParsedRule(
            rawRule = "||perplexity.ai^\$dnsrewrite=185.58.204.40",
            category = null,
            existingCategories = existingCats,
        )
        assertEquals("1. НЕЙРОСЕТИ И AI", addedAi.category)

        val addedDev = UserRulesParser.createParsedRule(
            rawRule = "||vercel.com^\$dnsrewrite=185.58.204.40",
            category = null,
            existingCategories = existingCats,
        )
        assertEquals("2. IT-СЕРВИСЫ И РАЗРАБОТКА", addedDev.category)
    }

    @Test
    fun `formatters round elapsed ms cleanly and localize reasons`() {
        assertEquals("0.13 мс", AdGuardFormatters.formatElapsedMs("0.13419899999999998"))
        assertEquals("9.48 мс", AdGuardFormatters.formatElapsedMs("9.484385999999999"))
        assertEquals("11.9 мс", AdGuardFormatters.formatElapsedMs("11.852115999999999"))
        assertEquals("Перезаписано пользовательским правилом", AdGuardFormatters.humanReason("RewriteRule"))
    }
}
