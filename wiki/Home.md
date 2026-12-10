# XaliRedeem Wiki

**XaliRedeem** is a Paper and Folia plugin that stores player vouchers and unclaimed rewards in a database rather than as physical items. Players receive virtual vouchers from web stores, vote plugins, crates, events, or console commands, and claim them through `/redeem` in an optional **XaliMenu** GUI or a clickable chat list.

Other plugins (such as **XaliCrates**) can also store dynamic **pending rewards**—for example, items that did not fit in a full inventory—through the public Java/Bukkit API. Pending rewards appear alongside vouchers in `/redeem` and claim atomically once the player has free inventory slots.

## Features

- **Static YAML vouchers**: One `.yml` file per voucher in `plugins/XaliRedeem/vouchers/` with strict key validation, cooldowns, lifetime limits, held or free modes, and visibility rules (`ALWAYS`, `HELD`, `READY`).
- **Claim conditions**: Check free inventory slots, permissions, worlds, vanilla playtime, or PlaceholderAPI values before redeeming. Conditions are checked twice to prevent race conditions.
- **Dynamic pending rewards**: Plugins store exact `ItemStack`s (enchantments, custom model data, shulker contents, and PDC tags), commands, and messages through `XaliRedeemApi` without creating YAML files.
- **Optional XaliMenu GUI**: Ships a paged `xaliredeem:vouchers` menu powered by custom catalog, action, and item source extensions. Without XaliMenu (or with `menu.enabled: false`), `/redeem` falls back to a clickable chat list.
- **Multi-server safe**: Supports SQLite for single servers and MariaDB/MySQL across networks. Single guarded SQL updates prevent two servers from double-claiming the same voucher or pending reward.
- **Folia-native**: Database queries run asynchronously off region threads; inventory checks and reward delivery run on the player's entity scheduler (console commands run on the global region).

## Requirements

| Component | Requirement | Notes |
|---|---|---|
| Server | [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) 26.2+ | Built against 26.3 (`api-version: 26.2`, `folia-supported: true`). |
| Java | Java 25 | Required at runtime. |
| Database | SQLite, MariaDB, or MySQL | SQLite works out of the box. MariaDB or MySQL shares data across servers. |
| [XaliMenu](https://wiki.xalitoria.com/xali-menu/) | Optional (0.8.0+) | Renders the `xaliredeem:vouchers` GUI (`menu.enabled: true`). Requires PlaceholderAPI. |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Provides `%xredeem_...%` placeholders, `placeholder` conditions, and placeholders in rewards. |

## Quick Start

1. Place `xali-redeem-<version>-paper.jar` in `plugins/` and start the server. See [Installation](Installation).
2. Add a voucher YAML file under `plugins/XaliRedeem/vouchers/` (or edit `example.yml`) and reload:

**File:** `plugins/XaliRedeem/vouchers/welcome.yml`
```yaml
display-name: "&aWelcome Kit"
description:
  - "&7Starter tools and food."
mode: FREE
max-claims: 1
conditions:
  - type: inventory-space
    slots: 2
rewards:
  items:
    - material: STONE_PICKAXE
      amount: 1
    - material: COOKED_BEEF
      amount: 16
  message: "&aClaimed your Welcome Kit!"
```

3. Reload and test in game:

```text
/redeem admin reload
/redeem admin give Steve welcome 1
/redeem
```

## Contents

| Page | Summary |
|---|---|
| [Installation](Installation) | Requirements, first start, SQLite/MariaDB/MySQL setup, building from source, and removal. |
| [Configuration](Configuration) | Directory layout, `config.yml` reference, copy-paste database setups, and language files. |
| [Vouchers and Conditions](Vouchers-and-Conditions) | Static voucher schema, annotated YAML examples, all 7 conditions, reward order, and pending rewards. |
| [Menus and Overflow](Menus-and-Overflow) | XaliMenu integration, `xaliredeem:vouchers`, resetting menus, XaliMenu extensions, and overflow handoff. |
| [Commands and Permissions](Commands-and-Permissions) | Player and admin commands, common examples, LuckPerms setup, and offline player lookup. |
| [Placeholders](Placeholders) | `%xredeem_...%` PlaceholderAPI expansion with usage examples, reward variables, and `SafeFiller` formatters. |
| [Public API](Public-API) | Maven/Gradle setup, `XaliRedeemApi`, `PendingReward.Builder`, Kotlin/Java examples, and Folia threading. |
| [Troubleshooting](Troubleshooting) | Problem/Fix reference for inventory blocks, missing GUIs, strict YAML errors, databases, and placeholders. |

## External Resources

- **GitHub**: [Xalitoria/xali-redeem](https://github.com/Xalitoria/xali-redeem) ([Releases](https://github.com/Xalitoria/xali-redeem/releases), [Issues](https://github.com/Xalitoria/xali-redeem/issues), [License](https://github.com/Xalitoria/xali-redeem/blob/main/LICENSE))
- **Maven Repository**: [maven.xali.host/releases](https://maven.xali.host/releases) (`net.xalitoria.redeem:api`)
- **Documentation**: [PaperMC Docs](https://docs.papermc.io/paper/), [PlaceholderAPI Wiki](https://wiki.placeholderapi.com/), [LuckPerms Wiki](https://luckperms.net/wiki)
