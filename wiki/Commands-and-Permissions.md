# Commands and Permissions

Database work runs in the background so checking balances and delivering rewards keeps gameplay smooth.

## Command Aliases

Main command: **`/xaliredeem`**

Aliases: `/redeem`, `/xredeem`, `/vouchers`, `/xvouchers`, `/voucher`, `/xvoucher`

The examples below use `/redeem`, and every alias works the same way.

## Permissions

| Permission | Default | What It Grants |
|---|---|---|
| `xaliredeem.use` | `true` (everyone) | `/redeem`, `/redeem <voucher>`, `/redeem list`, `/redeem all`, `/redeem menu`, `/redeem help`, and clicking `xaliredeem:redeem` menu buttons. Per-voucher access is controlled by each voucher's `conditions`. |
| `xaliredeem.admin` | `op` | All `/redeem admin ...` commands and admin help lines in `/redeem help`. |

> [!NOTE]
> `/redeem admin ...` checks `xaliredeem.use` on the root `/redeem` command first, then checks `xaliredeem.admin`. Because `xaliredeem.use` defaults to `true`, admins normally have both — just avoid explicitly denying `xaliredeem.use` on staff groups, or `/redeem admin ...` will be blocked too.

### Quick LuckPerms Setup

`xaliredeem.use` defaults to `true`. Grant `xaliredeem.admin` to staff groups and assign any custom permissions used by your voucher conditions:

```text
# Grant admin commands to the admin group
/lp group admin permission set xaliredeem.admin true

# Optional: block player commands on a guest group (keep xaliredeem.use true for staff!)
/lp group guest permission set xaliredeem.use false

# Example: grant a custom permission checked by a voucher condition
/lp group member permission set myserver.member true
```

## Player Commands

Require `xaliredeem.use`. Every player command except `/redeem help` must be run in-game.

| Command | Description |
|---|---|
| `/redeem` | Opens your configured XaliMenu GUI (`menu.name`), or falls back to `/redeem list` when menus are disabled or unavailable. |
| `/redeem <voucher>` | Claims a static voucher by ID (for example, `/redeem veteran-daily`). Tab-completes visible voucher IDs. *(To claim pending rewards, use the `/redeem` GUI, click an entry in `/redeem list`, or run `/redeem all`.)* |
| `/redeem list [page]` | Prints visible pending rewards and vouchers in chat (`per-page` entries per page, default `8`). Click any entry to claim it. |
| `/redeem all` | Claims ready pending rewards in order until one does not fit in your inventory. |
| `/redeem menu` | Opens the voucher GUI directly. Prints an error if menus are disabled or unloaded. |
| `/redeem help` | Shows command help (includes admin commands if you have `xaliredeem.admin`). |

## Administrator Commands

Require `xaliredeem.admin` (plus `xaliredeem.use` when run in-game). Work both in-game and from console.

| Command | Arguments and Limits | Description |
|---|---|---|
| `/redeem admin` | — | Prints full help including admin commands. |
| `/redeem admin give <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Refuses `free: true` vouchers. | Gives vouchers to `<player>`, notifies them if online, and refreshes their cache. |
| `/redeem admin take <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Refuses `free: true` vouchers. | Takes up to `amount` vouchers (or all remaining) and reports how many were removed. |
| `/redeem admin balance <player>` | — | Lists every static voucher `<player>` holds or has claimed (showing its display name when loaded, or its ID if unloaded), along with balance, claim count, and time since last claim. |
| `/redeem admin pending <player>` | — | Lists unclaimed, unexpired pending rewards for `<player>` (`#<id>`, title, item stack count, and source tag). |
| `/redeem admin reset <player> <voucher>` | — | Resets `<player>`'s claim count and cooldown for `<voucher>` without touching their held balance. |
| `/redeem admin open <player>` | Target must be online; menu must be enabled. | Refreshes `<player>`'s cache and opens the voucher menu for them. |
| `/redeem admin menus reset [menu]` | `[menu]` optional (`vouchers`, or legacy `redeem`). | Restores default menu files in `plugins/XaliRedeem/menus/`, backs up modified files as `<name>.conf.bak`, and reloads them in XaliMenu. |
| `/redeem admin reload` | — | Reloads `config.yml`, `language/<language>.yml`, all `vouchers/*.yml`, and XaliMenu integration. |
| `/redeem admin debug` | — | Toggles extra debug logging until the next reload or restart. |

