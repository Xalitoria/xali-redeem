# Commands and Permissions

XaliRedeem registers commands through Paper's Brigadier API. All database-backed commands execute asynchronously off region threads and reply once complete.

## Command Aliases

Primary command: **`/xaliredeem`**

Aliases: `/redeem`, `/xredeem`, `/vouchers`, `/xvouchers`, `/voucher`, `/xvoucher`

Examples below use `/redeem`; all aliases behave identically.

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `xaliredeem.use` | `true` (everyone) | `/redeem`, `/redeem <voucher>`, `/redeem list`, `/redeem all`, `/redeem menu`, `/redeem help`, and clicking `xaliredeem:redeem` menu actions. Per-voucher eligibility is controlled by each voucher's `conditions`. |
| `xaliredeem.admin` | `op` | All `/redeem admin ...` subcommands and admin help lines in `/redeem help`. |

### Quick LuckPerms Setup

`xaliredeem.use` defaults to `true`. Grant `xaliredeem.admin` to staff groups and add any custom nodes referenced by voucher `permission` conditions:

```text
# Grant admin commands to the admin group
/lp group admin permission set xaliredeem.admin true

# Optional: Explicitly allow or block player commands on specific groups
/lp group default permission set xaliredeem.use true
/lp group guest permission set xaliredeem.use false

# Example: Grant a custom permission node checked by a voucher condition
/lp group member permission set myserver.member true
```

## Player Commands

Require `xaliredeem.use`. All commands except `/redeem help` are player-only (console prints `commands.player-only`).

| Command | Description |
|---|---|
| `/redeem` | Opens the configured XaliMenu GUI (`menu.name`), or falls back to `/redeem list` if menus are disabled or unavailable. |
| `/redeem <voucher>` | Claims a static voucher by ID (`/redeem daily`) or a dynamic pending reward (`/redeem pending:<id>`). Tab-completes visible IDs. |
| `/redeem list [page]` | Lists visible pending rewards and static vouchers in chat (`per-page` entries per page, default `8`). Entries are clickable to claim. |
| `/redeem all` | Claims all ready dynamic pending rewards that fit in the player's inventory, stopping at the first reward that does not fit. |
| `/redeem menu` | Opens the GUI explicitly. Prints `commands.menu-off` if menus are disabled or unloaded. |
| `/redeem help` | Displays command help (includes admin commands if sender has `xaliredeem.admin`). |

## Administrator Commands

Require `xaliredeem.admin`. Usable both in-game and from the console.

| Command | Arguments / Limits | Description |
|---|---|---|
| `/redeem admin` | — | Prints full help including admin subcommands. |
| `/redeem admin give <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Rejects `free: true` vouchers. | Adds vouchers to `<player>` (saturates at `Int.MAX_VALUE`), notifies if online, and refreshes cache. |
| `/redeem admin take <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Rejects `free: true` vouchers. | Removes up to `amount` vouchers (or all remaining) and reports how many were taken. |
| `/redeem admin balance <player>` | — | Lists every static voucher `<player>` holds or has redeemed, with balance, redemption count, and time since last claim. |
| `/redeem admin pending <player>` | — | Lists unclaimed, unexpired pending rewards for `<player>` (`#<id>`, title, item count, `source` tag defaulting to `api`). |
| `/redeem admin reset <player> <voucher>` | — | Resets `<player>`'s redemption count (`redeemed = 0`) and cooldown (`last = 0`) for `<voucher>`. Preserves held balance. |
| `/redeem admin open <player>` | Target must be online; menu must be enabled. | Refreshes `<player>`'s cache and opens the voucher GUI for them. |
| `/redeem admin menus reset [menu]` | `[menu]` optional (`vouchers`, or legacy `redeem`). | Restores shipped menu file(s) in `plugins/XaliRedeem/menus/`, backs up modified files as `<name>.conf.bak`, and re-registers the folder with XaliMenu. |
| `/redeem admin reload` | — | Reloads `config.yml`, `language/<language>.yml`, all `vouchers/*.yml`, and re-checks XaliMenu integration. |
| `/redeem admin debug` | — | Toggles verbose debug logging until the next reload or restart. |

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

### Admin & Overflow Management

```text
# Grant 3 vote-crate vouchers to Steve (works offline)
/redeem admin give Steve vote-crate 3

# Grant by UUID (works even if the player has never joined this server)
/redeem admin give 069a79f4-44e9-4726-a5be-fca90e38aaf5 vip-voucher 1

# Remove 1 voucher from Steve
/redeem admin take Steve vote-crate 1

# View Steve's static voucher balances and history
/redeem admin balance Steve

# Inspect Steve's waiting pending/overflow rewards
/redeem admin pending Steve

# Clear Steve's cooldown and lifetime limit for starter-kit
/redeem admin reset Steve starter-kit

# Open the voucher GUI for an online player (useful from NPCs or console)
/redeem admin open Steve

# Reload config, language, and all voucher files
/redeem admin reload
```

> [!NOTE]
> Dynamic pending rewards (such as full-inventory overflow) are created by other plugins via the [Public API](Public-API). Use `/redeem admin give` for static YAML vouchers and `/redeem admin pending <player>` to inspect waiting pending rewards.

## Console Integration

Use the canonical `/xaliredeem` command in vote listeners, web store packages, or crate reward configs to avoid alias collisions.

**File:** `plugins/XaliVote/rewards.yml` (example)
```yaml
basic-vote:
  commands:
    - "xaliredeem admin give {player} vote-crate 1"
```

## Targeting Offline Players

Commands accepting `<player>` (`give`, `take`, `balance`, `pending`, `reset`) resolve targets in order:

1. Exact online username.
2. Standard UUID string (works even if the player has never joined this server).
3. Cached offline username previously seen on this server (`getOfflinePlayerIfCached`).
