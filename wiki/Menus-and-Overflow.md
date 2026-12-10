# Menus and Overflow

XaliRedeem integrates with **XaliMenu** for a paged GUI while falling back cleanly to a chat list when XaliMenu is absent. It also acts as an overflow inbox for other plugins via `PendingReward`.

## XaliMenu Integration

XaliMenu is optional (`load = BEFORE`). When `menu.enabled: true` and XaliMenu (0.8.0+) is installed:

1. XaliRedeem writes `plugins/XaliRedeem/menus/vouchers.conf` if missing (`menu.write-menu: true`).
2. It registers `plugins/XaliRedeem/menus/` under the namespace `xaliredeem`, exposing menu ID `xaliredeem:vouchers`.
3. `/redeem` refreshes the player's holdings and pending rewards from the database and opens `menu.name` (default `xaliredeem:vouchers`).

If `menu.enabled: false`, XaliMenu is missing, or `menu.name` is not loaded, `/redeem` falls back to `/redeem list` in chat. Running `/redeem menu` explicitly prints `commands.menu-off` instead of falling back.

> [!NOTE]
> XaliMenu requires PlaceholderAPI. The shipped `vouchers.conf` uses `%xredeem_...%` placeholders to render colored names, descriptions, and status text.

## Shipped Menu (`xaliredeem:vouchers`)

The shipped [vouchers.conf](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/menu/vouchers.conf) is a 54-slot paged XaliMenu file (`register = false`, `refresh = 5s`):

- Border panes surround a 4×7 grid (`x` slots) filled by the `xaliredeem:vouchers` catalog.
- Previous page (`slot = 45`), Close (`slot = 49`), and Next page (`slot = 53`) buttons sit on the bottom row.
- When nothing is visible, XaliMenu displays the `empty` barrier item.
- The 5-second refresh updates cooldown timers and reflects changes from other servers.

### Customizing the Menu

Once `plugins/XaliRedeem/menus/vouchers.conf` exists, XaliRedeem never overwrites it:

1. Edit `plugins/XaliRedeem/menus/vouchers.conf` directly, or open it in XaliMenu's web editor (0.10.0+, which preserves the header comment).
2. Run `/xmenu reload`.

To use a separate menu file instead, place it in `plugins/XaliMenu/menus/<name>.conf`, set `menu.name: <name>` in `plugins/XaliRedeem/config.yml`, and run `/redeem admin reload` and `/xmenu reload`.

### Resetting Shipped Menus

Restore the default `vouchers.conf` bundled in the jar:

```text
/redeem admin menus reset
/redeem admin menus reset vouchers
```

If the current file differs from the shipped copy, XaliRedeem backs it up as `vouchers.conf.bak` (overwriting any earlier `.bak`), writes the new file atomically, and re-registers the folder with XaliMenu. If it already matches, nothing changes.

### Migrating from Legacy `redeem.conf`

Older releases wrote `plugins/XaliMenu/menus/redeem.conf` inside XaliMenu's directory. If present, XaliRedeem logs a startup warning noting whether `menu.name` still targets `redeem` and whether the file uses legacy `layout`/`legend` syntax instead of `matrix`.

To migrate:

1. Set `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`.
2. Delete `plugins/XaliMenu/menus/redeem.conf`.
3. Run `/redeem admin reload` and `/xmenu reload`.

## XaliMenu Extensions

XaliRedeem registers three extensions available to any XaliMenu file:

| Type | Identifier | Purpose |
|---|---|---|
| **Catalog** | `xaliredeem:vouchers` | Emits each visible pending reward (`pending:<id>`, first) followed by each visible static voucher. |
| **Action** | `xaliredeem:redeem` | Claims the clicked voucher or pending reward (`voucher = "{id}"`), checks `xaliredeem.use`, and refreshes the menu (`ctx.refresh()`). |
| **Item source** | `xaliredeem` | Resolves `xaliredeem:pending/<id>` to a safe display clone of the pending reward's icon, first stored item, or `CHEST`. |

> [!NOTE]
> XaliRedeem does not register custom XaliMenu conditions. Use XaliMenu's built-in `compare` condition against `{ready}`, `{pending}`, `{amount}`, or `%xredeem_...%` placeholders.

### Catalog Fields (`xaliredeem:vouchers`)

| Field | Static Voucher | Pending Reward |
|---|---|---|
| `{id}` | Voucher ID (e.g., `starter`) | `pending:<id>` (e.g., `pending:42`) |
| `{name}` | Display name (plain text—colors stripped) | Reward title (plain text—colors stripped) |
| `{material}` | Voucher `material` | `xaliredeem:pending/<id>` |
| `{amount}` | Held balance (`0` for free vouchers) | Total stored item quantity (minimum `1`) |
| `{redeemed}` | Lifetime redemptions | `0` |
| `{ready}` | `true` or `false` | `true` or `false` |
| `{pending}` | `false` | `true` |

> [!WARNING]
> XaliMenu passes catalog values through `verbatim()`, stripping color codes and MiniMessage tags. Render colored names, descriptions, and status lines through PlaceholderAPI (`%xredeem_name_{id}%`, `%xredeem_description_{id}_1%`, `%xredeem_status_{id}%`) instead of `{name}`.

### Example Menu Item Template

**File:** `plugins/XaliRedeem/menus/vouchers.conf` (snippet)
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

### Safe Pending Item Display (`xaliredeem:pending/<id>`)

When drawing a pending reward icon, `PendingItemSource`:

1. Reads the player's cached `StoredReward` by ID.
2. Selects `reward.icon` if set, otherwise the first item in `reward.items`, otherwise `Material.CHEST`.
3. Clones the item and recursively strips all `PersistentDataContainer` (PDC) keys (including inside bundles and shulker/block inventories up to depth 3) so live plugin tags never enter a menu.
4. On claim, XaliRedeem deserializes and delivers the original unmodified items from the database with all PDC data, enchantments, and NBT intact.

## Overflow Handoff from Other Plugins

Plugins such as **XaliCrates** soft-depend on XaliRedeem to store overflow items when a player's inventory is full:

1. The plugin builds a `PendingReward` via `PendingReward.builder(...)` and calls `XaliRedeemApi.giveReward(uuid, reward)` (or `giveItem` / `giveItems`).
2. XaliRedeem serializes the exact `ItemStack`s into `<prefix>pending`, records the `source` tag (e.g., `xalicrates:master`), updates the online player's cache, and optionally sends `redeem.pending-received`.
3. The player claims items from `/redeem` (pending rewards list ahead of static vouchers) or bulk-claims ready entries with `/redeem all`.
4. Staff inspect waiting overflow entries with `/redeem admin pending <player>`.

### Serialization Limits

`PendingRewardRepository` enforces the following bounds on stored payloads:

| Limit | Value |
|---|---|
| Max items per pending reward | `64` |
| Max serialized bytes per item | `256 KiB` |
| Max uncompressed GZIP payload | `1 MiB` |
| Max title length | `256` characters (truncated) |
| Max source tag length | `128` characters (truncated) |

See [Public API](Public-API) for Kotlin and Java integration examples.
