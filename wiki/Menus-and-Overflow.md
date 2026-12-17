# Menus and Overflow

XaliRedeem pairs with **[XaliMenu](https://wiki.xalitoria.com/xali-menu/)** to show a clean paged GUI, and falls back smoothly to a clickable chat list when XaliMenu is not installed. It also works as an overflow inbox for plugins like **[XaliCrates](https://wiki.xalitoria.com/xali-crates/)**.

## XaliMenu Integration

XaliMenu is optional. When `menu.enabled: true` and XaliMenu (`0.8.0+`) is installed:

1. XaliRedeem creates `plugins/XaliRedeem/menus/vouchers.conf` if it is missing (`menu.write-menu: true`).
2. It registers `plugins/XaliRedeem/menus/` under the `xaliredeem` namespace as `xaliredeem:vouchers`.
3. Running `/redeem` refreshes the player's vouchers and pending rewards from the database and opens `menu.name` (default `xaliredeem:vouchers`).

If `menu.enabled: false`, XaliMenu is absent, or `menu.name` is not loaded, `/redeem` falls back to `/redeem list` in chat. Running `/redeem menu` directly prints an error message instead of falling back.

> [!NOTE]
> XaliMenu requires **PlaceholderAPI**. The default `vouchers.conf` uses `%xredeem_...%` placeholders to display colored voucher names, descriptions, and statuses.

## Shipped Menu (`xaliredeem:vouchers`)

The default [vouchers.conf](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/menu/vouchers.conf) is a 54-slot paged XaliMenu layout (`refresh = 5s`):

- Glass border panes frame a 4×7 grid (`x` slots) filled by the `xaliredeem:vouchers` catalog.
- Previous page (`slot = 45`), Close (`slot = 49`), and Next page (`slot = 53`) sit along the bottom row.
- When a player has nothing to claim, a barrier item shows a friendly empty notice.
- The 5-second auto-refresh redraws from memory to update live cooldown timers. To pull newly granted database rewards from another server, reopen the menu with `/redeem`.

### Customizing the Menu

Once `plugins/XaliRedeem/menus/vouchers.conf` exists, XaliRedeem never overwrites your edits:

1. Edit `plugins/XaliRedeem/menus/vouchers.conf` directly, or open it in XaliMenu's web editor (on XaliMenu `0.10.0+`).
2. Run `/xmenu reload`.

To use a completely separate menu file instead, place it in `plugins/XaliMenu/menus/<name>.conf`, set `menu.name: <name>` in `plugins/XaliRedeem/config.yml`, and run `/redeem admin reload` and `/xmenu reload`.

### Resetting Shipped Menus

Restore the default `vouchers.conf` anytime with:

```text
/redeem admin menus reset
/redeem admin menus reset vouchers
```

If your file differs from the default, XaliRedeem backs up your copy as `vouchers.conf.bak`, writes the fresh default, and reloads the menu folder in XaliMenu automatically.

### Migrating from Legacy `redeem.conf`

Older versions created `plugins/XaliMenu/menus/redeem.conf` inside XaliMenu's folder. If that old file is still around, XaliRedeem logs a warning on startup.

To upgrade safely:

1. Back up `plugins/XaliMenu/menus/redeem.conf` if you customized it.
2. Set `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`.
3. Run `/redeem admin reload` and `/xmenu reload`, then test `/redeem` in-game to confirm the new menu opens cleanly.
4. Once verified, delete the old `plugins/XaliMenu/menus/redeem.conf`.

## XaliMenu Extensions

XaliRedeem registers three extensions you can use in any custom XaliMenu layout:

| Type | Identifier | Purpose |
|---|---|---|
| **Catalog** | `xaliredeem:vouchers` | Lists every visible pending reward (`pending:<id>`, first) followed by every visible static voucher. |
| **Action** | `xaliredeem:redeem` | Claims the clicked voucher or pending reward (`voucher = "{id}"`), checks `xaliredeem.use`, and refreshes the menu. |
| **Item source** | `xaliredeem` | Draws `xaliredeem:pending/<id>` as a display-only copy of the pending reward's icon, first stored item, or a chest. |

> [!NOTE]
> XaliRedeem does not need custom XaliMenu conditions. Use XaliMenu's built-in `text` condition for `{ready}` and `{pending}`, since `compare` only checks numbers and never matches text. Use `compare` for numeric values like `{amount}` or `%xredeem_...%` counts.

### Catalog Fields (`xaliredeem:vouchers`)

| Field | Static Voucher | Pending Reward |
|---|---|---|
| `{id}` | Voucher ID (for example, `starter-kit`) | `pending:<id>` (for example, `pending:42`) |
| `{name}` | Plain display name (colors stripped) | Plain reward title (colors stripped) |
| `{material}` | Voucher `material` | `xaliredeem:pending/<id>` |
| `{amount}` | Held balance (`0` for free vouchers) | Total stored item quantity (minimum `1`) |
| `{redeemed}` | Lifetime redemptions | `0` |
| `{ready}` | `true` or `false` | `true` or `false` |
| `{pending}` | `false` | `true` |

> [!WARNING]
> XaliMenu always displays catalog fields as plain text (stripping color codes). Use PlaceholderAPI tags (`%xredeem_name_{id}%`, `%xredeem_description_{id}_1%`, `%xredeem_status_{id}%`) instead of `{name}` whenever you want colored text.

### Example Menu Item Template (with `text` and `compare` Conditions)

Use XaliMenu's `text` condition on `{ready}` or `{pending}` to match `"true"` / `"false"` (for example, to allow clicks only on ready items). Use `compare` for numeric values like `%xredeem_pending%`:

**File:** `plugins/XaliRedeem/menus/vouchers.conf` *(snippet)*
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
    click.any {
      # Only run the redeem action when the voucher or pending reward is ready
      require.require = [
        { condition { type = "text", input = "{ready}", op = "EQUALS", value = "true" } }
      ]
      actions = [{ type = "xaliredeem:redeem", voucher = "{id}" }]
    }
  }
}

