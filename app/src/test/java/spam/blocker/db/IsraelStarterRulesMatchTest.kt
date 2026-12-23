package spam.blocker.db

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import spam.blocker.def.Def
import spam.blocker.util.Util
import spam.blocker.util.hasFlag
import spam.blocker.util.regexMatches

/**
 * Verifies the Israeli starter regexes against SpamBlocker's real matching path:
 * [Util.clearNumber] unless Raw Number is set, then full-string [regexMatches].
 */
class IsraelStarterRulesMatchTest {

    private fun matches(rule: RegexRule, rawNumber: String): Boolean {
        val target = if (rule.patternFlags.hasFlag(Def.FLAG_REGEX_RAW_NUMBER)) {
            rawNumber
        } else {
            Util.clearNumber(rawNumber)
        }
        return rule.pattern.regexMatches(target, rule.patternFlags)
    }

    private fun byPattern(pattern: String): RegexRule {
        return IsraelStarterRules.rules().first { it.pattern == pattern }
    }

    @Test
    fun starterRulesAreOrdinaryEditableNumberRules() {
        val rules = IsraelStarterRules.rules()
        assertEquals(9, rules.size)
        assertTrue(rules.none { it.pattern.contains("(?!972)") })
        rules.forEach { rule ->
            assertTrue(rule.isBlacklist)
            assertTrue(rule.flags.hasFlag(Def.FLAG_FOR_CALL))
            assertTrue(rule.description.isNotBlank())
        }
        val block = rules.filter { it.priority == 5 }
        val silence = rules.filter { it.priority == 3 }
        assertEquals(4, block.size)
        assertEquals(5, silence.size)
        block.forEach { assertEquals(Def.BLOCK_TYPE_REJECT, it.blockType) }
        silence.forEach { assertEquals(Def.BLOCK_TYPE_SILENCE, it.blockType) }
        assertTrue(byPattern(IsraelStarterRules.WANGIRI_PATTERN).patternFlags.hasFlag(Def.FLAG_REGEX_RAW_NUMBER))
        rules.filter { it.pattern != IsraelStarterRules.WANGIRI_PATTERN }.forEach {
            assertFalse(it.patternFlags.hasFlag(Def.FLAG_REGEX_RAW_NUMBER))
        }
    }

    @Test
    fun premiumRateNumbersMatchAndTollFreeDoesNot() {
        val rule = byPattern(IsraelStarterRules.PREMIUM_PATTERN)
        listOf("1-900-721-234", "1900721234", "+972-1900-721234", "1901721234", "1919721234").forEach {
            assertTrue(matches(rule, it), "should match $it")
        }
        listOf("1-700-700-123", "1-800-200-300", "1-599-500-600", "052-123-4567").forEach {
            assertFalse(matches(rule, it), "should not match $it")
        }
    }

    @Test
    fun m2m055RangesMatchAndConsumer055DoesNot() {
        val rule = byPattern(IsraelStarterRules.M2M_PATTERN)
        listOf("055-161-2345", "+972-55-161-2345", "00972551712345", "055-191-2345").forEach {
            assertTrue(matches(rule, it), "should match $it")
        }
        listOf("055-400-1234", "055-221-2345", "055-961-2345", "052-123-4567").forEach {
            assertFalse(matches(rule, it), "should not match $it")
        }
    }

    @Test
    fun malformed9720CallerIdMatchesAndValidIsraeliDoesNot() {
        val rule = byPattern(IsraelStarterRules.MALFORMED_PATTERN)
        listOf("+9720521234567", "+972-03-1234567", "009720551234567").forEach {
            assertTrue(matches(rule, it), "should match $it")
        }
        listOf("+972521234567", "052-123-4567", "+97231234567", "03-123-4567").forEach {
            assertFalse(matches(rule, it), "should not match $it")
        }
    }

