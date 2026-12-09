# XaliRedeem Wiki

**XaliRedeem** is a Paper and Folia voucher and pending-reward plugin that stores rewards in a database instead of as physical items. Players hold virtual vouchers—handed out by web stores, vote rewards, events, or other plugins—and redeem them from an optional XaliMenu GUI or directly in chat.

Alongside static YAML vouchers, XaliRedeem exposes a Java/Bukkit API for dynamic **pending rewards** (such as full-inventory overflow items or ad-hoc loot from plugins like XaliCrates). Pending rewards appear alongside vouchers in `/redeem` and claim atomically once the player has free inventory space.

## Key Features

- **Static configurable vouchers**: One YAML file per voucher in `plugins/XaliRedeem/vouchers/` with strict key validation, cooldowns, lifetime limits, held or free modes, and visibility rules (`ALWAYS`, `HELD`, `READY`).
- **Condition checks**: Verify empty inventory slots, permissions, worlds, vanilla playtime, or PlaceholderAPI expressions before redeeming, with a double-check pass to prevent race conditions.
- **Dynamic pending and overflow rewards**: Other plugins store exact `ItemStack`s, commands, messages, and custom icons through `XaliRedeemApi` without creating static voucher files.
- **Optional XaliMenu GUI**: Ships a paged `xaliredeem:vouchers` menu powered by custom catalog, action, and item source extensions. Without XaliMenu (or with `menu.enabled: false`), `/redeem` falls back to a clickable chat list.
- **Multi-server safe**: SQLite, MariaDB, and MySQL support using single guarded SQL updates so two servers sharing a database cannot double-spend the last voucher or double-claim a pending reward.
- **Folia-native**: All database I/O runs asynchronously off region threads; inventory checks and reward delivery execute on the player's entity scheduler (with console commands queued on the global region).

## Platform and Dependencies

| Component | Requirement | Notes |
|---|---|---|
| Server | Paper or Folia 26.2+ | Built against 26.3 (`api-version: 26.2`, `folia-supported: true`). |
| Java | Java 25 | Required at runtime. |
| Database | SQLite, MariaDB, or MySQL | SQLite works out of the box; MariaDB or MySQL enables multi-server syncing. |
| XaliMenu | Optional (0.8.0+) | Renders the `xaliredeem:vouchers` GUI (`menu.enabled: true`). XaliMenu requires PlaceholderAPI. |
| PlaceholderAPI | Optional | Provides `%xredeem_...%` placeholders, `placeholder` voucher conditions, and placeholders in rewards. |

## Quick Start

1. Place `xali-redeem-<version>-paper.jar` in your server's `plugins/` folder and start the server. See [Installation](Installation).
2. Inspect the generated `plugins/XaliRedeem/vouchers/example.yml`, customize it or add new `<name>.yml` files, and run `/redeem admin reload`. See [Vouchers and Conditions](Vouchers-and-Conditions).
3. Give a player a voucher from the console or in-game:
   ```console
   user $ /redeem admin give <player> example 1
   ```
4. The player runs `/redeem` to open the voucher menu (or click the entry in chat) and claim their reward.

## Documentation Index

| Page | Description |
|---|---|
| [Installation](Installation) | Requirements, installing the plugin jar, SQLite/MariaDB/MySQL setup, building from source, and clean removal. |
| [Configuration](Configuration) | Directory layout, every `config.yml` setting and default, database options, and `language/<lang>.yml` customization. |
| [Vouchers and Conditions](Vouchers-and-Conditions) | Static voucher YAML schema, virtual vs. physical claiming, all 7 condition types, reward execution order, and dynamic pending rewards. |
| [Menus and Overflow](Menus-and-Overflow) | XaliMenu integration, the shipped `xaliredeem:vouchers` menu, resetting menus, registered XaliMenu extensions, and plugin overflow handoff. |
| [Commands and Permissions](Commands-and-Permissions) | Every player and administrator command, command aliases, permission nodes, and argument completion. |
| [Placeholders](Placeholders) | The `%xredeem_...%` PlaceholderAPI expansion (including offline caching), reward placeholders, and `SafeFiller` language formatters. |
| [Public API](Public-API) | Maven/Gradle setup, `XaliRedeemApi`, `PendingReward.Builder`, `StoredReward`, Kotlin and Java examples, and Folia threading notes. |
| [Troubleshooting](Troubleshooting) | Resolving full-inventory blocks, missing or outdated XaliMenu files, strict voucher errors, database issues, and placeholder quirks. |
