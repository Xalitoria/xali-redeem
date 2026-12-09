# Vouchers and Conditions

XaliRedeem manages two kinds of claimable rewards:

1. **Static vouchers** defined as YAML files in `plugins/XaliRedeem/vouchers/<name>.yml`.
2. **Dynamic pending rewards** created at runtime by other plugins via [Public API](Public-API) and stored in `<prefix>pending`.

## Virtual vs. Physical Claiming

XaliRedeem is intentionally a **virtual** voucher system—there are no physical paper/ticket items in player inventories. Balances, redemption counts, and cooldown timestamps live in the database:

- Players cannot lose vouchers on death, accidentally place/consume them, or duplicate physical voucher items.
- Shops, vote plugins, crates, and console scripts grant vouchers even while a player is offline (`/redeem admin give <player> <voucher> [amount]`).
- Players redeem vouchers from the XaliMenu GUI (`/redeem`), by clicking entries in `/redeem list`, or by running `/redeem <voucher>`.

## Defining Static Vouchers

Each `.yml` file inside `plugins/XaliRedeem/vouchers/` defines one voucher. The filename without `.yml` is the voucher's **ID** (for example, `daily.yml` is redeemed with `/redeem daily`).

- **Allowed ID characters**: lowercase letters, digits, `_`, and `-`, 1 to 64 characters (`[a-z0-9_-]{1,64}`).
- **Reserved IDs** (rejected because they collide with subcommands): `list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, `all`.
- **Strict validation**: Misspelled or unknown keys cause that file to fail loading with a clear console message; all valid voucher files still load.

On first start (only when `plugins/XaliRedeem/vouchers/` does not exist yet), XaliRedeem writes [example.yml](https://github.com/Xalitoria/xali-redeem/blob/main/paper/resources/vouchers/example.yml).

### Voucher File Schema

| Key | Type | Default | Description |
|---|---|---|---|
| `name` | String | *(required)* | Display name shown in menus, chat lists, and messages. Supports legacy `&`, hex, CMI gradients, and MiniMessage. |
| `description` | List of Strings | `[]` | Lore/description lines exposed through `%xredeem_description_<id>_<line>%`. |
| `material` | String | `paper` | Icon drawn in the XaliMenu GUI. Accepts any XaliMenu material (`gold_ingot`, `chest`, `head:<player>`, `nexo:<id>`, `itemsadder:<id>`, etc.). |
| `free` | Boolean | `false` | `false`: held voucher granted via `/redeem admin give` or API and consumed on redeem. `true`: nobody holds it; anyone passing conditions can redeem (ideal for daily rewards or one-time starter gifts). |
| `show` | Enum | `HELD` | Visibility in the menu and `/redeem list`: `ALWAYS` (everyone sees it), `HELD` (players holding at least 1, or everyone for a `free: true` voucher), or `READY` (only players who can redeem it right now). |
| `cooldown` | Duration | `0s` | Wait time after redeeming before the player can redeem again (`30s`, `5m`, `2h`, `1d`, `1h 30m`). `0s` disables cooldowns. Must be finite and non-negative. |
| `max-redemptions` | Integer | `0` | Lifetime redemption cap per player. `0` means unlimited. Must be `>= 0`. |
| `conditions` | List of Objects | `[]` | Requirements that must **all** pass before redeeming. Evaluated in order; the first failure blocks redemption. |
| `rewards` | Object | `{}` | Actions executed when redeemed (`commands`, `player-commands`, `items`, `message`, `broadcast`). |

### Example: Held Voucher (`starter.yml`)

```yaml
name: "&6Starter Crate"
description:
  - "&7A bundle of starter gear."
  - "&7Requires 2 free inventory slots."
material: chest
free: false
show: HELD
cooldown: 0s
max-redemptions: 0
conditions:
  - type: inventory-space
    slots: 2
rewards:
  commands:
    - "give {player} diamond 3"
  items:
    - material: bread
      amount: 16
      name: "&eStarter Bread"
      lore:
        - "&7Fresh from the bakery."
  message:
    - "&aYou opened the &6Starter Crate&a!"
  broadcast:
    - "&e{player} &7opened a &6Starter Crate&7."
```

### Example: Free Daily Reward (`daily.yml`)

```yaml
name: "&aDaily Gift"
description:
  - "&7Claimable once every 24 hours."
material: gold_ingot
free: true
show: HELD
cooldown: 1d
max-redemptions: 0
conditions:
  - type: inventory-space
    slots: 1
  - type: permission
    node: myserver.member
    message: "&cMembers only."
rewards:
  commands:
    - "eco give {player} 500"
  items:
    - material: golden_apple
      amount: 2
  message:
    - "&aEnjoy your daily gift, {player}!"