    @Test
    fun wangiriRawNumberRuleDoesNotCollideWithDomesticLandlines() {
        val rule = byPattern(IsraelStarterRules.WANGIRI_PATTERN)
        listOf("+222 12345678", "0022212345678", "+237-612345678", "+88112345678").forEach {
            assertTrue(matches(rule, it), "should match $it")
        }
        listOf("02-221-2345", "02-371-2345", "02-491-2345", "08-812-3456", "052-123-4567").forEach {
            assertFalse(matches(rule, it), "should not match $it")
        }
    }

    @Test
    fun silenceRulesMatchDocumentedSpamRanges() {
        val pbx = byPattern(IsraelStarterRules.PBX_055_PATTERN)
        listOf("055-201-2345", "+972-55-211-2345", "055-404-1234").forEach {
            assertTrue(matches(pbx, it))
        }
        listOf("055-400-1234", "055-401-1234", "055-465-1234").forEach {
            assertFalse(matches(pbx, it))
        }

        val prepaid = byPattern(IsraelStarterRules.PREPAID_PATTERN)
        listOf("055-910-1234", "+972-55-919-8765").forEach { assertTrue(matches(prepaid, it)) }
        listOf("055-920-1234", "055-961-2345", "055-400-1234").forEach { assertFalse(matches(prepaid, it)) }

        val fisherman = byPattern(IsraelStarterRules.FISHERMAN_PATTERN)
        listOf("052-991-2345", "+972-52-999-8888", "050-801-2345").forEach { assertTrue(matches(fisherman, it)) }
        listOf("052-123-4567", "054-123-4567", "055-961-2345").forEach { assertFalse(matches(fisherman, it)) }

        val voip073 = byPattern(IsraelStarterRules.VOIP_073_PATTERN)
        listOf("073-801-2345", "+972-73-853-1234", "073-881-2345").forEach { assertTrue(matches(voip073, it)) }
        listOf("073-212-3456", "073-312-3456", "073-712-3456").forEach { assertFalse(matches(voip073, it)) }

        val voip079 = byPattern(IsraelStarterRules.VOIP_079_PATTERN)
        listOf("079-212-3456", "+972-79-912-3456", "00972795123456").forEach { assertTrue(matches(voip079, it)) }
        listOf("077-212-3456", "072-212-3456", "074-712-3456").forEach { assertFalse(matches(voip079, it)) }
    }

    @Test
    fun ordinaryIsraeliMobileAndLandlineNumbersMatchNoStarterRule() {
        val ordinary = listOf(
            "052-123-4567",
            "054-987-6543",
            "050-123-4567",
            "053-123-4567",
            "058-123-4567",
            "+972-52-123-4567",
            "+972521234567",
            "00972521234567",
            "02-623-4567",
            "03-612-3456",
            "04-123-4567",
            "08-123-4567",
            "09-123-4567",
            "+972-3-612-3456",
            "055-400-1234",
            "055-961-2345",
            "072-212-3456",
            "077-212-3456",
            "073-212-3456",
            "1-700-700-123",
            "1-800-200-300",
            "02-221-2345",
            "08-812-3456",
            "09-720-1234",
        )
        val rules = IsraelStarterRules.rules()
        ordinary.forEach { number ->
            val hits = rules.filter { matches(it, number) }.map { it.description }
            assertTrue(hits.isEmpty(), "$number unexpectedly matched $hits")
        }
    }

    @Test
    fun seedOnlyOnFirstRunWhenTableIsEmpty() {
        assertTrue(IsraelStarterRules.shouldSeed(alreadySeeded = false, existingRuleCount = 0))
        assertFalse(IsraelStarterRules.shouldSeed(alreadySeeded = true, existingRuleCount = 0))
        assertFalse(IsraelStarterRules.shouldSeed(alreadySeeded = false, existingRuleCount = 3))
        assertFalse(IsraelStarterRules.shouldSeed(alreadySeeded = true, existingRuleCount = 3))
    }
}
