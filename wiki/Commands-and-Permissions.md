# Commands and Permissions

XaliRedeem registers its commands through Paper's Brigadier lifecycle API. All database-backed commands execute asynchronously off region threads and reply once the query completes.

## Command Names and Aliases

Primary command: **`/xaliredeem`**

Aliases: `/redeem`, `/xredeem`, `/vouchers`, `/xvouchers`, `/voucher`, `/xvoucher`

All examples below use `/redeem`, but any alias works identically.

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `xaliredeem.use` | `true` (everyone) | `/redeem`, `/redeem <voucher>`, `/redeem list`, `/redeem all`, `/redeem menu`, `/redeem help`, and clicking `xaliredeem:redeem` menu actions. Per-voucher eligibility is controlled by each voucher's `conditions`. |
| `xaliredeem.admin` | `op` | All `/redeem admin ...` subcommands and displays admin usage lines in `/redeem help`. |

## Player Commands

All player commands require `xaliredeem.use`. Every command except `/redeem help` is player-only (running them from the console prints `commands.player-only`).

| Command | Description |
|---|---|
| `/redeem` | Opens the configured XaliMenu voucher menu (`menu.name`), or falls back to `/redeem list` in chat when menus are disabled or unavailable. |
| `/redeem <voucher>` | Redeems a static voucher by ID (e.g., `/redeem daily`) or claims a dynamic pending reward by synthetic ID (`/redeem pending:<id>`). Tab-completes visible voucher IDs and pending reward IDs. |
| `/redeem list [page]` | Lists visible pending rewards and static vouchers in chat (`per-page` entries per page, default `8`). Each entry is clickable to redeem immediately. |
| `/redeem all` | Claims as many ready dynamic pending rewards as currently fit in the player's inventory, stopping as soon as a reward does not fit. |
| `/redeem menu` | Explicitly opens the voucher menu. Prints `commands.menu-off` if menus are disabled or XaliMenu has not loaded the menu. |
| `/redeem help` | Displays the command help message (includes admin subcommands if the sender has `xaliredeem.admin`). |

## Administrator Commands

All administrator commands require `xaliredeem.admin` and work from both in-game and the server console (suitable for web stores, vote listeners, NPCs, and scripts).

| Command | Arguments / Notes | Description |
|---|---|---|
| `/redeem admin` | — | Shows full command help including admin subcommands. |
| `/redeem admin give <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Rejects `free: true` vouchers. | Adds vouchers to `<player>`'s balance (saturates at `Int.MAX_VALUE`), notifies the player if online, and refreshes their cache. |
| `/redeem admin take <player> <voucher> [amount]` | `amount`: `1`–`100000` (default `1`). Rejects `free: true` vouchers. | Removes up to `amount` vouchers from `<player>` (or all remaining if they hold fewer) and reports how many were taken. |
| `/redeem admin balance <player>` | — | Lists every voucher `<player>` currently holds or has ever redeemed, showing held count, total redemptions, and time since last redemption. |
| `/redeem admin pending <player>` | — | Lists all unclaimed, unexpired dynamic pending rewards for `<player>`, showing `#<id>`, title, stored item count, and `source` tag (defaults to `api`). |
| `/redeem admin reset <player> <voucher>` | — | Resets `<player>`'s redemption count (`redeemed = 0`) and cooldown timestamp (`last = 0`) for `<voucher>`. Keeps their held voucher balance untouched. |
| `/redeem admin open <player>` | `<player>` must be online; requires menu enabled. | Refreshes `<player>`'s cache and opens the voucher menu for them (useful from console commands, NPCs, or crates). |
| `/redeem admin menus reset [menu]` | `[menu]` optional (currently `vouchers`; also accepts legacy `redeem`). | Restores the shipped menu file(s) in `plugins/XaliRedeem/menus/`, backing up modified files as `<name>.conf.bak`, and re-registers the folder with XaliMenu. |
| `/redeem admin reload` | — | Reloads `config.yml`, `language/<language>.yml`, all `vouchers/*.yml` files, and re-checks XaliMenu files/hook. Reports loaded voucher count. |
| `/redeem admin debug` | — | Toggles verbose debug logging on or off until the next reload or restart. |

## Targeting Offline Players

Commands that take `<player>` (`give`, `take`, `balance`, `pending`, `reset`) resolve targets in this order:

1. Exact online player username.
2. Standard UUID string (works even if the player has never joined this specific server—useful in multi-server networks or web stores).
3. Cached offline player name previously seen by this server (`getOfflinePlayerIfCached`).

## Console Integration Example

In another plugin's reward commands (such as XaliVote's `rewards.yml`):

```yaml
basic-vote:
  commands:
    - "xaliredeem admin give {player} vote-crate 1"
```
