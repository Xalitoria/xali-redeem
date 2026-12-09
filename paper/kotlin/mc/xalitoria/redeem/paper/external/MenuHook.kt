package mc.xalitoria.redeem.paper.external

import mc.xalitoria.redeem.paper.XaliRedeem
import mc.xalitoria.redeem.paper.voucher.Status
import net.xalitoria.menu.Action
import net.xalitoria.menu.Catalog
import net.xalitoria.menu.ItemSource
import net.xalitoria.menu.MenuContext
import net.xalitoria.menu.XaliMenuApi
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import kotlin.io.path.exists

/**
 * XaliMenu's side of this plugin. It is only made when `menu.enabled` is on and XaliMenu is installed, because it loads XaliMenu's
 * classes; everything else works without it. It adds:
 * - catalog `xaliredeem:vouchers`, listing both static vouchers and dynamic pending rewards (`pending:<id>`)
 * - action `xaliredeem:redeem`, redeeming a voucher or claiming a pending reward
 * - item source `xaliredeem`, resolving `xaliredeem:pending/<id>` to the exact stored icon/item of a pending reward
 */
class MenuHook(private val plugin: XaliRedeem) {
    private val api = XaliMenuApi.get()

    init {
        api.registerCatalog(plugin, CATALOG, VALUES) { VoucherCatalog(plugin) }
        api.registerAction(plugin, ACTION) { settings -> RedeemAction(plugin, settings.requireString("voucher")) }
        api.registerItemSource(plugin, PendingItemSource(plugin))
    }

    /** The folder this plugin keeps its menu in, which XaliMenu reads as the namespace `xaliredeem`. */
    val menuFolder: java.nio.file.Path get() = plugin.dataPath.resolve("menus")

    /** Has XaliMenu read [menuFolder] (the menu is `xaliredeem:vouchers`). Returns the namespace in effect. */
    fun registerMenus(): String = api.registerMenuFolder(plugin, menuFolder.toFile())

    /**
     * The id of the menu the config names: an id that is loaded as it is written (a menu of the server's own, or `xaliredeem:vouchers`), else this
     * plugin's own menu of that name, which is also what the id comes to when another place wanted the namespace and every id is a folder's path.
     */
    private fun idOf(name: String): String? = if (name in api.menus) name else api.menuId(plugin, ShippedMenus.current(name))

    /** Whether the menu is enabled and exists, which it doesn't until XaliMenu has read its folders. */
    fun hasMenu(): Boolean = plugin.config.data.menu.enabled && idOf(plugin.config.data.menu.name) != null

    /** Opens the menu for [player] on their next tick; false if menus are off or there is no such menu. */
    fun open(player: Player): Boolean {
        if (!plugin.config.data.menu.enabled) return false
        val id = idOf(plugin.config.data.menu.name) ?: return false
        api.open(player, id)
        return true
    }

    /** Writes the menus [menuFolder] does not have; a file that is there is left as the admin has it. Returns the names written. */
    fun writeMenus(): List<String> = ShippedMenus.write(menuFolder, shippedMenus())

    /** Puts the shipped menu [name], or every one, back into [menuFolder]; a file it replaces is kept as `<name>.conf.bak`. Returns the names that differed and were written. */
    fun resetMenus(name: String? = null): List<String> = ShippedMenus.write(menuFolder, shippedMenus().filterKeys { name == null || it == name }, replace = true)

    /** The menus as the jar has them, by name. */
    private fun shippedMenus(): Map<String, String> = ShippedMenus.NAMES.associateWith { name ->
        MenuHook::class.java.getResourceAsStream("/menu/$name.conf")?.use { String(it.readAllBytes(), Charsets.UTF_8) } ?: error("the menu $name is not in the jar")
    }

    /** The files an earlier version wrote into XaliMenu's own menus folder, which are not used any more (see [ShippedMenus.leftovers]). */
    fun leftovers(): List<ShippedMenus.Leftover> {
        val dir = plugin.server.pluginManager.getPlugin("XaliMenu")?.dataPath?.resolve("menus") ?: return []
        return ShippedMenus.leftovers(dir)
    }

    /** What the config names for the shipped menu [menu]: the id or name it opens. */
    fun configured(): String = plugin.config.data.menu.name

