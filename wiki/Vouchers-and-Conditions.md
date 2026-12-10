# Vouchers and Conditions

XaliRedeem manages two reward types in `/redeem`:

1. **Static vouchers** — Reusable rewards defined as YAML files in `plugins/XaliRedeem/vouchers/<name>.yml`.
2. **Dynamic pending rewards** — One-off entries created by other plugins via the [Public API](Public-API) and stored in `<prefix>pending`.

## Virtual vs. Physical Vouchers

XaliRedeem stores voucher balances, redemption counts, and cooldown timestamps in the database rather than as physical paper items:

- Players cannot lose vouchers on death, accidentally consume them, or duplicate physical items.
- Web stores, vote plugins, and console scripts can grant vouchers while a player is offline (`/redeem admin give <player> <voucher> [amount]`).
- Players claim rewards from `/redeem` (GUI or chat list) or `/redeem <voucher>`.

## Defining Static Vouchers

Each `.yml` file in `plugins/XaliRedeem/vouchers/` defines one voucher. The filename without `.yml` is the voucher's **ID** (for example, `daily.yml` is claimed via `/redeem daily`).

- **Allowed IDs**: Lowercase letters, digits, `_`, and `-`, 1–64 characters (`[a-z0-9_-]{1,64}`).
- **Reserved IDs (rejected)**: `list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, `all`.
- **Strict validation**: Misspelled or unknown keys cause that voucher to fail loading with a console error; all valid vouchers still load.

On first start (when `plugins/XaliRedeem/vouchers/` does not exist), XaliRedeem writes [example.yml](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/vouchers/example.yml). Run `/redeem admin reload` after adding or editing voucher files.

### Voucher File Schema

| Key | Type | Default | Description |
|---|---|---|---|
| `name` | String | *(required)* | Display name shown in menus, chat lists, and messages. Supports `&`, hex, CMI gradients, and MiniMessage. |
| `description` | List of Strings | `[]` | Lore lines exposed via `%xredeem_description_<id>_<line>%`. |
| `material` | String | `paper` | GUI icon. Accepts any XaliMenu material (`gold_ingot`, `chest`, `head:<player>`, `nexo:<id>`, `itemsadder:<id>`). |
| `free` | Boolean | `false` | `false`: Held voucher granted via `/redeem admin give` or API and consumed on claim. `true`: Anyone passing conditions can redeem without holding one. |
| `show` | Enum | `HELD` | Visibility in `/redeem`: `ALWAYS` (everyone), `HELD` (holders of >= 1, or everyone if `free: true`), or `READY` (only players who can claim now). |
| `cooldown` | Duration | `0s` | Wait time before redeeming again (`30s`, `5m`, `2h`, `1d`, `1h 30m`). `0s` disables cooldowns. |
| `max-redemptions` | Integer | `0` | Lifetime claim limit per player. `0` means unlimited. |
| `conditions` | List of Objects | `[]` | Requirements that must all pass before claiming. Checked in order; the first failure blocks redemption. |
| `rewards` | Object | `{}` | Actions run on claim (`commands`, `player-commands`, `items`, `message`, `broadcast`). |

## Examples

### One-Time Starter Kit

A free welcome kit every player can claim once, checking for 3 empty slots before delivering items.

**File:** `plugins/XaliRedeem/vouchers/starter-kit.yml`
```yaml
name: "&aStarter Kit"
description:
  - "&7Welcome gear for new players."
  - "&7Claimable once per player."
material: chest
free: true           # No /redeem admin give needed
show: READY          # Hides itself after the player claims it
cooldown: 0s
max-redemptions: 1   # One claim per player

conditions:
  - type: inventory-space
    slots: 3         # Matches the 3 item stacks below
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
    # No dedicated sound key exists; use vanilla /playsound
    - "playsound minecraft:entity.player.levelup master {player}"
  message:
    - "&aStarter Kit claimed."
```

### VIP Rank Voucher (Permission Check)

A held store voucher granted via `/redeem admin give <player> vip-voucher 1`. Uses `no-permission` so players who already have VIP cannot waste it.

**File:** `plugins/XaliRedeem/vouchers/vip-voucher.yml`
```yaml
name: "&6&lVIP Rank Voucher"
description:
  - "&7Activates the &6VIP &7rank."
  - "&7Blocked if you already own VIP."
material: nether_star
free: false          # Granted by store/admin and consumed on claim
show: HELD           # Visible only while held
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

A free 24-hour reward requiring the `myserver.member` permission and at least 5 hours of server playtime.

