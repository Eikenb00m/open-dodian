package org.rsmod.api.net.rsprot.handlers

import net.rsprot.protocol.game.incoming.misc.user.SendSnapshot
import org.rsmod.game.entity.Player
import org.rsmod.game.staff.AbuseReports

class SendSnapshotHandler : MessageHandler<SendSnapshot> {
    override fun handle(player: Player, message: SendSnapshot) {
        AbuseReports.submit(player, message.name, message.ruleId, message.mute)
    }
}
