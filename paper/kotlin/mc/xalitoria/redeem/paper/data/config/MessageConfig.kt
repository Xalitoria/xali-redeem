package mc.xalitoria.redeem.paper.data.config

import com.charleskorn.kaml.YamlComment
import com.xalitoria.util.strings.PageMeta
import com.xalitoria.util.strings.SafeFiller
import com.xalitoria.util.strings.TimeWords
import com.xalitoria.util.serial.message.State
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import mc.xalitoria.redeem.paper.voucher.Condition
import com.xalitoria.util.strings.CommandMessages
import com.xalitoria.util.strings.Heading

/** What every heading starts with: the same colors in every Xali plugin. */
private const val HEAD = "${Heading.PREFIX}REDEEM${Heading.SUFFIX}"

private const val PREFIX = "$HEAD "

/**
 * Every message the plugin sends, in `language/<language>.yml`. A `{name}` is filled in by the plugin, and each message says which it takes. Text that players typed
 * is made safe on its way in (see `SafeFiller` in util); a voucher's name keeps its colors.
 */
@Serializable
data class MessageConfig(
    val commands: Commands = Commands(),
    val redeem: Redeem = Redeem(),
    @SerialName("status")
    val statuses: Statuses = Statuses(),
    val conditions: Conditions = Conditions(),
    val list: Listing = Listing(),
    val admin: Admin = Admin(),
    @YamlComment("The units of a time such as \"1 hour 5 minutes\": the words of the language, and what goes between the parts.")
    val words: TimeWords = TimeWords(),
) {
    /** Generic command, help, reload, and error templates. */
    @Serializable
    data class Commands(
        @SerialName("no-permission")
        val noPermission: String = CommandMessages.NO_PERMISSION,
        @SerialName("player-only")
        val playerOnly: String = CommandMessages.PLAYER_ONLY,
        @YamlComment("Placeholders: {player}")
        @SerialName("player-not-found")
        private val playerNotFound: String = CommandMessages.PLAYER_NOT_FOUND,
        @YamlComment("Placeholders: {input}")
        @SerialName("not-a-number")
        private val notANumber: String = CommandMessages.NOT_A_NUMBER,
        @YamlComment("Placeholders: {usage}")
        private val usage: String = CommandMessages.USAGE,
        @SerialName("menu-off")
        val menuOff: String = "&cThe voucher menu is not turned on; use /redeem list.",
        @YamlComment("Placeholders: {label}")
        private val help: String = """
            $HEAD &dHELP
            &d/{label} &r- open the voucher menu (or list your vouchers)
            &d/{label} &rlist [page] &7- your vouchers and pending rewards in chat
            &d/{label} &rall &7- claim all ready pending rewards
            &d/{label} &r<voucher> &7- redeem a voucher
        """.trimIndent(),
        @YamlComment("Placeholders: {label}")
        @SerialName("admin-help")
        private val adminHelp: String = """
            &d/{label} &radmin give <player> <voucher> [amount] &7- give a player vouchers
            &d/{label} &radmin take <player> <voucher> [amount] &7- take vouchers away
            &d/{label} &radmin balance <player> &7- what a player holds and has used
            &d/{label} &radmin pending <player> &7- list a player's stored pending rewards
            &d/{label} &radmin reset <player> <voucher> &7- start a player's cooldown and limit of a voucher again
            &d/{label} &radmin open <player> &7- open the menu for a player
            &d/{label} &radmin menus reset [menu] &7- put the shipped menu back, keeping yours as .conf.bak
            &d/{label} &radmin reload|debug
        """.trimIndent(),
        @YamlComment("Placeholders: {vouchers}")
        private val reload: String = "Configuration reloaded: {vouchers|number} {vouchers|plural:voucher,vouchers}.",
        @YamlComment("Placeholders: {reason}")
        @SerialName("reload-failed")
        private val reloadFailed: String = CommandMessages.RELOAD_FAIL,
        @YamlComment("Placeholders: {reason}")
        @SerialName("voucher-error")
        private val voucherError: String = "Voucher not loaded, {reason}",
        @YamlComment("Said when /<command> admin debug turns the debug log on or off.")
        val debug: State = State(CommandMessages.DEBUG_ON, CommandMessages.DEBUG_OFF),
        @SerialName("unexpected-error")
        val unexpectedError: String = CommandMessages.UNEXPECTED_ERROR,
    ) {
        fun playerNotFound(filler: SafeFiller, name: String): String = filler.fill(playerNotFound, "player" to name)
        fun notANumber(filler: SafeFiller, text: String): String = filler.fill(notANumber, "input" to text)
        fun usage(filler: SafeFiller, text: String): String = filler.fill(usage, "usage" to text)
        fun help(filler: SafeFiller, label: String, admin: Boolean): String =
            filler.fill(help, "label" to label) + if (admin) "\n" + filler.fill(adminHelp, "label" to label) else ""
        fun reload(filler: SafeFiller, vouchers: Int): String = filler.fill(reload, "vouchers" to vouchers)
        fun reloadFailed(filler: SafeFiller, reason: String): String = filler.fill(reloadFailed, "reason" to reason)
        fun voucherError(filler: SafeFiller, reason: String): String = filler.fill(voucherError, "reason" to reason)
    }

    /** Voucher redemption and pending-reward claim templates. */
    @Serializable
    data class Redeem(
        @YamlComment("Placeholders: {voucher}")
        @SerialName("unknown-voucher")
        private val unknownVoucher: String = "&cThere is no voucher called {voucher}.",
        @YamlComment("Placeholders: {voucher}")
        @SerialName("not-held")
        private val notHeld: String = "&cYou don't have a {voucher}&c voucher.",
        @YamlComment("Placeholders: {voucher}")
        @SerialName("limit-reached")
        private val limitReached: String = "&cYou have redeemed {voucher}&c as often as you can.",
        @YamlComment("Placeholders: {voucher}, {time}")
        private val cooling: String = "&cYou can redeem {voucher}&c again in {time|duration}.",
        val busy: String = "&cOne moment, your last redeem is not finished.",
        @YamlComment("Placeholders: {voucher}")
        @SerialName("not-ready")
        private val notReady: String = "&cYou can't redeem {voucher}&c right now.",
        @YamlComment("Placeholders: {voucher}")
        private val redeemed: String = "$PREFIX&aYou redeemed {voucher}&a.",
        @YamlComment("Placeholders: {voucher}")
        @SerialName("interrupted")
        private val interrupted: String = "&c{voucher}&c could not be redeemed and was given back to you.",
        @YamlComment("Placeholders: {reward}")
        @SerialName("pending-received")
        private val pendingReceived: String = "$PREFIX&a{reward}&a was stored in &e/redeem&a for you to claim.",
        @SerialName("pending-not-found")
        val pendingNotFound: String = "&cThat pending reward is no longer available.",
        @YamlComment("Placeholders: {slots}, {reward}")
        @SerialName("pending-need-space")
        private val pendingNeedSpace: String = "&cYou need {slots|number} free inventory {slots|plural:slot,slots} to claim {reward}&c.",
        @SerialName("pending-none-ready")
        val pendingNoneReady: String = "&7No pending rewards could be claimed right now.",
        @YamlComment("Placeholders: {count}")
        @SerialName("pending-claimed-all")
        private val pendingClaimedAll: String = "$PREFIX&aClaimed {count|number} pending {count|plural:reward,rewards}.",
    ) {
        fun unknownVoucher(filler: SafeFiller, id: String): String = filler.fill(unknownVoucher, "voucher" to id)
        fun notHeld(filler: SafeFiller, voucher: String): String = filler.fillExcept(notHeld, setOf("voucher"), "voucher" to voucher)
        fun limitReached(filler: SafeFiller, voucher: String): String = filler.fillExcept(limitReached, setOf("voucher"), "voucher" to voucher)
        fun cooling(filler: SafeFiller, voucher: String, seconds: Long): String =
            filler.fillExcept(cooling, setOf("voucher"), "voucher" to voucher, "time" to seconds)
        fun notReady(filler: SafeFiller, voucher: String): String = filler.fillExcept(notReady, setOf("voucher"), "voucher" to voucher)
        fun redeemed(filler: SafeFiller, voucher: String): String = filler.fillExcept(redeemed, setOf("voucher"), "voucher" to voucher)
        fun interrupted(filler: SafeFiller, voucher: String): String = filler.fillExcept(interrupted, setOf("voucher"), "voucher" to voucher)
        fun pendingReceived(filler: SafeFiller, title: String): String = filler.fillExcept(pendingReceived, setOf("reward"), "reward" to title)
        fun pendingNeedSpace(filler: SafeFiller, slots: Int, title: String): String =
            filler.fillExcept(pendingNeedSpace, setOf("reward"), "slots" to slots, "reward" to title)
        fun pendingClaimedAll(filler: SafeFiller, count: Int): String = filler.fill(pendingClaimedAll, "count" to count)
    }

    /** What the menu and the list say about a voucher. They must not hold a `%`, which the menu takes out of what a catalog gives. */
    @Serializable
    data class Statuses(
        val ready: String = "&aClick to redeem",
        @SerialName("not-held")
        val notHeld: String = "&cYou don't have this one",
        @SerialName("limit-reached")
        val limitReached: String = "&cRedeemed as often as you can",
        @YamlComment("Placeholders: {time}")
        private val cooling: String = "&cAvailable in {time|duration}",
        @YamlComment("Placeholders: {reason}")
        private val blocked: String = "&c{reason}",
    ) {
        fun cooling(filler: SafeFiller, seconds: Long): String = filler.fill(cooling, "time" to seconds)
        fun blocked(filler: SafeFiller, reason: String): String = filler.fillExcept(blocked, setOf("reason"), "reason" to reason)
    }

    /** What a player is told when a condition of the voucher does not hold, unless the condition has a `message` of its own. */
    @Serializable
    data class Conditions(
        @YamlComment("Placeholders: {slots}")
        @SerialName("inventory-space")
        private val inventorySpace: String = "You need {slots|number} free inventory {slots|plural:slot,slots}.",
        val permission: String = "You can't redeem this.",
        @SerialName("no-permission")
        val noPermission: String = "You can't redeem this.",
        val world: String = "You can't redeem this in this world.",
        @YamlComment("Placeholders: {time}")
        private val playtime: String = "You have to have played for {time|duration} first.",
        val placeholder: String = "You don't meet the requirements for this.",
    ) {
        /** The text for [condition], which has its own `message` first. */
        fun failure(filler: SafeFiller, condition: Condition): String = condition.message ?: when (condition) {
            is Condition.InventorySpace -> filler.fill(inventorySpace, "slots" to condition.slots)
            is Condition.Permission, is Condition.PermissionAny -> permission
            is Condition.NoPermission -> noPermission
            is Condition.World -> world
            is Condition.Playtime -> filler.fill(playtime, "time" to condition.seconds)
            is Condition.Placeholder -> placeholder
        }
    }

    /** Chat `/redeem list` paging and row templates. */
    @Serializable
    data class Listing(
        @YamlComment("Placeholders: {previous_page}, {current_page}, {next_page}, {last_page}, {per_page}, {elements}, {command} (for page buttons)")
        private val header: String = "$PREFIX&dYour vouchers &7(page {current_page} of {last_page})",
        val empty: String = "&7You have nothing to redeem.",
        @YamlComment("Placeholders: {voucher}, {amount}, {status}")
        private val entry: String = "&d{voucher} &7x{amount} &8- {status}",
        @SerialName("click-to-redeem")
        val clickToRedeem: String = "Click to redeem",
    ) {
        fun header(filler: SafeFiller, page: PageMeta, command: String): String = filler.fillPage(header, page, command)
        fun entry(filler: SafeFiller, name: String, held: Int, status: String): String = filler.fillExcept(
            entry,
            setOf("voucher", "status"),
            "voucher" to name,
            "amount"  to held,
            "status"  to status,
        )
    }

    /** Administrator command feedback templates. */
    @Serializable
    data class Admin(
        @YamlComment("Placeholders: {menus}")
        @SerialName("menus-reset")
        private val menusReset: String = CommandMessages.MENUS_RESET,
        @SerialName("menus-current")
        val menusCurrent: String = CommandMessages.MENUS_CURRENT,
        @YamlComment("Placeholders: {menu}, {available}")
        @SerialName("menus-unknown")
        private val menusUnknown: String = CommandMessages.MENUS_UNKNOWN,
        @YamlComment("Placeholders: {player}, {amount}, {voucher}, {held}")
        private val given: String = "&aGave {player} {amount} x {voucher}&a; they hold {held}.",
        @YamlComment("Placeholders: {player}, {amount}, {voucher}, {held}")
        private val taken: String = "&aTook {amount} x {voucher}&a from {player}; they hold {held}.",
        @YamlComment("Placeholders: {player}, {voucher}")
        @SerialName("none-to-take")
        private val noneToTake: String = "&c{player} holds no {voucher}&c.",
        @YamlComment("Placeholders: {amount}, {voucher}")
        private val received: String = "$PREFIX&aYou received &f{amount} x &r{voucher}&a. Use &e/redeem&a to redeem.",
        @YamlComment("Placeholders: {player}")
        @SerialName("balance-header")
        private val balanceHeader: String = "$PREFIX&d{player}'s vouchers",
        @YamlComment("Placeholders: {voucher}, {held}, {redeemed}, {last}")
        @SerialName("balance-entry")
        private val balanceEntry: String = "&d{voucher} &7holds &f{held}&7, redeemed &f{redeemed}&7 times, last {last}",
        @SerialName("balance-empty")
        val balanceEmpty: String = "&7Nothing yet.",
        @YamlComment("Placeholders: {player}")
        @SerialName("pending-header")
        private val pendingHeader: String = "$PREFIX&d{player}'s pending rewards",
        @YamlComment("Placeholders: {id}, {reward}, {items}, {source}")
        @SerialName("pending-entry")
        private val pendingEntry: String = "&d#{id} &f{reward} &7({items} items, source: {source})",
        @SerialName("pending-empty")
        val pendingEmpty: String = "&7No pending rewards.",
        @YamlComment("Placeholders: {player}, {voucher}")
        private val reset: String = "&aThe cooldown and limit of {voucher}&a start again for {player}.",
        @YamlComment("Placeholders: {player}, {voucher}")
        @SerialName("nothing-to-reset")
        private val nothingToReset: String = "&c{player} has not used {voucher}&c.",
        @YamlComment("Placeholders: {player}")
        private val opened: String = "&aOpened the menu for {player}.",
        @YamlComment("Placeholders: {voucher}")
        @SerialName("free-voucher")
        private val freeVoucher: String = "&c{voucher}&c is free: nobody holds it, so there is nothing to give or take.",
        @YamlComment("Placeholders: {player}")
        @SerialName("not-online")
        private val notOnline: String = "&c{player} is not online.",
        val never: String = "never",
        @YamlComment("Placeholders: {time}")
        @SerialName("ago")
        private val ago: String = "{time|duration} ago",
    ) {
        fun menusReset(filler: SafeFiller, menus: String): String = filler.fill(menusReset, "menus" to menus)
        fun menusUnknown(filler: SafeFiller, name: String, menus: String): String = filler.fill(menusUnknown, "menu" to name, "available" to menus)
        fun given(filler: SafeFiller, player: String, amount: Int, voucher: String, held: Int): String = filler.fillExcept(
            given,
            setOf("voucher"),
            "player"  to player,
            "amount"  to amount,
            "voucher" to voucher,
            "held"    to held,
        )
        fun taken(filler: SafeFiller, player: String, amount: Int, voucher: String, held: Int): String = filler.fillExcept(
            taken,
            setOf("voucher"),
            "player"  to player,
            "amount"  to amount,
            "voucher" to voucher,
            "held"    to held,
        )
        fun noneToTake(filler: SafeFiller, player: String, voucher: String): String =
            filler.fillExcept(noneToTake, setOf("voucher"), "player" to player, "voucher" to voucher)
        fun received(filler: SafeFiller, amount: Int, voucher: String): String =
            filler.fillExcept(received, setOf("voucher"), "amount" to amount, "voucher" to voucher)
        fun balanceHeader(filler: SafeFiller, player: String): String = filler.fill(balanceHeader, "player" to player)
        fun balanceEntry(filler: SafeFiller, voucher: String, held: Int, redeemed: Int, last: String): String = filler.fillExcept(
            balanceEntry,
            setOf("voucher", "last"),
            "voucher"  to voucher,
            "held"     to held,
            "redeemed" to redeemed,
            "last"     to last,
        )
        fun pendingHeader(filler: SafeFiller, player: String): String = filler.fill(pendingHeader, "player" to player)
        fun pendingEntry(filler: SafeFiller, id: Long, title: String, items: Int, source: String): String = filler.fillExcept(
            pendingEntry,
            setOf("reward"),
            "id"     to id,
            "reward" to title,
            "items"  to items,
            "source" to source,
        )
        fun reset(filler: SafeFiller, player: String, voucher: String): String =
            filler.fillExcept(reset, setOf("voucher"), "player" to player, "voucher" to voucher)
        fun nothingToReset(filler: SafeFiller, player: String, voucher: String): String =
            filler.fillExcept(nothingToReset, setOf("voucher"), "player" to player, "voucher" to voucher)
        fun opened(filler: SafeFiller, player: String): String = filler.fill(opened, "player" to player)
        fun freeVoucher(filler: SafeFiller, voucher: String): String = filler.fillExcept(freeVoucher, setOf("voucher"), "voucher" to voucher)
        fun notOnline(filler: SafeFiller, player: String): String = filler.fill(notOnline, "player" to player)
        fun ago(filler: SafeFiller, seconds: Long): String = filler.fill(ago, "time" to seconds)
    }
}