    /** The vouchers and pending dynamic rewards [MenuContext.player] can see, one element each. */
    private class VoucherCatalog(private val plugin: XaliRedeem) : Catalog {
        override fun elements(ctx: MenuContext): List<Map<String, String>> {
            val staticEntries = plugin.service.entries(ctx.player).map { entry ->
                mapOf(
                    "id" to entry.voucher.id,
                    "name" to entry.voucher.name,
                    "material" to entry.voucher.config.material,
                    "amount" to entry.holding.amount.toString(),
                    "redeemed" to entry.holding.redeemed.toString(),
                    "ready" to (entry.status == Status.Ready).toString(),
                    "pending" to "false",
                )
            }
            val dynamicEntries = plugin.service.pendingEntries(ctx.player).map { entry ->
                val stored = entry.stored
                val count = stored.reward.items.sumOf { it.amount }.coerceAtLeast(1)
                mapOf(
                    "id" to entry.syntheticId,
                    "name" to stored.reward.title,
                    "material" to "xaliredeem:pending/${stored.id}",
                    "amount" to count.toString(),
                    "redeemed" to "0",
                    "ready" to (entry.status == Status.Ready).toString(),
                    "pending" to "true",
                )
            }
            return dynamicEntries + staticEntries
        }
    }

    /** Resolves `xaliredeem:pending/<id>` to the stored reward's icon or first item stack. */
    private class PendingItemSource(private val plugin: XaliRedeem) : ItemSource {
        override val prefix: String = "xaliredeem"

        override fun item(id: String): ItemStack? {
            if (!id.startsWith("pending/")) return null
            val rewardId = id.removePrefix("pending/").toLongOrNull() ?: return null
            val stored = plugin.service.pendingById(rewardId) ?: return null
            val icon = stored.reward.icon ?: stored.reward.items.firstOrNull() ?: ItemStack(Material.CHEST)
            return icon.clone().also(::stripDisplayPdc)
        }

        private fun stripDisplayPdc(stack: ItemStack, depth: Int = 0) {
            if (stack.isEmpty || depth > 3) return
            val meta = stack.itemMeta ?: return
            val pdc = meta.persistentDataContainer
            for (key in pdc.keys.toList()) pdc.remove(key)
            when (meta) {
                is org.bukkit.inventory.meta.BundleMeta -> {
                    meta.setItems(meta.items.map { it.clone().also { c -> stripDisplayPdc(c, depth + 1) } })
                }
                is org.bukkit.inventory.meta.BlockStateMeta -> {
                    if (meta.hasBlockState()) {
                        val state = meta.blockState
                        if (state is org.bukkit.inventory.BlockInventoryHolder) {
                            val inv = state.inventory
                            for (i in 0 until inv.size) {
                                val inner = inv.getItem(i) ?: continue
                                if (inner.isEmpty) continue
                                inv.setItem(i, inner.clone().also { stripDisplayPdc(it, depth + 1) })
                            }
                            meta.blockState = state
                        }
                    }
                }
            }
            stack.itemMeta = meta
        }
    }

    /** `{ type = "xaliredeem:redeem", voucher = "{id}" }`: redeems the voucher or pending reward, and draws the menu again. */
    private class RedeemAction(private val plugin: XaliRedeem, private val voucher: String) : Action {
        override fun run(ctx: MenuContext) {
            if (!ctx.player.hasPermission(mc.xalitoria.redeem.paper.data.constants.Permissions.USE)) {
                ctx.player.sendMessage(ctx.component(plugin.messageConfig.data.commands.noPermission))
                ctx.abort()
                return
            }
            plugin.service.redeem(ctx.player, ctx.parse(voucher)) { ctx.refresh() }
        }
    }

    companion object {
        const val CATALOG = "xaliredeem:vouchers"
        const val ACTION = "xaliredeem:redeem"

        /** What an element holds, with an example of each, for the editor. */
        private val VALUES = mapOf(
            "id" to "starter",
            "name" to "Starter Crate",
            "material" to "chest",
            "amount" to "2",
            "redeemed" to "0",
            "ready" to "true",
            "pending" to "false",
        )
    }
}
