# Vouchers and Conditions

XaliRedeem handles two kinds of rewards inside `/redeem`:

1. **Static vouchers** — Reusable rewards defined as YAML files in `plugins/XaliRedeem/vouchers/<name>.yml`.
2. **Dynamic pending rewards** — One-time rewards stored by other plugins through the [Public API](Public-API).

## Virtual vs. Physical Vouchers

XaliRedeem keeps voucher balances, claim counts, and cooldowns in a database instead of as physical paper items:

- Players cannot drop vouchers in lava, lose them on death, or duplicate physical items.
- Web stores, vote plugins, and console scripts can grant vouchers even while a player is offline (`/redeem admin give <player> <voucher> [amount]`).
- Players claim rewards from `/redeem` (GUI or chat list) or directly with `/redeem <voucher>`.

## Defining Static Vouchers

Each `.yml` file in `plugins/XaliRedeem/vouchers/` defines one voucher. The filename without `.yml` is the voucher's **ID** (for example, `daily.yml` is claimed with `/redeem daily`).

- **Allowed IDs**: Lowercase letters, numbers, `_`, and `-`, 1–64 characters (`[a-z0-9_-]{1,64}`).
- **Reserved IDs (not allowed)**: `list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, `all`.
- **Strict validation**: Misspelled or unknown keys skip that one voucher file with a console error while every valid voucher still loads.

On first startup (when `plugins/XaliRedeem/vouchers/` does not exist yet), XaliRedeem creates [example.yml](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/vouchers/example.yml). Run `/redeem admin reload` after adding or editing voucher files.

### Voucher File Schema

| Key | Type | Default | Description |
|---|---|---|---|
| `name` | Text | *(required)* | Display name shown in menus, chat lists, and messages. Supports `&`, hex, CMI gradients, and MiniMessage. |
| `description` | List of text | `[]` | Lore lines exposed via `%xredeem_description_<id>_<line>%`. |
| `material` | Text | `paper` | Menu icon. Supports any XaliMenu item (`gold_ingot`, `chest`, `head:<player>`, `nexo:<id>`, `itemsadder:<id>`). |
| `free` | Boolean | `false` | `false`: Held voucher granted via `/redeem admin give` or the API and consumed on claim. `true`: Anyone passing conditions can claim without being given one first. |
| `show` | Mode | `HELD` | Who sees this voucher in `/redeem`: `ALWAYS` (everyone), `HELD` (players holding at least 1, or everyone if `free: true`), or `READY` (only players who can claim right now). |
| `cooldown` | Duration | `0s` | Wait time between claims (`30s`, `5m`, `2h`, `1d`, `1h 30m`). `0s` disables cooldowns. |
| `max-redemptions` | Number | `0` | Lifetime claim limit per player (`0` = unlimited). |
| `conditions` | List of checks | `[]` | Requirements checked in order before claiming. The first failed check stops the claim. |
| `rewards` | Object | `{}` | Actions run on claim (`commands`, `player-commands`, `items`, `message`, `broadcast`). |

## Examples

### One-Time Starter Kit

A free welcome kit every player can claim once, checking for 3 free inventory slots first:

**File:** `plugins/XaliRedeem/vouchers/starter-kit.yml`
```yaml
name: "&aStarter Kit"
description:
  - "&7Welcome gear for new players."
  - "&7Claimable once per player."
material: chest
# Anyone can claim without /redeem admin give
free: true
# Hide from /redeem after the player claims it
show: READY
cooldown: 0s
max-redemptions: 1

conditions:
  - type: inventory-space
    # Matches the 3 item stacks below
    slots: 3
    message: "&cFree up 3 inventory slots to claim your Starter Kit."

rewards:
  items:
    - material: stone_pickaxe
      amount: 1
      name: "&eStarter Pickaxe"
      lore:
        - "&7Basic mining tool."
    - material: cooked_beef
      amount: 16
    - material: torch
      amount: 32
  commands:
    # Play a sound using vanilla /playsound
    - "playsound minecraft:entity.player.levelup master {player}"
  message:
    - "&aStarter Kit claimed."
```

### VIP Rank Voucher (Permission Check)

A held store voucher given with `/redeem admin give <player> vip-voucher 1`. Uses `no-permission` so players who already own VIP cannot accidentally waste it:

**File:** `plugins/XaliRedeem/vouchers/vip-voucher.yml`
```yaml
name: "&6&lVIP Rank Voucher"
description:
  - "&7Activates the &6VIP &7rank."
  - "&7Blocked if you already own VIP."
material: nether_star
# Granted by store/admin and spent when redeemed
free: false
# Only visible while the player holds at least 1
show: HELD
cooldown: 0s
max-redemptions: 1

conditions:
  - type: no-permission
    node: group.vip
    message: "&cYou already have the VIP rank."
  - type: world
    worlds: [world_nether, world_the_end]
    invert: true
    message: "&cReturn to the Overworld to claim this voucher."

rewards:
  commands:
    - "lp user {player} parent add vip"
    - "playsound minecraft:ui.toast.challenge_complete master {player}"
  message:
    - "&aYour &6VIP &arank is now active."
  broadcast:
    - "&e{player} &7claimed a &6&lVIP Rank Voucher&7."
```

### Playtime-Gated Daily Bonus

A free 24-hour reward requiring the `myserver.member` permission and at least 5 hours of playtime:

**File:** `plugins/XaliRedeem/vouchers/veteran-daily.yml`
```yaml
name: "&bVeteran Daily Bonus"
description:
  - "&7Every 24 hours after 5h playtime."
  - "&7Grants $500 and 2 Golden Apples."
material: gold_ingot
free: true
show: HELD
cooldown: 1d
# Unlimited lifetime claims
max-redemptions: 0

