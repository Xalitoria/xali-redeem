# XaliRedeem

**XaliRedeem** is a Folia-safe voucher and reward-delivery plugin for Paper and Folia servers. Players redeem physical or stored vouchers for items and commands, with condition checks, full-inventory overflow protection, XaliMenu claim GUIs, and a Java API.

**AI assistance:** We use AI to help write code, tests, and docs. A human carefully reviews and tests everything before release.

> [!WARNING]
> **0.x.x — Early Development:** XaliRedeem is on `0.7.3` and in active development. Configs, commands, APIs, and saved data can change between minor updates. Back up your server and check the release notes or commit log before updating.

## Documentation

Read the full guides on the **[Xalitoria Wiki](https://wiki.xalitoria.com/xali-redeem/)**, or browse the Markdown sources in [`wiki/`](wiki/):

- [Home](wiki/Home.md) — overview and quick start
- [Installation](wiki/Installation.md) — setup and database choices
- [Configuration](wiki/Configuration.md) — `config.yml` and language files
- [Vouchers and Conditions](wiki/Vouchers-and-Conditions.md) — defining rewards, item stacks, commands, and condition rules
- [Menus and Overflow](wiki/Menus-and-Overflow.md) — pending claims, full-inventory safety, and XaliMenu GUIs
- [Commands and Permissions](wiki/Commands-and-Permissions.md) — `/xaliredeem`, `/redeem`, and permission nodes
- [Placeholders](wiki/Placeholders.md) — PlaceholderAPI (`%xredeem_...%`) and language placeholders
- [Public API](wiki/Public-API.md) — `net.xalitoria.redeem:api` (`0.7.3`, `MPL-2.0`)
- [Troubleshooting](wiki/Troubleshooting.md) — common fixes and diagnostics

## Features

- **Flexible rewards:** grant custom items, console/player commands, or bundles from reusable voucher definitions.
- **Condition gates:** require permissions, worlds, playtime, placeholders, or inventory space before redeeming.
- **Safe overflow storage:** unclaimed items and rewards wait in `/redeem` instead of dropping on the ground.
- **XaliMenu integration:** ships ready-to-use claim menus and item sources.

## Requirements

- **Server:** Paper or Folia `26.2+` on **Java 25**.
- **Optional integrations:** PlaceholderAPI, XaliMenu.

## Public API

Add `net.xalitoria.redeem:api:0.7.3` as `compileOnly` (never shade it). See [Public API](wiki/Public-API.md).

## Building

From the workspace root (see [`../README.md`](../README.md)):

```console
user $ scripts/xali build redeem --jar
```

The plugin jar is written to `build/libs/redeem/`.

## License

Copyright (C) 2026 Xalitoria. Licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`), see [`LICENSE`](LICENSE). The `api` module is licensed under the **Mozilla Public License Version 2.0** (`MPL-2.0`), see [`api/LICENSE`](api/LICENSE).