items {
  claim-all-overflow {
    material = "hopper"
    slot = 47
    priority = -1
    name = "&aClaim All Overflow"
    lore = ["&7Pending rewards: &d%xredeem_pending%", "&eClick to claim rewards in order while they fit"]
    update = true
    # Show this button only when the player has at least 1 pending reward
    view.require = [
      { condition { type = "compare", left = "%xredeem_pending%", op = "GT", right = "0" } }
    ]
    click.any.actions = [
      { type = "player", command = "redeem all" },
      { type = "refresh" }
    ]
  }
}
```

### Safe Pending Item Display (`xaliredeem:pending/<id>`)

When drawing a pending reward inside a menu:

1. XaliRedeem looks up the reward ID in the global in-memory cache of online players' pending rewards (no viewer check).
2. It picks the reward's custom icon if set, otherwise the first stored item, otherwise a chest.
3. It copies that item for display and strips hidden plugin data tags (**PDC** — Persistent Data Container tags) from the item and from nested containers (shulker boxes and bundles) up to 3 levels deep. That helps prevent live plugin items from being copied out of a GUI preview.
4. When the player actually claims the reward, XaliRedeem restores and delivers the original untouched items with all enchantments, custom data, and hidden tags intact.

## Overflow Handoff from Other Plugins

Plugins like **[XaliCrates](https://wiki.xalitoria.com/xali-crates/)** hook into XaliRedeem to save items whenever a player's inventory is full:

1. The plugin saves the overflow items through `XaliRedeemApi` with a title, optional description, and origin tag (like `xalicrates:mythic`).
2. XaliRedeem stores the exact items in the database, updates the player's cache, and sends a chat alert if enabled.
3. The player opens `/redeem` (pending rewards appear ahead of regular vouchers) or runs `/redeem all`, which claims pending rewards in order and stops as soon as one does not fit.
4. Staff can inspect pending rewards with `/redeem admin pending <player>`.

### Storage and Decoding Limits

Text fields are trimmed when saving, while item payload limits are checked when **reading** a stored reward back from the database:

**Trimmed when saving:**

| Field | Maximum |
|---|---|
| Title length | `256` characters (trimmed automatically if longer) |
| Source tag length | `128` characters (trimmed automatically if longer) |

**Enforced when reading (decoding stored items):**

| Limit | Maximum |
|---|---|
| Item stacks per pending reward | `64` |
| Serialized size per item | `256 KiB` |
| Uncompressed size per gzip-compressed item | `1 MiB` |
| Total serialized payload across all items | `16 MiB` (`64 × 256 KiB`) |

> [!WARNING]
> Because item size and count limits are enforced when **reading** (not when writing), saving more than `64` item stacks or an oversized item payload can prevent that pending reward from loading later! Split large drops into batches of `64` stacks or fewer before calling `giveReward(...)`.

See [Public API](Public-API) for Kotlin and Java integration examples.