conditions:
  - type: permission
    node: myserver.member
    message: "&cMembers only."
  - type: playtime
    min: 5h
    message: "&cRequires at least 5 hours of playtime."
  - type: inventory-space
    slots: 1

rewards:
  commands:
    - "eco give {player} 500"
  items:
    - material: golden_apple
      amount: 2
  message:
    - "&aVeteran Daily Bonus claimed."
```

## Conditions

Every item in `conditions:` needs a `type` key and accepts an optional `message` line to replace the default failure message from `language/<language>.yml`.

Conditions run when a player claims a voucher and whenever the GUI refreshes, so keep them lightweight.

| `type` | Settings | Default | Passes When |
|---|---|---|---|
| `inventory-space` | `slots` (`1`–`36`) | `slots: 1` | The player has at least `slots` empty main-inventory slots (armor and off-hand slots do not count). |
| `permission` | `node` (non-blank) | — | The player has `node`. |
| `permission-any` | `nodes` (non-empty list) | — | The player has at least one listed permission. |
| `no-permission` | `node` (non-blank) | — | The player does **not** have `node`. |
| `world` | `worlds` (non-empty list), `invert` | `invert: false` | The player is inside one of `worlds` (case-insensitive), or outside all of them when `invert: true`. |
| `playtime` | `min` (duration) | — | The player's vanilla server playtime stat is at least `min` (for example, `30m`, `2h`, `1d`). |
| `placeholder` | `value`, `operator`, `expected` | `operator: "=="` | `value <operator> expected` is true after expanding PlaceholderAPI placeholders. |

### `placeholder` Condition Details

- **Needs PlaceholderAPI**: Vouchers with `type: placeholder` are skipped on load if PlaceholderAPI is not installed.
- **Operators**: `==`, `!=`, `>`, `>=`, `<`, `<=`, `contains`.
- **Expansion**: Both `value` and `expected` expand PlaceholderAPI placeholders when they include `%`.
- **Comparison**: Both sides are trimmed. If both look like numbers (whole or decimal), XaliRedeem compares them numerically (`contains` checks text). Otherwise, `==`, `!=`, and `contains` ignore letter case, while `>`, `>=`, `<`, and `<=` return `false`.

**File:** `plugins/XaliRedeem/vouchers/<name>.yml` *(condition snippet)*
```yaml
conditions:
  - type: placeholder
    value: "%vault_eco_balance%"
    operator: ">="
    expected: "1000"
    message: "&cRequires at least $1,000."
```

> [!TIP]
> The default GUI refreshes every 5 seconds and re-checks every condition. Avoid slow placeholders that query remote websites or databases on every check.

## Rewards

Rewards run in this exact order on claim:

| Order | Key | What Happens |
|---|---|---|
| 1 | `commands` | Console commands without a leading `/`. |
| 2 | `player-commands` | Commands run as the player without a leading `/`. |
| 3 | `items` | Items added to the player's inventory. Extra items drop at the player's feet — add an `inventory-space` condition to prevent drops. |
| 4 | `message` | Chat lines sent to the claiming player. Supports `&`, hex, CMI gradients, and MiniMessage. |
| 5 | `broadcast` | Chat lines sent to every online player. |

> [!NOTE]
> Static vouchers do not have a `sound` key. To play a sound on claim, run `playsound minecraft:entity.player.levelup master {player}` inside `rewards.commands`.

### Item Reward Fields (`rewards.items`)

| Key | Type | Default | Description |
|---|---|---|---|
| `material` | Text | *(required)* | Valid Bukkit item material (such as `bread` or `diamond_sword`), checked on load. |
| `amount` | Number | `1` | Item count (`1`–`2304`). |
| `name` | Text | `null` | Optional display name. |
| `lore` | List of text | `[]` | Optional lore lines. |

### Reward Placeholders

All reward fields replace `{player}`, `{uuid}`, `{voucher}` (static vouchers only), `{name}` (voucher display name or pending reward title), and any PlaceholderAPI `%...%` tag. Inside `message`, `broadcast`, `rewards.items[].name`, and `rewards.items[].lore`, player names, pending reward `{name}` titles, and PlaceholderAPI results stay plain text so players cannot inject colors or clicks. Static voucher `{name}` values keep their colors, and PlaceholderAPI tokens with spaces are ignored in plain-text mode.

## Redemption Safety

Every claim follows a strict safety flow so players can never dupe or lose a voucher:

1. XaliRedeem checks held balance, claim limits, cooldowns, and all conditions.
2. It locks the player briefly so double-clicking cannot claim twice at once.
3. It deducts the voucher in the database in one atomic (all-or-nothing) check across all connected servers.
4. Before delivering items, it double-checks that the player is still online, alive, and still meets every condition (such as still having free inventory slots).
5. If a condition changed right before delivery started, XaliRedeem refunds the voucher automatically and tells the player why. Once delivery starts, no refund runs so partial rewards cannot be duplicated.

## Dynamic Pending Rewards

Other plugins save one-time pending rewards through the [Public API](Public-API):

- Need no YAML file in `vouchers/`.
- Keep exact Minecraft item data (enchantments, hidden item tags, custom model data, shulker and bundle contents) along with optional icons, commands, player commands, messages, broadcasts, source tags, and expiration dates.
- Check empty main-inventory slots automatically by default. XaliRedeem skips empty stacks and counts the slots needed for each item's stack limit (so 64 ender pearls require 4 slots instead of 1).
- Use IDs like `pending:<id>`, appear ahead of static vouchers in `/redeem` and `/redeem list`, and can be bulk-claimed with `/redeem all`.
- Cleaned up automatically every 30 minutes (removing expired unclaimed rewards and already-claimed rows after a 10-minute grace period).
