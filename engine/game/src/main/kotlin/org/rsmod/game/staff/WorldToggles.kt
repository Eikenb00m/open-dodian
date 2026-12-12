package org.rsmod.game.staff

/** World-wide switches staff can flip with the `::toggle*` commands. */
public object WorldToggles {
    @Volatile public var yell: Boolean = true

    @Volatile public var trade: Boolean = true

    @Volatile public var drop: Boolean = true

    @Volatile public var shop: Boolean = true

    @Volatile public var bank: Boolean = true

    @Volatile public var pvp: Boolean = true

    @Volatile public var duel: Boolean = true
}
