# XaliRedeem

**XaliRedeem** saves player vouchers and unclaimed rewards in a database instead of as physical items. Players earn virtual vouchers from web stores, vote plugins, crates, events, or console commands, and claim them with `/redeem` in an optional **XaliMenu** GUI or a clickable chat list.

Other plugins (like **[XaliCrates](https://wiki.xalitoria.com/xali-crates/)**) can also save **pending rewards** — such as items that did not fit in a full inventory — through the public API. Pending rewards show up right next to regular vouchers in `/redeem` so players can claim them once they free up space.

## Features

- **YAML voucher files** — Create one `.yml` file per voucher in `plugins/XaliRedeem/vouchers/` with strict error checks, cooldowns, claim limits, held or free modes, and visibility options (`ALWAYS`, `HELD`, `READY`).
- **Claim conditions** — Check free inventory slots, permissions, worlds, server playtime, or PlaceholderAPI values before handing out rewards. Conditions are checked before and after claiming so players cannot bypass them.
- **Overflow and pending rewards** — Other plugins can store exact items (keeping enchantments, custom model data, shulker contents, and hidden item tags), commands, and messages through `XaliRedeemApi` without creating YAML files.
- **Optional XaliMenu GUI** — Players can browse and claim rewards from a paged menu (`xaliredeem:vouchers`) whose layout and buttons you can customize. Without XaliMenu (or when `menu.enabled: false`), `/redeem` shows a clickable chat list instead.
- **Multi-server safe** — Runs on SQLite for a single server or MariaDB/MySQL across networks. Atomic (all-or-nothing) database updates block players from double-claiming the same voucher across two servers.
- **Folia-native** — Database work runs in the background, while inventory checks and reward delivery run safely on each player's thread.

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
2. Create a new voucher file at `plugins/XaliRedeem/vouchers/welcome.yml`:

   **File:** `plugins/XaliRedeem/vouchers/welcome.yml`
   ```yaml
   # Display name shown in menus, chat lists, and messages
   name: "&aWelcome Kit"
   description:
     - "&7Starter tools and food."
   material: chest
   # Free vouchers can be claimed by anyone without /redeem admin give
   free: true
   # HELD shows free vouchers even if inventory is full (use READY to hide whenever ANY condition fails)
   show: HELD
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
       - "&aHere is your Welcome Kit!"
   ```

   *(Note: If you set `show: READY` instead of `show: HELD`, XaliRedeem hides the voucher whenever **any** condition fails — including when a player's inventory does not have 2 free slots! Using `show: HELD` or `show: ALWAYS` lets players still see the kit and see why they need to clear space.)*

3. Reload XaliRedeem, then open `/redeem` or claim `welcome` directly:

   ```text
   /redeem admin reload
   /redeem
   /redeem welcome
   ```

   **What you see in-game:**

   ```text
   Configuration reloaded: 2 vouchers.
   Here is your Welcome Kit!
   XALIREDEEM > You redeemed Welcome Kit.
   ```

   *(A fresh install starts with `example.yml`, so adding `welcome.yml` brings the total to `2 vouchers`. For paid or store vouchers with `free: false`, give copies to players with `/redeem admin give Steve <voucher> 1` before they claim.)*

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
- **Licensing**: The XaliRedeem plugin is licensed under **GPL-3.0-or-later**. The public API (`net.xalitoria.redeem:api`) is licensed under **MPL-2.0**.
- **Maven Repository**: [maven.xali.host/releases](https://maven.xali.host/releases) (`net.xalitoria.redeem:api`)
- **Documentation**: [PaperMC Docs](https://docs.papermc.io/paper/), [PlaceholderAPI Wiki](https://wiki.placeholderapi.com/), [LuckPerms Wiki](https://luckperms.net/wiki)
