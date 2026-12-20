# XaliRedeem

**XaliRedeem** is a voucher plugin for Paper and Folia where vouchers are saved in the database instead of as physical items. A shop, vote reward, or event gives vouchers through a command or API, and players claim them from a menu or with `/redeem`. Each voucher can require **conditions** (like free inventory space or a permission) before running commands, giving items, and messaging the player. You can also make free vouchers with cooldowns and limits for daily rewards or one-time gifts.

The [XaliMenu](../menu/README.md) GUI is optional: if `menu.enabled` is `false` or XaliMenu is not installed, `/redeem` lists clickable vouchers right in chat and everything else works the same.

**AI assistance:** We use AI to help write code, tests, and docs. A human carefully reviews and tests everything before release.

> [!WARNING]
> **0.x.x versions can break things:** This project is still on a `0.x.x` version and in active development. Configs, commands, APIs, and saved data can change or break between updates, so always back up your server and check the release notes or recent commits before updating.

## Contents

- [Installation](#installation): [Requirements](#requirements), [Modules](#modules),
  [Building and installing](#building-and-installing), [Removal](#removal)
- [How it works](#how-it-works)
- [Configuration](#configuration): [Files](#files), [Messages](#messages), [config.yml](#configyml),
  [Vouchers](#vouchers), [The menu](#the-menu)
- [Usage](#usage): [Commands](#commands), [Placeholders](#placeholders),
  [Handing out vouchers from other plugins](#handing-out-vouchers-from-other-plugins)
- [Development](#development)
- [See also](#see-also)
- [External resources](#external-resources)
- [License](#license)

## Installation

### Requirements

| Software | Needed | Purpose |
|---|---|---|
| Paper or Folia 26.2+ | Yes | The Minecraft server (requires Java 25). |
| XaliMenu | No | The voucher menu, turned on with `menu.enabled` (on by default). It needs PlaceholderAPI too, which it requires itself. |
| PlaceholderAPI | No | The `%xredeem_...%` placeholders, which the menu reads the vouchers' text from; `placeholder` conditions; placeholders in rewards. |

### Modules

| Module | Description |
|---|---|
| `redeem/api` | `net.xalitoria.redeem`: public Java/Bukkit API (`XaliRedeemApi`, `PendingReward`, `StoredReward`). Shaded into the plugin jar; licensed under `MPL-2.0` ([`api/LICENSE`](api/LICENSE)). |
| `redeem/paper` | `mc.xalitoria.redeem.paper`: the plugin, `xali-redeem-<version>-paper.jar`. |

### Building and installing

```console
user $ ./gradlew :redeem:paper:shadowJar
```

Copy `build/libs/redeem/xali-redeem-<version>-paper.jar` into `plugins`. The descriptor comes from the
[Gradle plugin](../xali-gradle/README.md); the `paper { }` block is in `redeem/build.gradle.kts`. The plugin loads after XaliMenu
and PlaceholderAPI when they are installed. The API of XaliMenu is not bundled: it comes from XaliMenu's jar when `menu.enabled`
is on, and nothing of it is loaded otherwise.

### Removal

Delete the jar. `plugins/XaliRedeem/` (with its `menus/` folder), the tables `<prefix>holding` and `<prefix>pending`, and any custom menu in `plugins/XaliMenu/menus` stay. Delete any custom menu that uses a XaliRedeem action or catalog so XaliMenu does not report it as broken.

## How it works

1. A voucher is a file in `plugins/XaliRedeem/vouchers/<name>.yml`, see [Vouchers](#vouchers). The first start writes
   `example.yml` there.
2. `/redeem admin give <player> <voucher> [amount]` gives a player vouchers (from the console too, so a shop, a crate or
   a vote reward can run it). Free vouchers are not given; anyone can redeem them.
3. The player opens `/redeem`, or types `/redeem <voucher>`. Redeeming checks the cooldown, the limit and **every condition**,
   uses the voucher up, checks the conditions once more (so a second redeem started at the same moment cannot use the same
   free slots twice) and runs the rewards. If a condition fails the second time, or the player left meanwhile, the voucher is
   put back.
4. Counts, redemption totals, and last-redeem timestamps are stored in the database. Servers sharing one database share vouchers safely: if two servers try to redeem a player's last voucher at the exact same moment, only one succeeds.

## Configuration

### Files

| File | Holds |
|---|---|
| `plugins/XaliRedeem/config.yml` | Settings, see below. |
| `plugins/XaliRedeem/language/<language>.yml` | Every message, written with the defaults on the first start. |
| `plugins/XaliRedeem/vouchers/<name>.yml` | One voucher each. |
| `plugins/XaliRedeem/xaliredeem.db` | The data, with `database.type: sqlite`. |
| `plugins/XaliRedeem/menus/vouchers.conf` | The menu `xaliredeem:vouchers`, written when missing (`menu.write-menu`) and never changed after. |

A YAML file the plugin writes (the configuration, the language) is written with its defaults when it is missing and
**never rewritten after**, so your comments and layout stay. A setting or message that a later version adds takes its default
until you add it yourself; to get a fresh file with everything in it, rename yours and reload.

`/redeem admin reload` reads the configuration, the language and the vouchers again. A voucher that is wrong is left out and the
console says why; the others load. In a voucher file a misspelled key is an error, not ignored.

### Messages

A message names its values: `You redeemed {voucher}.` The comment above a message in the language file lists the names it takes, and a
translation can use them in any order, more than once, or not at all. `{amount|number}` writes a number in the language's digits,
`{time|duration}` a length of time in the words of `words`, and `{count|plural:reward,rewards}` picks a form, see "Filling a message" in
the [util README](../util/README.md). The header of `/redeem list` also takes `{previous_page}`, `{current_page}`, `{next_page}`,
`{last_page}`, `{per_page}`, `{elements}` and `{command}`, for page buttons
(`<click:run_command:'/{command} {next_page}'>&a>></click>`). Names and text that players typed cannot add formatting or click actions of
their own; the names of vouchers and rewards keep their colors.

> [!IMPORTANT]
> Up to 0.6 messages were filled by position (`{0}`, `{1}`). Such a placeholder now shows as written. Edit the language file, or
> rename it and reload to get a fresh one.

### config.yml

| Key | Default | Meaning |
|---|---|---|
| `debug` | `false` | Log what the plugin does. `/redeem admin debug` toggles it. |
| `language` | `en-us` | The file in `language/` that messages are read from. |
| `menu.enabled` | `true` | Use XaliMenu for the menu. Without XaliMenu the console says so once and the chat list is used. Turning it on while the server runs needs `/xmenu reload` to read the menu file. |
| `menu.name` | `xaliredeem:vouchers` | The menu `/redeem` opens: an id, or the name of a menu of your own in `plugins/XaliMenu/menus`. |
| `menu.write-menu` | `true` | Write the shipped menu when it is missing from `plugins/XaliRedeem/menus`, at start and reload. A file that is there is never changed. |
| `per-page` | `8` | Lines per page of `/redeem list`. |
| `database.*` | SQLite | `sqlite`, `mariadb` or `mysql`, and the table prefix (`xaliredeem_`). |

### Vouchers

**File** `plugins/XaliRedeem/vouchers/daily.yml`: redeemed with `/redeem daily`.

```yaml
name: "&aDaily Gift"
description: ["&7Once a day."]
material: gold_ingot          # what the menu draws; any XaliMenu material (nexo:<id>, head:<player>...)
free: true                    # nobody holds it; anyone who passes the conditions can redeem it
show: HELD                    # ALWAYS, HELD (those who hold one; everyone, for a free voucher) or READY (only when redeemable)
cooldown: 1d                  # 30s, 5m, 2h, 1d or 1h 30m
max-redemptions: 0            # per player, ever; 0 for no limit
conditions:
  - type: inventory-space
    slots: 2
  - type: permission
    node: myserver.member
    message: "&cMembers only."
rewards:
  commands: ["give {player} diamond 3"]
  items:
    - material: apple
      amount: 3
      name: "&cShiny Apple"
  message: ["&aEnjoy, {player}!"]
```

A held voucher (`free: false`, the default) is used up by redeeming and given with `/redeem admin give`.

**Conditions** are tested when the player redeems and every time the menu is drawn, so the menu shows what stands in the way
(the first condition that fails, or the cooldown, the limit, or not holding the voucher). Each may have a `message` that
replaces the default text.

| Type | Settings | Holds when |
|---|---|---|
| `inventory-space` | `slots` (1) | The player has that many empty slots (armor and the off hand don't count). |
| `permission` | `node` | The player has the permission. |
| `permission-any` | `nodes` | The player has at least one of them. |
| `no-permission` | `node` | The player does not have it. |
| `world` | `worlds`, `invert` | The player is in one of the worlds, or in none of them with `invert: true`. |
| `playtime` | `min` | The player has played that long on this server (the game's own statistic). |
| `placeholder` | `value`, `operator`, `expected` | The placeholder compares as asked: `==`, `!=`, `>`, `>=`, `<`, `<=` or `contains`. Numbers compare as numbers, other text without regard to case. Needs PlaceholderAPI, and is read on every menu refresh, so use a quick one. |

**Rewards** run in this order. `{player}`, `{uuid}`, `{voucher}` (its name here) and `{name}` (its display name) are filled in, and
PlaceholderAPI's placeholders if it is installed.

| Key | Does |
|---|---|
| `commands` | Console commands, without the slash. |
| `player-commands` | Commands the player runs as themselves. |
| `items` | Vanilla Bukkit `material` name, `amount`, `name`, and `lore`. Put into the player's inventory; extras drop at their feet, so pair with an `inventory-space` condition. |
| `message` | Lines told to the player. Colors, hex, CMI gradients and MiniMessage work. |
| `broadcast` | Lines told to everyone. |

A voucher's file name is its ID: lowercase letters, digits, `_`, and `-`. The names `list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, and `all` are reserved by commands.

### The menu

With XaliMenu (0.8.0 or newer), XaliRedeem ships a ready-to-use paged voucher menu:

- **Where files live:** `plugins/XaliRedeem/menus/vouchers.conf`, read by XaliMenu under the `xaliredeem` [namespace](../menu/README.md#namespaces) as `xaliredeem:vouchers`.
- **Never overwritten:** Written only when missing (`menu.write-menu`). Once the file exists, it is yours and updates never touch it — edit freely and run `/xmenu reload`.
- **Reset command:** Run `/redeem admin menus reset` to restore the shipped menu. Your previous copy is saved beside it as `vouchers.conf.bak` (one backup per menu, replaced by the next reset or web editor save), and XaliMenu reloads it.
- **Web editor:** XaliMenu's web editor (0.10.0+) edits and saves it while keeping its header comment.
- **Old files:** Earlier XaliRedeem versions wrote `redeem.conf` into XaliMenu's folder. It is no longer used (logged on startup); update old configs with `menu.name: redeem` to `xaliredeem:vouchers` and delete the old file.

XaliRedeem registers three extensions in XaliMenu so any menu can use them:

| What | Name | Does |
|---|---|---|
| Catalog | `xaliredeem:vouchers` | The vouchers and dynamic pending rewards (`pending:<id>`) the player can see, one element each, with `{id}`, `{name}`, `{material}`, `{amount}`, `{redeemed}`, `{ready}` and `{pending}`. |
| Action | `xaliredeem:redeem`, `voucher = "{id}"` | Redeems that voucher or claims that pending reward and draws the menu again. |
| Item source | `xaliredeem:pending/<id>` | Resolves to the exact icon or first item of a stored dynamic pending reward. |

XaliMenu shows an element's values as plain text, **without colors**, so the item template reads the vouchers' formatted text from placeholders instead: `%xredeem_name_{id}%`, `%xredeem_description_{id}_1%`, and `%xredeem_status_{id}%`. The menu does not need `commands` (`register = false`): `/redeem` opens it.

```hocon
pages {
  catalog { type = "xaliredeem:vouchers" }
  slots = [10, 11, 12, 13, 14, 15, 16]
  item {
    material = "{material}"
    name = "%xredeem_name_{id}%"
    lore = ["%xredeem_description_{id}_1%", "%xredeem_status_{id}%"]
    click.any.actions = [{ type = "xaliredeem:redeem", voucher = "{id}" }]
  }
}
```

## Usage

### Commands

`/xaliredeem`, also `/redeem`, `/xredeem`, `/vouchers`, `/xvouchers`, `/voucher` and `/xvoucher`.

| Command | Permission | Does |
|---|---|---|
| `/redeem` | `xaliredeem.use` | Opens the menu, or lists the vouchers when there is no menu. |
| `/redeem help` | `xaliredeem.use` | Shows the command help list. |
| `/redeem <voucher\|pending:<id>>` | `xaliredeem.use` | Redeems a voucher or claims one dynamic pending reward (`pending:<id>`). |
| `/redeem list [page]` | `xaliredeem.use` | The player's vouchers and pending rewards in chat; click one to redeem it. |
| `/redeem all` | `xaliredeem.use` | Claims all ready dynamic pending rewards that fit in the player's inventory. |
| `/redeem menu` | `xaliredeem.use` | Opens the menu; says so when it is not on. |
| `/redeem admin give <player> <voucher> [amount]` | `xaliredeem.admin` | Gives vouchers; the player is told. A player who has never been on this server can be named by UUID. |
| `/redeem admin take <player> <voucher> [amount]` | `xaliredeem.admin` | Takes up to that many. |
| `/redeem admin balance <player>` | `xaliredeem.admin` | What the player holds, how often they redeemed each voucher and when last. |
| `/redeem admin pending <player>` | `xaliredeem.admin` | Lists a player's stored dynamic pending rewards (from other plugins such as XaliCrates). |
| `/redeem admin reset <player> <voucher>` | `xaliredeem.admin` | Starts the cooldown and limit of that voucher again. |
| `/redeem admin open <player>` | `xaliredeem.admin` | Opens the menu for a player (a console can use it from an NPC or a crate). |
| `/redeem admin menus reset [menu]` | `xaliredeem.admin` | Put the shipped menu back, keeping your file as `<name>.conf.bak`. |
| `/redeem admin reload`, `debug` | `xaliredeem.admin` | Reload the files; toggle the debug log. |

Everyone has `xaliredeem.use` unless a permission plugin takes it away; operators have `xaliredeem.admin`. Who may redeem a
particular voucher is up to its conditions.

### Placeholders

PlaceholderAPI answers from memory (what is known of players who are online), never from the database.

Offline players work too: the first lookup loads their balances from the database in the background (returning empty until ready), then serves them from memory (refreshed after 30 seconds while actively queried and evicted after 10 minutes idle). Because voucher conditions (like permissions, worlds, or live placeholders) need an online player, offline checks skip conditions and evaluate only held counts, `max-redemptions`, and `cooldown`.

For all per-voucher placeholders below, `<id>` can be either a static voucher ID or `pending:<id>` for a dynamic pending reward:

| Placeholder | Is |
|---|---|
| `%xredeem_total%` | How many vouchers and pending rewards the player holds. |
| `%xredeem_pending%` | How many dynamic pending rewards the player holds. |
| `%xredeem_count%` | How many vouchers and pending rewards the player can see. |
| `%xredeem_amount_<id>%`, `%xredeem_redeemed_<id>%` | How many of it they hold, and how often they redeemed it. |
| `%xredeem_ready_<id>%` | `true` when they can redeem it now. |
| `%xredeem_status_<id>%` | What stands in the way, or "Click to redeem" (colored). |
| `%xredeem_cooldown_<id>%` | Seconds before they can redeem it again; 0 when they can. |
| `%xredeem_name_<id>%`, `%xredeem_description_<id>_<line>%` | The voucher's text, with its colors; the line counts from 1. |

### Handing out vouchers from other plugins

Other plugins can either compile against `redeem/api` (`libs.xali.redeem.api`, `net.xalitoria.redeem.XaliRedeemApi`, found in Bukkit's services manager) or run `/xaliredeem admin give {player} <voucher> [amount]` as the console.

Through `XaliRedeemApi`, a plugin can:

- Give or take static vouchers (`giveVoucher`, `takeVoucher`, `getVoucherAmount`).
- Store ad-hoc dynamic rewards that are **not** defined in `vouchers/*.yml` (`giveReward`, `giveItem`, `giveItems`) — for example, full-inventory overflow items or custom rewards from [XaliCrates](../crates/README.md). Stored items, icons, commands, and messages persist in `<prefix>pending`, appear alongside vouchers in `/redeem` and the XaliMenu menu, and claim atomically when the player has free inventory space.

**Example (XaliVote):** XaliVote has built-in support for giving vouchers with `vouchers:` (see [XaliVote's XaliRedeem section](../vote/README.md#xaliredeem)), so you do not need to write a raw command:

**File** `plugins/XaliVote/rewards.yml`

```yaml
basic-vote:
  vouchers:
    vote-crate: 1
```

Any other plugin without direct integration can hand out a voucher by running `xaliredeem admin give {player} vote-crate 1` as the console.

## Development

### Source layout

XaliRedeem has two modules — `redeem/api` (`net.xalitoria.redeem`) and `redeem/paper` (`mc.xalitoria.redeem.paper`) — with no `common` or `velocity` module:

| Where | Holds |
|---|---|
| `redeem/api` (`net.xalitoria.redeem`) | `XaliRedeemApi`, `PendingReward`, and `StoredReward` (Java/Bukkit types only, no Kotlin types in signatures). |
| `redeem/paper` `XaliRedeem.kt` | The composition root: wires everything in `onEnable`. |
| `voucher` | `Voucher` (the file model), `Vouchers` (reading the folder), `Condition` (sealed interface decoded via kaml `type`), and `Status` (why a voucher cannot be redeemed). |
| `service` | `RedeemService` (check, consume, check again, run, return on failure) and `RewardRunner` (commands, items, messages). |
| `data/db` | `HoldingTable` / `HoldingRepository` (vouchers) and `PendingRewardTable` / `PendingRewardRepository` (dynamic pending rewards). Claims run in a single transaction so two servers cannot spend the last voucher or claim a pending reward twice. |
| `data/config`, `data/model` | `MainConfig`, `MessageConfig`, and the model classes. |
| `command`, `listener` | `RedeemCommand` (Brigadier, Minecraft's command system) and `PlayerListener`. |
| `external` | `MenuHook` (the only class that touches XaliMenu's API), `ShippedMenus`, `RedeemExpansion`, and `Placeholders` (PlaceholderAPI). |
| `resources` | `vouchers/example.yml`, written on first start, and `menu/vouchers.conf`, written when missing. |

### Testing

Run Gradle from the workspace root:

```console
user $ ./gradlew :redeem:api:test :redeem:paper:test
```

The tests read voucher files (including the bundled example), check condition comparisons and messages, and test the database rules against real SQLite files: holding, giving, taking, cooldowns, limits, returning on failure, dynamic pending rewards, and concurrent claims racing for the last voucher.
What unit tests cannot cover (Folia + XaliMenu clicks) is tested live using `menu/live`: run `menu/live/setup.sh`, copy the plugin jar into `$XM_DIR/server/plugins`, and join with a bot.

| Test | Covers |
|---|---|
| `AddonSurface` (`redeem/api`) | Verifies `redeem/api` exposes only JDK, Bukkit, and `net.xalitoria.redeem` types with no Kotlin runtime leakage. |
| `VoucherFiles` (`redeem/paper`) | Reading voucher files, the bundled example, reserved names, and misspelled keys. |
| `HoldingStore` (`redeem/paper`) | Voucher database rules: holding, giving, taking, cooldowns, limits, giving back, and concurrent redeems racing for the last voucher. |
| `PendingRewardStore` (`redeem/paper`) | Dynamic pending rewards in SQLite: storing, listing, expiring, claiming, unclaiming, and concurrent claim races. |
| `ShippedMenusTest` (`redeem/paper`) | Writing missing menus without touching admin edits, `.conf.bak` backups on reset, and detecting legacy files in XaliMenu's folder. |
| `ConfigFile` (`redeem/paper`) | Defaults and invalid values in `config.yml`. |
| `Messages` (`redeem/paper`) | Named placeholders, durations in words, and escaping untrusted player text. |

**Adding a condition**

1. Add a `@Serializable` class with a `@SerialName` (the `type` of the file) implementing `Condition` in `voucher/Condition.kt`:
   `test(player)` runs on the player's thread and must be cheap, and `validate()` reports a wrong setting.
2. Add its default text to `MessageConfig` (the `when` that picks the message for a failed condition) and to the language file.
3. Add a case to `VoucherFiles`, and a row to the table under [Vouchers](#vouchers).

**Adding a reward**

1. Add the key to `Rewards` in `voucher/Voucher.kt` and run it in `RewardRunner`, in the order the table lists.
2. Fill in the placeholders the other rewards get, and test it through `VoucherFiles`.

> [!NOTE]
> XaliMenu strips colors from the values of a catalog. Formatted text (the name, the description, the status) reaches the
> menu through `%xredeem_...%` placeholders, not through `{name}`.

## See also

- [Public API Wiki](wiki/Public-API.md) — `XaliRedeemApi` and `PendingReward` examples
- [XaliMenu](../menu/README.md) — the menus, catalogs and actions XaliRedeem registers
- [XaliVote](../vote/README.md) and [XaliRefer](../refer/README.md) — plugins that can hand out vouchers
- [Gradle plugin](../xali-gradle/README.md) — descriptors and library loading
- [Root README](../README.md) — the workspace

## External resources

- [PlaceholderAPI](https://wiki.placeholderapi.com/) — the placeholders

## License

Copyright (C) 2026 Xalitoria. Licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`), see [`LICENSE`](LICENSE). The `api` module is licensed under the **Mozilla Public License Version 2.0** (`MPL-2.0`), see [`api/LICENSE`](api/LICENSE).
