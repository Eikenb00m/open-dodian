package org.rsmod.game.staff

import dev.or2.central.account.Rights

/**
 * Staff ranks as stored in `accounts.rights`. The library's [Rights] stops at administrator, so dev
 * is a `DEV` token next to `ADMINISTRATOR`; the library ignores tokens it does not know.
 */
public enum class AccountRank(
    public val label: String,
    public val rights: Rights,
    public val dev: Boolean,
) {
    NORMAL("normal", Rights.NONE, false),
    MOD("mod", Rights.MOD, false),
    ADMIN("admin", Rights.ADMINISTRATOR, false),
    DEV("dev", Rights.ADMINISTRATOR, true),
    ;

    public val rightsColumn: String
        get() =
            when (this) {
                NORMAL -> ""
                MOD -> Rights.MOD.name
                ADMIN -> Rights.ADMINISTRATOR.name
                DEV -> "${Rights.ADMINISTRATOR.name},$DEV_TOKEN"
            }

    public companion object {
        public const val DEV_TOKEN: String = "DEV"

        public fun parse(text: String): AccountRank? =
            entries.firstOrNull { it.label.equals(text.trim(), ignoreCase = true) }

        public fun hasDevToken(column: String?): Boolean =
            column?.split(',')?.any { it.trim().equals(DEV_TOKEN, ignoreCase = true) } == true

        public fun fromRightsColumn(column: String?): AccountRank {
            if (hasDevToken(column)) return DEV
            return when (Rights.fromRightsColumn(column)) {
                Rights.ADMINISTRATOR -> ADMIN
                Rights.MOD -> MOD
                else -> NORMAL
            }
        }
    }
}
