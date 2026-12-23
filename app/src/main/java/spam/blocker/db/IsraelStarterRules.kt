package spam.blocker.db

import android.content.Context
import androidx.core.content.edit
import spam.blocker.def.Def

/**
 * Israeli starter number rules for this personal build.
 * Seeded once on a fresh install as ordinary [RegexRule]s the user can edit or delete.
 */
object IsraelStarterRules {
    const val PREF_SEEDED = "israel_starter_rules_seeded"

    const val PREMIUM_PATTERN = "(972)?19(0[0-2]|19)\\d{6}"
    const val M2M_PATTERN = "(972)?551[6-9]\\d{5}"
    const val MALFORMED_PATTERN = "9720\\d{7,10}"
    const val WANGIRI_PATTERN = "(?:\\+|00)(222|237|249|255|881|882|883|992)[0-9\\-\\s()]{5,15}"
    const val PBX_055_PATTERN = "(972)?55((20|21|43)\\d{5}|(40[34]|410|44[01345]|45\\d|461|80[02]|86[02])\\d{4})"
    const val PREPAID_PATTERN = "(972)?5591\\d{5}"
    const val FISHERMAN_PATTERN = "(972)?(5299|5080|5050|5362|5577|5593)\\d{5}"
    const val VOIP_073_PATTERN = "(972)?738(0\\d|5\\d|8[0-358])\\d{4}"
    const val VOIP_079_PATTERN = "(972)?79[2-9]\\d{6}"

    fun shouldSeed(alreadySeeded: Boolean, existingRuleCount: Int): Boolean {
        return !alreadySeeded && existingRuleCount == 0
    }

    fun rules(): List<RegexRule> {
        val callAndSms = Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS
        fun block(pattern: String, description: String, rawNumber: Boolean = false) = RegexRule(
            pattern = pattern,
            patternFlags = if (rawNumber) Def.FLAG_REGEX_RAW_NUMBER else Def.DefaultRegexFlags,
            description = description,
            priority = 5,
            isBlacklist = true,
            flags = callAndSms,
            blockType = Def.BLOCK_TYPE_REJECT,
        )
        fun silence(pattern: String, description: String) = RegexRule(
            pattern = pattern,
            description = description,
            priority = 3,
            isBlacklist = true,
            flags = callAndSms,
            blockType = Def.BLOCK_TYPE_SILENCE,
        )
        return listOf(
            block(PREMIUM_PATTERN, "Israeli premium-rate & adult services (1-900 / 1-901 / 1-902 / 1-919)"),
            block(M2M_PATTERN, "055 M2M-only sub-ranges (055-16 to 055-19)"),
            block(MALFORMED_PATTERN, "Malformed +972-0... spoofed Israeli caller ID"),
            block(
                WANGIRI_PATTERN,
                "High-risk foreign Wangiri / satellite scam country codes",
                rawNumber = true,
            ),
            silence(PBX_055_PATTERN, "055 cloud-PBX / VoIP business-dialer sub-ranges"),
            silence(PREPAID_PATTERN, "055-91 Prepaid-Only sub-range (019 Telzar)"),
            silence(FISHERMAN_PATTERN, "Fisherman-flagged high-spam mobile sub-ranges (052-99, 050-80, 050-50, 053-62, 055-77, 055-93)"),
            silence(VOIP_073_PATTERN, "073-8 cloud-PBX / call-center VoIP sub-ranges"),
            silence(VOIP_079_PATTERN, "079 small-VoIP / MVNO non-geographic prefix"),
        )
    }

    fun seedIfNeeded(ctx: Context) {
        val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val alreadySeeded = prefs.getBoolean(PREF_SEEDED, false)
        val table = NumberRegexTable()
        if (shouldSeed(alreadySeeded, table.count(ctx))) {
            rules().forEach { table.addNew(ctx, it) }
        }
        if (!alreadySeeded) {
            prefs.edit { putBoolean(PREF_SEEDED, true) }
        }
    }
}
