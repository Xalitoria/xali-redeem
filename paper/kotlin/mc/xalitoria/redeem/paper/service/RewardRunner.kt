package mc.xalitoria.redeem.paper.service

import com.xalitoria.util.paper.runConsoleCommand
import com.xalitoria.util.message.send
import com.xalitoria.util.message.toComponent
import com.xalitoria.util.strings.verbatim
import mc.xalitoria.redeem.paper.XaliRedeem
import mc.xalitoria.redeem.paper.XaliRedeem.Companion.debug
import mc.xalitoria.redeem.paper.external.Placeholders
import mc.xalitoria.redeem.paper.voucher.Voucher
import net.kyori.adventure.text.format.TextDecoration
import net.xalitoria.redeem.PendingReward
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

/** Does what a voucher's `rewards` or a dynamic [PendingReward] says. Called on the player's own thread. */
class RewardRunner(private val plugin: XaliRedeem) {
    /** Strips ISO control characters so player/item/PAPI input cannot inject control sequences into commands. */
    private fun cleanCommand(text: String): String = text.filterNot { it.isISOControl() }.trim().removePrefix("/")

    private val PAPI_TOKEN = Regex("%[^%\\s]+%")

    private fun expandPlaceholders(player: Player, text: String, verbatimInput: Boolean): String {
        if (!plugin.hasPlaceholders || '%' !in text) return text
        if (!verbatimInput) return Placeholders.parse(player, text)
        return PAPI_TOKEN.replace(text) { match ->
            val raw = match.value
            val parsed = Placeholders.parse(player, raw)
            if (parsed != raw) parsed.verbatim() else raw
        }
    }

    /** [text] with what is known about the redeeming filled in, and PlaceholderAPI's placeholders when it is installed. */
    fun fill(player: Player, voucher: Voucher, text: String, verbatimInput: Boolean = false): String = expandPlaceholders(
        player,
        text.replace("{player}", if (verbatimInput) player.name.verbatim() else player.name)
            .replace("{uuid}", player.uniqueId.toString())
            .replace("{voucher}", voucher.id)
            .replace("{name}", voucher.name),
        verbatimInput,
    )

    fun fillPending(player: Player, reward: PendingReward, text: String, verbatimInput: Boolean = false): String =
        expandPlaceholders(player, text, verbatimInput)
            .replace("{player}", if (verbatimInput) player.name.verbatim() else player.name)
            .replace("{uuid}", player.uniqueId.toString())
            .replace("{name}", if (verbatimInput) reward.title.verbatim() else reward.title.filterNot { it.isISOControl() })

    fun run(player: Player, voucher: Voucher) {
        val rewards = voucher.config.rewards

        // Console commands belong to the global region on Folia; they are queued in order.
        for (command in rewards.commands) {
            val line = cleanCommand(fill(player, voucher, command))
            if (line.isEmpty()) continue
            debug("Console runs for {0}: {1}", player.name, line)
            plugin.runConsoleCommand(line)
        }
        for (command in rewards.playerCommands) {
            val line = cleanCommand(fill(player, voucher, command))
            if (line.isEmpty()) continue
            debug("{0} runs: {1}", player.name, line)
            player.performCommand(line)
        }

        val leftover = player.inventory.addItem(*rewards.items.map { reward ->
            ItemStack(reward.type(), reward.amount).apply {
                if (reward.name != null || reward.lore.isNotEmpty()) editMeta { meta ->
                    reward.name?.let { meta.customName(fill(player, voucher, it, verbatimInput = true).toComponent().decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE)) }
                    if (reward.lore.isNotEmpty())
                        meta.lore(reward.lore.map { fill(player, voucher, it, verbatimInput = true).toComponent().decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE) })
                }
            }
        }.toTypedArray())
        // The conditions asked for room, but a voucher without the condition (or an inventory that filled meanwhile) must not lose its items.
        for (stack in leftover.values) player.world.dropItemNaturally(player.location, stack)

        for (line in rewards.message) player send fill(player, voucher, line, verbatimInput = true)
        if (rewards.broadcast.isNotEmpty()) {
            val lines = rewards.broadcast.map { fill(player, voucher, it, verbatimInput = true).toComponent() }
            for (viewer in plugin.server.onlinePlayers) lines.forEach(viewer::sendMessage)
        }
    }

    fun runPending(player: Player, reward: PendingReward) {
        for (command in reward.commands) {
            val line = cleanCommand(fillPending(player, reward, command))
            if (line.isEmpty()) continue
            debug("Console runs pending reward for {0}: {1}", player.name, line)
            plugin.runConsoleCommand(line)
        }
        for (command in reward.playerCommands) {
            val line = cleanCommand(fillPending(player, reward, command))
            if (line.isEmpty()) continue
            debug("{0} runs pending reward: {1}", player.name, line)
            player.performCommand(line)
        }

        val items = reward.items
        if (items.isNotEmpty()) {
            val split = ArrayList<ItemStack>(items.size)
            for (raw in items) {
                if (raw.isEmpty || raw.amount <= 0) continue
                val maxStack = raw.maxStackSize.coerceAtLeast(1)
                var remaining = raw.amount
                while (remaining > 0) {
                    val take = minOf(remaining, maxStack)
                    split.add(raw.clone().apply { amount = take })
                    remaining -= take
                }
            }
            if (split.isNotEmpty()) {
                for (stack in player.inventory.addItem(*split.toTypedArray()).values)
                    player.world.dropItemNaturally(player.location, stack)
            }
        }

        for (line in reward.messages) player send fillPending(player, reward, line, verbatimInput = true)
        if (reward.broadcasts.isNotEmpty()) {
            val lines = reward.broadcasts.map { fillPending(player, reward, it, verbatimInput = true).toComponent() }
            for (viewer in plugin.server.onlinePlayers) lines.forEach(viewer::sendMessage)
        }
    }
}
