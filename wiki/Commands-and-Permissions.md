# Commands and Permissions

All database-backed commands run off gameplay threads so your server never lags while checking balances or delivering rewards.

## Command Aliases

Main command: **`/xaliredeem`**

Aliases: `/redeem`, `/xredeem`, `/vouchers`, `/xvouchers`, `/voucher`, `/xvoucher`

The examples below use `/redeem`, and every alias works the same way.

## Permissions

| Permission | Default | What It Grants |
|---|---|---|
| `xaliredeem.use` | `true` (everyone) | `/redeem`, `/redeem <voucher>`, `/redeem list`, `/redeem all`, `/redeem menu`, `/redeem help`, and clicking `xaliredeem:redeem` menu buttons. Per-voucher access is controlled by each voucher's `conditions`. |
| `xaliredeem.admin` | `op` | All `/redeem admin ...` commands and admin help lines in `/redeem help`. |

### Quick LuckPerms Setup

`xaliredeem.use` defaults to `true`. Grant `xaliredeem.admin` to staff groups and assign any custom permissions used by your voucher conditions:

```text
# Grant admin commands to the admin group
/lp group admin permission set xaliredeem.admin true

# Optional: allow or block player commands on specific groups
/lp group default permission set xaliredeem.use true
/lp group guest permission set xaliredeem.use false

# Example: grant a custom permission checked by a voucher condition
/lp group member permission set myserver.member true
```

## Player Commands

Require `xaliredeem.use`. Every player command except `/redeem help` must be run in-game.

| Command | Description |
|---|---|
| `/redeem` | Opens your configured XaliMenu GUI (`menu.name`), or falls back to `/redeem list` when menus are disabled or unavailable. |
| `/redeem <voucher>` | Claims a static voucher by ID (`/redeem daily`) or a pending reward (`/redeem pending:<id>`). Tab-completes visible IDs. |
| `/redeem list [page]` | Prints visible pending rewards and vouchers in chat (`per-page` items per page, default `8`). Click any entry to claim it. |
| `/redeem all` | Claims every ready pending reward that fits in your inventory, stopping at the first reward that needs more space. |
| `/redeem menu` | Opens the voucher GUI directly. Prints an error if menus are disabled or unloaded. |
| `/redeem help` | Shows command help (includes admin commands if you have `xaliredeem.admin`). |

## Administrator Commands

Require `xaliredeem.admin`. Work both in-game and from console.

| Command | Arguments and Limits | Description |
|---|---|---|
| `/redeem admin` | — | Prints full help including admin commands. |
| `/redeem admin give <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Refuses `free: true` vouchers. | Gives vouchers to `<player>`, notifies them if online, and refreshes their cache. |
| `/redeem admin take <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Refuses `free: true` vouchers. | Takes up to `amount` vouchers (or all remaining) and reports how many were removed. |
| `/redeem admin balance <player>` | — | Lists every static voucher `<player>` holds or has claimed (showing its display name when loaded, or its ID if unloaded), along with balance, claim count, and time since last claim. |
| `/redeem admin pending <player>` | — | Lists unclaimed, unexpired pending rewards for `<player>` (`#<id>`, title, item stack count, and source tag). |
| `/redeem admin reset <player> <voucher>` | — | Resets `<player>`'s claim count and cooldown for `<voucher>` without touching their held balance. |
| `/redeem admin open <player>` | Target must be online; menu must be enabled. | Refreshes `<player>`'s cache and opens the voucher menu for them. Immediately replies `"Opened the menu for <player>."` even if `menu.name` is not loaded and the player receives the chat list instead. |
| `/redeem admin menus reset [menu]` | `[menu]` optional (`vouchers`, or legacy `redeem`). | Restores default menu files in `plugins/XaliRedeem/menus/`, backs up modified files as `<name>.conf.bak`, and reloads them in XaliMenu. |
| `/redeem admin reload` | — | Reloads `config.yml`, `language/<language>.yml`, all `vouchers/*.yml`, and XaliMenu integration. |
| `/redeem admin debug` | — | Toggles extra debug logging until the next reload or restart. |

## Common Command Examples

### Player Actions

```text
# Open the voucher GUI (or chat list fallback)
/redeem

# Claim a static voucher directly
/redeem daily

# Claim a specific pending/overflow reward by ID
/redeem pending:42

# Claim every ready pending reward that fits in inventory
/redeem all

# View page 2 of the chat list
/redeem list 2
```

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
# Give 3 vote-crate vouchers to Steve (works offline)
/redeem admin give Steve vote-crate 3

# Give by UUID (works even if the player has never joined this server)
/redeem admin give 069a79f4-44e9-4726-a5be-fca90e38aaf5 vip-voucher 1

# Remove 1 voucher from Steve
/redeem admin take Steve vote-crate 1

# Check Steve's static voucher balances and history
/redeem admin balance Steve

# Inspect Steve's waiting pending/overflow rewards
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
Vote Crate holds 3, redeemed 1 times, last 2 hours ago

> /redeem admin pending Steve
XALIREDEEM > Steve's pending rewards
#42 Mythic Crate Overflow: Diamonds (1 items, source: xalicrates:mythic)
```

*(Note: `balance` prints each voucher's display name when loaded, or its ID if unloaded. In `pending`, the number before `items` is the stored **stack count** — so one stack of 8 diamonds prints `1 items` — rather than the total item quantity shown in `/redeem list`.)*

> [!NOTE]
> Dynamic pending rewards (like full-inventory overflow) are added by other plugins through the [Public API](Public-API). Use `/redeem admin give` for static YAML vouchers and `/redeem admin pending <player>` to view waiting pending rewards.

## Console Integration

Use the full `/xaliredeem` command in vote listeners, web stores, or crate configs so no other plugin alias can intercept it:

**File:** `plugins/XaliVote/rewards.yml` *(example)*
```yaml
basic-vote:
  commands:
    - "xaliredeem admin give {player} vote-crate 1"
```

## Targeting Offline Players

Commands that take `<player>` (`give`, `take`, `balance`, `pending`, `reset`) look up players in this order:

1. Exact online username.
2. Standard UUID string (works even if the player has never joined this server).
3. Offline username previously cached by the server.
