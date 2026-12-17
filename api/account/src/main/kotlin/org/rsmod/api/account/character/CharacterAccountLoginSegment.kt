package org.rsmod.api.account.character

import dev.or2.central.account.AccountData

public data class CharacterAccountLoginSegment(
    public val wrapped: AccountData,
    public val dev: Boolean = false,
    public val saveVersion: Long? = null,
) : CharacterDataStage.Segment
