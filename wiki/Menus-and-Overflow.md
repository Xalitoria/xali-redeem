# Menus and Overflow

XaliRedeem integrates cleanly with **XaliMenu** for a paged GUI while remaining fully usable in chat without it, and serves as a central overflow inbox for other plugins via `PendingReward`.

## XaliMenu Integration

XaliMenu is an optional soft dependency (`load = BEFORE`). When `menu.enabled: true` in `config.yml` and XaliMenu (0.8.0+) is installed:

- XaliRedeem writes its default menu to `plugins/XaliRedeem/menus/vouchers.conf` if the file is missing (`menu.write-menu: true`).
- XaliRedeem registers `plugins/XaliRedeem/menus/` as the XaliMenu namespace `xaliredeem`, producing the menu ID `xaliredeem:vouchers`.
- Running `/redeem` refreshes the player's cached holdings and pending rewards from the database and opens `menu.name` (default `xaliredeem:vouchers`).

If `menu.enabled: false`, XaliMenu is not installed, or the configured menu ID is not loaded in XaliMenu, `/redeem` automatically falls back to `/redeem list` in chat. (Running `/redeem menu` explicitly prints `commands.menu-off` instead of falling back.)

> [!NOTE]
> XaliMenu itself requires PlaceholderAPI, and the shipped `vouchers.conf` uses `%xredeem_...%` placeholders to display colored names, descriptions, and status lines.

## Shipped Menu (`xaliredeem:vouchers`)

The shipped [vouchers.conf](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/menu/vouchers.conf) is a standard 54-slot paged XaliMenu definition (`register = false`, `refresh = 5s`):

- Border glass panes surround a 4x7 grid (`x` cells) populated by the `xaliredeem:vouchers` catalog.
- Previous page (`slot = 45`), Close (`slot = 49`), and Next page (`slot = 53`) buttons sit along the bottom row.
- When a player has nothing visible to redeem, XaliMenu renders the `empty` barrier item.
- Refreshing every `5s` updates active cooldown timers and reflects changes made on another server.

### Customizing the Menu

Once `plugins/XaliRedeem/menus/vouchers.conf` exists, XaliRedeem **never overwrites or modifies it**—even across plugin updates:

