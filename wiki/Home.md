# XaliRedeem

**XaliRedeem** is a Paper and Folia plugin that saves player vouchers and unclaimed rewards in a database instead of as physical items. Players earn virtual vouchers from web stores, vote plugins, crates, events, or console commands, and claim them with `/redeem` in an optional **XaliMenu** GUI or a clickable chat list.

Other plugins (like **[XaliCrates](https://wiki.xalitoria.com/xali-crates/)**) can also save **pending rewards** — such as items that could not fit in a full inventory — through the public API. Pending rewards show up right next to regular vouchers in `/redeem` and can be claimed safely once the player frees up space.

## Features

- **YAML voucher files** — Create one `.yml` file per voucher in `plugins/XaliRedeem/vouchers/` with strict error checks, cooldowns, claim limits, held or free modes, and visibility options (`ALWAYS`, `HELD`, `READY`).
- **Claim conditions** — Check free inventory slots, permissions, worlds, server playtime, or PlaceholderAPI values before handing out rewards. Conditions are verified before and after claiming so players cannot bypass them.
- **Overflow and pending rewards** — Other plugins can store exact items (keeping enchantments, custom model data, shulker contents, and hidden item tags), commands, and messages through `XaliRedeemApi` without creating YAML files.
- **Optional XaliMenu GUI** — Ships a paged `xaliredeem:vouchers` menu with custom catalog, redeem action, and display-item extensions. Without XaliMenu (or when `menu.enabled: false`), `/redeem` shows a clickable chat list instead.
- **Multi-server safe** — Runs on SQLite for a single server or MariaDB/MySQL across networks. Atomic (all-or-nothing) database updates stop players from double-claiming the same voucher across two servers.
- **Folia-native (built for Folia's regional threads)** — Database lookups run off gameplay threads, while inventory checks and reward delivery run safely on each player's thread.

## Requirements

| Component | Requirement | Notes |
|---|---|---|
| Server | [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) `26.2+` | `26.3` recommended; Folia-safe. |
| Java | Java `25` | Required at runtime. |
| Database | SQLite, MariaDB, or MySQL | SQLite works out of the box; MariaDB or MySQL syncs across multiple servers. |
| [XaliMenu](https://wiki.xalitoria.com/xali-menu/) | Optional (`0.8.0+`) | Displays the `xaliredeem:vouchers` GUI when `menu.enabled: true`. Requires PlaceholderAPI. |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Adds `%xredeem_...%` placeholders, `placeholder` conditions, and placeholders in rewards. |

## Quick Start

1. Put `xali-redeem-<version>-paper.jar` into `plugins/` and start the server. See [Installation](Installation).
2. Create a voucher file inside `plugins/XaliRedeem/vouchers/` (or edit `example.yml`):

   **File:** `plugins/XaliRedeem/vouchers/welcome.yml`
   ```yaml
   # Display name shown in menus, chat lists, and messages
   name: "&aWelcome Kit"
   description:
     - "&7Starter tools and food."
   material: chest
   # Free vouchers can be claimed by anyone without /redeem admin give
   free: true
   # Hide this voucher once the player has already claimed it
   show: READY
   # Allow 1 lifetime claim per player (0 = unlimited)
   max-redemptions: 1
   conditions:
     - type: inventory-space
       slots: 2
   rewards:
     items:
       - material: stone_pickaxe
         amount: 1
       - material: cooked_beef
         amount: 16
     message:
       - "&aClaimed your Welcome Kit!"
   ```

3. Reload XaliRedeem and claim your new free voucher in-game (open `/redeem` or claim it right away with `/redeem welcome`):

   ```text
   /redeem admin reload
   /redeem
   /redeem welcome
   ```

   **What you see in-game:**

   ```text
   Configuration reloaded: 2 vouchers.
   Claimed your Welcome Kit!
   XALIREDEEM > You redeemed Welcome Kit.
   ```

   *(For paid or store vouchers with `free: false`, grant copies to players with `/redeem admin give Steve <voucher> 1` before they claim.)*

## Documentation

| Page | Covers |
|---|---|
| [Installation](Installation) | Server requirements, first startup, SQLite and MariaDB/MySQL setup, building from source, and removal. |
| [Configuration](Configuration) | Folder layout, `config.yml` reference, starter database configs, and language files. |
| [Vouchers and Conditions](Vouchers-and-Conditions) | Voucher YAML options, real examples, all 7 conditions, reward order, and pending rewards. |
| [Menus and Overflow](Menus-and-Overflow) | XaliMenu setup, `xaliredeem:vouchers`, resetting menus, custom menu extensions, and overflow storage. |
| [Commands and Permissions](Commands-and-Permissions) | Player and admin commands, examples, LuckPerms setup, and targeting offline players. |
| [Placeholders](Placeholders) | `%xredeem_...%` PlaceholderAPI tags with examples, reward variables, and language formatters. |
| [Public API](Public-API) | Gradle and Maven setup, `XaliRedeemApi`, `PendingReward.Builder`, Kotlin and Java examples, and Folia rules. |
| [Troubleshooting](Troubleshooting) | Clear fixes for full inventories, missing GUIs, YAML errors, databases, and placeholders. |

## External Resources

- **GitHub**: [Xalitoria/xali-redeem](https://github.com/Xalitoria/xali-redeem) ([Releases](https://github.com/Xalitoria/xali-redeem/releases), [Issues](https://github.com/Xalitoria/xali-redeem/issues), [License](https://github.com/Xalitoria/xali-redeem/blob/main/LICENSE))
- **Maven Repository**: [maven.xali.host/releases](https://maven.xali.host/releases) (`net.xalitoria.redeem:api`)
- **Documentation**: [PaperMC Docs](https://docs.papermc.io/paper/), [PlaceholderAPI Wiki](https://wiki.placeholderapi.com/), [LuckPerms Wiki](https://luckperms.net/wiki)
