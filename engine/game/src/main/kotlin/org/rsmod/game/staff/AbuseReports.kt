package org.rsmod.game.staff

import org.rsmod.game.entity.Player

/** Every abuse report the client sends is handed to [sink]; a plugin installs it to handle them. */
public object AbuseReports {
    @Volatile public var sink: ((Player, String, Int, Boolean) -> Unit)? = null

    public fun submit(reporter: Player, name: String, ruleId: Int, mute: Boolean) {
        sink?.invoke(reporter, name, ruleId, mute)
    }
}
