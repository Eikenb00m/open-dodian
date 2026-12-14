package org.rsmod.content.skills.magic.alchemy

object AlchemyWarning {
    /**
     * An alchemy spell warns before consuming an untradeable item (when that setting is on) or an
     * item whose Grand Exchange value is higher than the threshold; the alchemy value never counts.
     */
    fun required(
        tradeable: Boolean,
        warnUntradeables: Boolean,
        marketValue: Int,
        threshold: Int,
    ): Boolean = (!tradeable && warnUntradeables) || marketValue > threshold
}