1. Edit `plugins/XaliRedeem/menus/vouchers.conf` directly (or open it in XaliMenu's web editor on XaliMenu 0.10.0+, which preserves the file header comment).
2. Run `/xmenu reload` to apply your changes.

Alternatively, place a custom menu in `plugins/XaliMenu/menus/<your-menu>.conf` and set `menu.name: <your-menu>` in `plugins/XaliRedeem/config.yml`.

### Resetting Shipped Menus

To restore the default menu shipped inside the XaliRedeem jar:

```console
user $ /redeem admin menus reset
user $ /redeem admin menus reset vouchers
```

- If your existing `vouchers.conf` differs from the shipped version, XaliRedeem backs it up beside it as `vouchers.conf.bak` (overwriting any previous `.bak` file), writes the new file atomically, and re-registers the folder with XaliMenu immediately.
- If the file already matches the shipped version, nothing is overwritten.

### Migrating from Legacy `redeem.conf`

Older versions of XaliRedeem wrote `plugins/XaliMenu/menus/redeem.conf` into XaliMenu's own folder. If that file still exists:

- XaliRedeem logs a startup warning telling you whether `menu.name` still points to `redeem` and whether the file uses the obsolete `layout`/`legend` syntax that newer XaliMenu versions replaced with `matrix`.
- To switch to the plugin-owned menu, set `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`, delete `plugins/XaliMenu/menus/redeem.conf`, and reload XaliMenu.

## XaliMenu Extensions Provided by XaliRedeem

When connected to XaliMenu, XaliRedeem registers three extensions that any menu on your server can use:

| Extension Type | Identifier | Purpose |
|---|---|---|
| **Catalog** | `xaliredeem:vouchers` | Emits one element per visible dynamic pending reward (`pending:<id>`, listed first) followed by each visible static voucher. |
| **Action** | `xaliredeem:redeem` | Redeems a static voucher or claims a pending reward (`voucher = "{id}"`), checks `xaliredeem.use`, and refreshes the menu (`ctx.refresh()`). |
| **Item source** | `xaliredeem` | Resolves `xaliredeem:pending/<id>` to a safe display clone of the stored pending reward's icon, first item, or `CHEST`. |

> [!NOTE]
> XaliRedeem registers a catalog, an action, and an item source. It does not register custom XaliMenu conditions—use XaliMenu's built-in `compare` condition with `{ready}`, `{pending}`, `{amount}`, or `%xredeem_...%` placeholders instead.

### Catalog Element Fields (`xaliredeem:vouchers`)

| Field | Static Voucher Value | Pending Reward Value |
|---|---|---|
| `{id}` | Voucher ID (e.g., `starter`) | `pending:<id>` (e.g., `pending:42`) |
| `{name}` | Voucher display name (stripped of colors by XaliMenu) | Pending reward title (stripped of colors by XaliMenu) |
| `{material}` | Voucher `material` setting | `xaliredeem:pending/<id>` |
| `{amount}` | Held count (`0` for free vouchers) | Total item stack quantity across stored items (minimum `1`) |
| `{redeemed}` | Lifetime redemption count | `0` |
| `{ready}` | `true` or `false` | `true` or `false` |
| `{pending}` | `false` | `true` |

> [!WARNING]
> XaliMenu renders catalog element values through `verbatim()`, which **strips color codes and MiniMessage tags**. Always render formatted voucher names, descriptions, and statuses in your item template through PlaceholderAPI (`%xredeem_name_{id}%`, `%xredeem_description_{id}_1%`, `%xredeem_status_{id}%`) rather than `{name}`.

### Safe Item Source Display (`xaliredeem:pending/<id>`)

When rendering a dynamic pending reward in the GUI, `PendingItemSource`:

1. Looks up the player's cached `StoredReward` by ID.
2. Uses `reward.icon` if set, otherwise the first item in `reward.items`, otherwise `Material.CHEST`.
3. Clones the item and recursively removes all `PersistentDataContainer` (PDC) keys (including inside bundles and shulker/block-inventory items up to depth 3) so display icons cannot carry live plugin item tags inside a menu.
4. When the player actually claims the reward, XaliRedeem deserializes and delivers the **original unmodified** items from the database with all PDC data, enchantments, and NBT intact.

### Example Menu Item Template

```hocon
pages {
  catalog { type = "xaliredeem:vouchers" }
  item {
    material = "{material}"
    name = "%xredeem_name_{id}%"
    lore = [
      "%xredeem_description_{id}_1%",
      "%xredeem_description_{id}_2%",
      "",
      "&7Held: &f{amount}",
      "%xredeem_status_{id}%"
    ]
    update = true
    click.any.actions = [{ type = "xaliredeem:redeem", voucher = "{id}" }]
  }
}
```

## Overflow Handoff from Other Plugins

Plugins such as **XaliCrates** integrate with XaliRedeem as a soft dependency so players never lose items when their inventory is full:

1. When a crate opening or reward grant has leftover items (or wants to store an entire ad-hoc reward with items, commands, and messages), the plugin builds a `PendingReward` using `PendingReward.builder(...)` and calls `XaliRedeemApi.giveReward(uuid, reward)` (or the shorthand `giveItem` / `giveItems`).
2. XaliRedeem serializes the exact Bukkit `ItemStack`s into `<prefix>pending`, tags the row with the plugin's `source` (such as `xalicrates:master`), updates the online player's cache, and optionally notifies them in chat (`redeem.pending-received`).
3. The player opens `/redeem` (where pending rewards appear ahead of static vouchers), clicks the item once they have free slots, or runs `/redeem all` to claim every pending reward that fits.
4. Administrators can inspect any player's waiting overflow queue with `/redeem admin pending <player>`.

### Serialization Safety Limits

To protect the database and server from malformed or oversized item payloads, `PendingRewardRepository` enforces:

| Limit | Value |
|---|---|
| Maximum items per pending reward | `64` |
| Maximum serialized bytes per item | `256 KiB` |
| Maximum uncompressed GZIP item payload | `1 MiB` |
| Maximum title length | `256` characters (truncated) |
| Maximum source tag length | `128` characters (truncated) |

For full code examples of handing off overflow rewards, see [Public API](Public-API).