> [!NOTE]
> `/redeem admin open <player>` immediately replies `"Opened the menu for <player>."` even if `menu.name` failed to load and the player fell back to the chat list instead.

## Common Command Examples

### Player Actions

```text
# Open the voucher GUI (or chat list fallback)
/redeem

# Claim a static voucher directly
/redeem veteran-daily

# Claim ready pending rewards in order while they fit
/redeem all

# View page 2 of the clickable chat list (click any pending reward or voucher to claim it)
/redeem list 2
```

*(Note: `pending:<id>` is used as an ID inside menus, placeholders, and the API — players cannot type `/redeem pending:42` directly because `:` is not accepted in that command argument. Use `/redeem`, `/redeem list`, or `/redeem all` instead.)*

**What you see in-game for `/redeem list` and `/redeem all`:**

```text
> /redeem list
XALIREDEEM > Your vouchers (page 1 of 1)
Mythic Crate Overflow: Diamonds x8 - Click to redeem
Veteran Daily Bonus x0 - Click to redeem

> /redeem all
XALIREDEEM > Claimed 1 pending reward.
```

### Admin and Overflow Management

```text
# Give 3 VIP vouchers to Steve (works offline)
/redeem admin give Steve vip-voucher 3

# Give by UUID (works even if the player has never joined this server)
/redeem admin give 069a79f4-44e9-4726-a5be-fca90e38aaf5 vip-voucher 1

# Remove 1 voucher from Steve
/redeem admin take Steve vip-voucher 1

# Check Steve's static voucher balances and history
/redeem admin balance Steve

# Inspect Steve's pending rewards
/redeem admin pending Steve

# Clear Steve's cooldown and claim limit for starter-kit
/redeem admin reset Steve starter-kit

# Open the voucher GUI for an online player (great for NPCs or console)
/redeem admin open Steve

# Reload config, language, and all voucher files
/redeem admin reload
```

**What you see in-game for `/redeem admin balance Steve` and `/redeem admin pending Steve`:**

```text
> /redeem admin balance Steve
XALIREDEEM > Steve's vouchers
VIP Rank Voucher holds 3, redeemed 1 times, last 2 hours ago

> /redeem admin pending Steve
XALIREDEEM > Steve's pending rewards
#42 Mythic Crate Overflow: Diamonds (1 items, source: xalicrates:mythic)
```

*(Note: `balance` prints each voucher's display name when loaded, or its ID if unloaded. Both `1 times` and `1 items` are literal default templates in `en-us.yml` that do not use `|plural` by default — you can add `{redeemed|plural:time,times}` or `{items|plural:stack,stacks}` in `language/en-us.yml`. Also, the number in `pending` counts stored **item stacks** — so one stack of 8 diamonds prints `1 items` — rather than total item quantity.)*

> [!NOTE]
> Dynamic pending rewards (like full-inventory overflow) are added by other plugins through the [Public API](Public-API). Use `/redeem admin give` for static YAML vouchers and `/redeem admin pending <player>` to view pending rewards.

## Console Integration

Use the full `/xaliredeem` command in vote listeners, web stores, or crate configs so no other plugin alias can intercept it:

**File:** `plugins/XaliVote/rewards.yml` *(example)*
```yaml
basic-vote:
  commands:
    - "xaliredeem admin give {player} vip-voucher 1"
```

## Targeting Offline Players

Commands that take `<player>` (`give`, `take`, `balance`, `pending`, `reset`) look up players in this order:

1. Exact online username.
2. Standard UUID string (works even if the player has never joined this server).
3. Offline username previously cached by the server.