**File:** `plugins/XaliRedeem/vouchers/veteran-daily.yml`
```yaml
name: "&bVeteran Daily Bonus"
description:
  - "&7Every 24 hours after 5h playtime."
  - "&7Grants $500 and 2 Golden Apples."
material: gold_ingot
free: true
show: HELD           # Visible to everyone since free: true
cooldown: 1d
max-redemptions: 0   # Unlimited lifetime claims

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

Each entry in `conditions:` requires a `type` key and accepts an optional `message` string to override the default text in `language/<language>.yml`.

Conditions execute on the player's entity thread both on claim and on every GUI refresh, so they must remain fast and side-effect free.

| `type` | Settings | Default | Passes When |
|---|---|---|---|
| `inventory-space` | `slots` (`1`–`36`) | `slots: 1` | Player has at least `slots` empty main-inventory slots (excludes armor and off-hand). |
| `permission` | `node` (non-blank) | — | Player has `node`. |
| `permission-any` | `nodes` (non-empty list) | — | Player has at least one listed permission node. |
| `no-permission` | `node` (non-blank) | — | Player does not have `node`. |
| `world` | `worlds` (non-empty list), `invert` | `invert: false` | Player is in one of `worlds` (case-insensitive), or in none of them when `invert: true`. |
| `playtime` | `min` (duration string) | — | Player's vanilla `PLAY_ONE_MINUTE` stat on this server is at least `min` (`30m`, `2h`, `1d`). |
| `placeholder` | `value`, `operator`, `expected` | `operator: "=="` | `value <operator> expected` evaluates to true after PlaceholderAPI expansion. |

### `placeholder` Condition Details

- **Requires PlaceholderAPI**: Vouchers with `type: placeholder` are rejected at load time if PlaceholderAPI is absent.
- **Operators**: `==`, `!=`, `>`, `>=`, `<`, `<=`, `contains`.
- **Expansion**: Both `value` and `expected` expand through PlaceholderAPI when containing `%`.
- **Comparison**: Both sides are trimmed. If both parse as decimal numbers (`BigDecimal`), numeric comparison is used (`contains` checks substring). Otherwise, `==`, `!=`, and `contains` compare case-insensitively, and ordering operators (`>`, `>=`, `<`, `<=`) return `false`.

```yaml
conditions:
  - type: placeholder
    value: "%vault_eco_balance%"
    operator: ">="
    expected: "1000"
    message: "&cRequires at least $1,000."
```

> [!TIP]
> The default GUI refreshes every 5 seconds, re-evaluating every condition. Avoid placeholders that perform blocking network or database calls.

## Rewards

Rewards run on the player's entity thread in this fixed order:

| Order | Key | Behavior |
|---|---|---|
| 1 | `commands` | Console commands without leading `/`. Queued on the global region on Folia. |
| 2 | `player-commands` | Commands run as the player (`player.performCommand`), without leading `/`. |
| 3 | `items` | Bukkit `ItemStack`s added to the inventory. Excess items drop at the player's feet; pair with `inventory-space` to prevent drops. |
| 4 | `message` | Lines sent to the claiming player. Supports `&`, hex, CMI gradients, and MiniMessage. |
| 5 | `broadcast` | Lines sent to every online player. |

> [!NOTE]
> Static rewards have no `sound` key. To play a sound, run `playsound minecraft:entity.player.levelup master {player}` inside `rewards.commands`.

### Item Reward Fields (`rewards.items`)

| Key | Type | Default | Description |
|---|---|---|---|
| `material` | String | *(required)* | Valid Bukkit item `Material` (e.g., `bread`, `diamond_sword`), validated on load. |
| `amount` | Integer | `1` | Stack quantity (`1`–`2304`). |
| `name` | String | `null` | Optional display name (italic disabled unless styled). |
| `lore` | List of Strings | `[]` | Optional lore lines (italic disabled unless styled). |

### Reward Placeholders

All reward fields substitute `{player}`, `{uuid}`, `{voucher}` (static vouchers only), `{name}` (voucher display name or pending reward title), and any PlaceholderAPI `%...%` tag. Control characters are stripped from commands, and player/PlaceholderAPI input in `message` and `broadcast` is wrapped in `verbatim()` to block formatting or click-action injection.

## Redemption Safety

Each static voucher claim executes five steps:

1. Check held balance, lifetime limit, cooldown, and conditions in memory.
2. Acquire a per-player lock (`busy`) so concurrent clicks cannot overlap.
3. Off-thread, `HoldingRepository.consume` runs one guarded SQL `UPDATE` enforcing balance, `max-redemptions`, and `cooldown` atomically across all connected servers.
4. Back on the player's entity thread, verify the player is online and alive and re-check all conditions.
5. If any pre-check fails before delivery starts, `HoldingRepository.refund` refunds the database row and sends `redeem.interrupted` plus the failing reason. Once delivery begins, no refund occurs so partial rewards cannot duplicate.

## Dynamic Pending Rewards

Dynamic pending rewards are stored in `<prefix>pending` by other plugins via the [Public API](Public-API):

- Require no YAML file in `vouchers/`.
- Preserve exact serialized Bukkit `ItemStack`s (enchantments, PDC, custom model data, shulker/bundle contents) plus optional icon, commands, player commands, messages, broadcasts, source tag, and expiration time.
- Enforce free main-inventory slots (`requiredSlots`, defaulting to `items.size` when `-1`) with the same atomic claim and refund safety as static vouchers.
- Use IDs of the form `pending:<id>`, appear before static vouchers in `/redeem` and `/redeem list`, and bulk-claim with `/redeem all`.
- Purged every 30 minutes by a background task (expired unclaimed rows where `expires_at <= now`, and claimed rows past a 10-minute grace period).
