package org.rsmod.api.cheat

import com.github.michaelbull.logging.InlineLogger
import dev.or2.central.account.Rights
import org.rsmod.api.player.output.mes
import org.rsmod.game.cheat.Cheat
import org.rsmod.game.cheat.CheatHandler
import org.rsmod.game.entity.Player

private val logger = InlineLogger()

@DslMarker private annotation class CheatBuilderDsl

@CheatBuilderDsl
public class CheatHandlerBuilder(public val command: String) {
    public var desc: String? = null
    public var requiredRights: Rights? = null
    public var requiresDev: Boolean = false

    /** Index of the argument holding a target player's name; recorded in the staff audit log. */
    public var targetArg: Int? = null
    public var invalidArgs: String? = null
    public var invalidRights: String? = null
    public var exception: String? = DEFAULT_EXCEPTION

    private var cheat: (Cheat.() -> Unit)? = null

    public fun build(): CheatHandler {
        val cheat = cheat ?: error("`cheat` must be set.")
        val desc = desc ?: error("`desc` must be set.")
        val argsErr = invalidArgs ?: DEFAULT_ARG_ERR
        val action = wrapCheat(argsErr, invalidRights, exception, requiredRights, cheat)
        return CheatHandler(
            desc,
            action,
            cheat.javaClass.classLoader,
            requiredRights = requiredRights,
            requiresDev = requiresDev,
        )
    }

    public fun cheat(cheat: Cheat.() -> Unit) {
        this.cheat = cheat
    }

    private fun wrapCheat(
        invalidArgsMsg: String,
        invalidRightsMsg: String?,
        exceptionMsg: String?,
        requiredRights: Rights?,
        cheat: Cheat.() -> Unit,
    ): Cheat.() -> Unit = action@{
        if (!isAllowed(player, requiredRights, requiresDev)) {
            invalidRightsMsg?.let(player::mes)
            return@action
        }
        if (isStaffCommand(requiredRights, requiresDev)) {
            runCatching { auditStaffCommand(this, targetArg) }
        }
        try {
            cheat()
        } catch (_: NumberFormatException) {
            player.mes(invalidArgsMsg)
        } catch (_: IndexOutOfBoundsException) {
            player.mes(invalidArgsMsg)
        } catch (e: Exception) {
            exceptionMsg?.let(player::mes)
            logger.error(e) { "Error executing command `$command` for player: $player." }
        }
    }

    public companion object {
        public fun isAllowed(player: Player, requiredRights: Rights?, requiresDev: Boolean): Boolean =
            when {
                requiresDev -> player.dev
                requiredRights != null -> player.hasRights(requiredRights)
                else -> true
            }

        public fun isStaffCommand(requiredRights: Rights?, requiresDev: Boolean): Boolean =
            requiresDev || (requiredRights != null && requiredRights.isAtLeast(Rights.MOD))

        private fun auditStaffCommand(cheat: Cheat, targetArg: Int?) {
            val player = cheat.player
            val characterId = runCatching { player.characterId }.getOrDefault(-1)
            val text = (listOf(cheat.command) + cheat.rawArgs).joinToString(" ")
            val target = targetArg?.let { cheat.rawArgs.getOrNull(it) }?.replace('_', ' ')
            StaffAudit.record(
                StaffCommandRecord(
                    staffCharacterId = characterId,
                    staffName = player.displayName,
                    command = "::$text",
                    target = target,
                    atMillis = System.currentTimeMillis(),
                )
            )
        }

        public const val DEFAULT_ARG_ERR: String = "Invalid arguments!"
        public const val DEFAULT_EXCEPTION: String =
            "Uncaught exception! Please report this to an Administrator."
    }
}