```

## Conditions

Every condition entry in `conditions:` requires a `type` field and accepts an optional `message` string that overrides the default failure message in `language/<lang>.yml`.

Conditions run on the player's own thread both **when redeeming** and **every time the menu is drawn or refreshed**, so they must be fast and side-effect free.

| `type` | Settings | Default | Passes When |
|---|---|---|---|
| `inventory-space` | `slots` (`1`–`36`) | `slots: 1` | The player has at least `slots` empty storage inventory slots (armor and off-hand slots do not count). |
| `permission` | `node` (non-blank) | — | The player has the permission node. |
| `permission-any` | `nodes` (non-empty list) | — | The player has at least one of the listed permission nodes. |
| `no-permission` | `node` (non-blank) | — | The player does **not** have the permission node. |
| `world` | `worlds` (non-empty list), `invert` | `invert: false` | The player is in one of `worlds` (case-insensitive), or in **none** of them when `invert: true`. |
| `playtime` | `min` (duration string) | — | The player's vanilla `PLAY_ONE_MINUTE` statistic on this server is at least `min` (e.g., `30m`, `2h`, `1d`). |
| `placeholder` | `value`, `operator`, `expected` | `operator: "=="` | `value <operator> expected` evaluates to true after PlaceholderAPI expansion. |

### `placeholder` Condition Details

- **Requires PlaceholderAPI**: If PlaceholderAPI is not installed, any voucher containing a `placeholder` condition is rejected at load time.
- **Operators**: `==`, `!=`, `>`, `>=`, `<`, `<=`, `contains`.
- **Expansion**: Both `value` and `expected` are parsed through PlaceholderAPI when they contain `%`.
- **Numeric vs. text comparison**: Both sides are trimmed. If both parse as decimal numbers (`BigDecimal`), numeric comparison is used (and `contains` checks substring match). Otherwise, `==`, `!=`, and `contains` compare case-insensitively, and ordering operators (`>`, `>=`, `<`, `<=`) evaluate to `false`.

```yaml
conditions:
  - type: placeholder
    value: "%vault_eco_balance%"
    operator: ">="
    expected: "1000"
    message: "&cYou need at least $1,000 to claim this."
  - type: world
    worlds: [world_nether, world_the_end]
    invert: true
    message: "&cReturn to the Overworld to claim this."
  - type: playtime
    min: 2h
```

> [!TIP]
> Because `placeholder` conditions evaluate on every menu refresh (default every 5 seconds in `vouchers.conf`), avoid placeholders that perform blocking network or database queries.

## Rewards

Rewards execute on the player's entity thread in the following strict order:

| Order | Key | Behavior |
|---|---|---|
| 1 | `commands` | Console commands without a leading `/`. Dispatched on the global region on Folia. |
| 2 | `player-commands` | Commands executed by the player (`player.performCommand`), without a leading `/`. |
| 3 | `items` | Bukkit `ItemStack`s added to the player's inventory. Anything that does not fit drops naturally at the player's feet—pair with an `inventory-space` condition to prevent drops. |
| 4 | `message` | Lines sent to the redeeming player. Supports `&` colors, hex, CMI gradients, and MiniMessage. |
| 5 | `broadcast` | Lines sent to every online player on the server. |

> [!NOTE]
> XaliRedeem does not have a dedicated `sound` key in `rewards`. To play a sound on redemption, run Minecraft's `/playsound` command under `rewards.commands` (for example, `playsound minecraft:entity.player.levelup master {player}`).

### Item Reward Fields (`rewards.items`)

| Key | Type | Default | Description |
|---|---|---|---|
| `material` | String | *(required)* | Valid Bukkit item `Material` name (e.g., `bread`, `diamond_sword`). Validated against the server registry on load. |
| `amount` | Integer | `1` | Stack quantity (`1`–`2304`). |
| `name` | String | `null` | Optional custom display name (italic disabled by default unless explicitly styled). |
| `lore` | List of Strings | `[]` | Optional item lore lines (italic disabled by default). |

### Reward Placeholders

All reward fields substitute:

- `{player}` — Player's username.
- `{uuid}` — Player's UUID.
- `{voucher}` — Static voucher ID (static vouchers only).
- `{name}` — Voucher's display name (or pending reward title).
- Any PlaceholderAPI `%...%` placeholder when PlaceholderAPI is installed.

ISO control characters are stripped from commands, and player/PAPI input in `message` and `broadcast` is sanitized with `verbatim()` so players cannot inject click events or formatting tags.

## Redemption Safety and Double-Checking

When a player redeems a static voucher:

1. XaliRedeem checks held count, limit, cooldown, and every condition in memory.
2. It acquires a per-player lock (`busy`) so rapid double-clicks cannot overlap.
3. Off-thread, `HoldingRepository.consume` runs a single guarded SQL `UPDATE` enforcing balance, `max-redemptions`, and `cooldown` atomically across all servers sharing the database.
4. Back on the player's entity thread, XaliRedeem verifies the player is still online and alive and **re-checks every condition** (preventing two concurrent claims from sharing the same free inventory slots).
5. If any pre-check fails before delivery starts, the database row is automatically refunded (`HoldingRepository.refund`) and the player receives `redeem.interrupted` plus the failing condition message. Once reward delivery begins, no refund occurs so partial rewards can never be duplicated.

## Dynamic Pending Rewards

Dynamic pending rewards are ad-hoc entries stored in `<prefix>pending` by other plugins through [Public API](Public-API) (for example, XaliCrates storing full-inventory overflow loot). Unlike static vouchers:

- They require **no YAML file** in `vouchers/`.
- They preserve exact serialized Bukkit `ItemStack`s (enchantments, PDC, custom model data, shulker/bundle contents) and optional custom icons, commands, player commands, messages, broadcasts, source tags, and expiration timestamps.
- They automatically enforce empty inventory space (`requiredSlots`, defaulting to the number of stored item stacks when `-1`) with the same atomic DB claim and double-check rollback semantics as static vouchers.
- They are identified by `pending:<id>`, appear ahead of static vouchers in `/redeem` and `/redeem list`, and can be bulk-claimed with `/redeem all`.
- A background task runs every 30 minutes to purge expired unclaimed rewards (`expires_at <= now`) and already-claimed rows past a 10-minute safety grace period.
