# Configuration

XaliRedeem keeps its config, language files, voucher definitions, default menu, and SQLite database inside `plugins/XaliRedeem/`.

## Directory Layout

| Path | Purpose |
|---|---|
| `plugins/XaliRedeem/config.yml` | Core, menu, chat list paging, and database settings. |
| `plugins/XaliRedeem/language/<language>.yml` | All player and admin messages plus duration words (default: `en-us.yml`). |
| `plugins/XaliRedeem/vouchers/<name>.yml` | One YAML file per static voucher. Creates `example.yml` on first startup when `vouchers/` does not exist yet. |
| `plugins/XaliRedeem/menus/vouchers.conf` | Default XaliMenu layout (`xaliredeem:vouchers`), written when missing if `menu.write-menu: true`. |
| `plugins/XaliRedeem/xaliredeem.db` | Local SQLite database (used when `database.type: sqlite`). |

> [!NOTE]
> `config.yml` and `language/<language>.yml` are only created when missing and are never overwritten afterward. Your comments stay safe, unknown keys are ignored, and new keys use their defaults automatically. To generate a fresh default file, rename the old one and run `/redeem admin reload`.

> [!WARNING]
> Voucher files in `vouchers/*.yml` use strict checking. A misspelled or unknown key skips that single file with a console error while all valid vouchers keep loading.

## `config.yml` Reference

### General, Menu, and Pagination

| Key | Type | Default | Description |
|---|---|---|---|
| `debug` | Boolean | `false` | Turns on extra troubleshooting logs in console. Can also be toggled with `/redeem admin debug` until the next reload. |
| `language` | Text | `en-us` | Filename (without `.yml`) loaded from `plugins/XaliRedeem/language/`. Also sets the locale for number formatting. |
| `menu.enabled` | Boolean | `true` | Opens XaliMenu on `/redeem`. When `false` or XaliMenu is absent, `/redeem` prints a clickable chat list. Enabling this live may require `/xmenu reload`. |
| `menu.name` | Text | `xaliredeem:vouchers` | Menu opened by `/redeem` and `/redeem admin open`. Accepts `xaliredeem:vouchers` or a custom menu name from `plugins/XaliMenu/menus/`. |
| `menu.write-menu` | Boolean | `true` | Writes `plugins/XaliRedeem/menus/vouchers.conf` if missing on startup or reload. Never overwrites an existing file. |
| `per-page` | Number | `8` | Entries shown per page in `/redeem list` (minimum `1`). |

### Database

| Key | Type | Default | Description |
|---|---|---|---|
| `database.type` | Text | `sqlite` | Database backend: `sqlite`, `mariadb`, `mysql`, or `postgresql` (`postgres`). Use `mariadb` for MariaDB servers. |
| `database.table-prefix` | Text | `xaliredeem_` | Prefix for database table names (letters, digits, and underscores only). Restart the server to apply changes. |
| `database.sqlite.filename` | Text | `xaliredeem.db` | SQLite file path inside `plugins/XaliRedeem/`. |
| `database.remote.host` | Text | `localhost` | Remote database host address. |
| `database.remote.port` | Number | `3306` | Remote database port (`3306` for MariaDB/MySQL, `5432` for PostgreSQL). |
| `database.remote.database` | Text | `xaliredeem` | Target database name. |
| `database.remote.username` | Text | `root` | Database username (`root` for MariaDB/MySQL, `postgres` for PostgreSQL). |
| `database.remote.password` | Text | `""` | Database password. |
| `database.remote.use-ssl` | Boolean | `false` | Enables TLS/SSL encryption for database connections. |
| `database.remote.pool-size` | Number | `10` | Maximum pooled database connections open at once. |

## Copy-Paste Database Setups

> [!WARNING]
> Restart your server after editing anything under `database:`. `/redeem admin reload` does not reopen the database connection.

### Single Server (SQLite)

**File:** `plugins/XaliRedeem/config.yml`
```yaml
# Print extra troubleshooting details to console
debug: false
# Loads plugins/XaliRedeem/language/en-us.yml
language: en-us

menu:
  # Open the XaliMenu GUI on /redeem (falls back to chat list if XaliMenu is absent)
  enabled: true
  name: xaliredeem:vouchers
  write-menu: true

# Entries per page in /redeem list
per-page: 8

database:
  type: sqlite
  table-prefix: xaliredeem_
  sqlite:
    filename: xaliredeem.db
```

### Multi-Server Network (Shared MariaDB)

Copy the same `database:` block onto every server that shares vouchers and pending rewards, then restart each server:

**File:** `plugins/XaliRedeem/config.yml`
```yaml
debug: false
language: en-us

menu:
  enabled: true
  name: xaliredeem:vouchers
  write-menu: true

per-page: 8

database:
  # Always use "mariadb" for MariaDB, or "mysql" for MySQL
  type: mariadb
  table-prefix: xaliredeem_
  remote:
    host: db.internal
    port: 3306
    database: xaliredeem
    username: xaliredeem
    password: "replace-with-strong-password"
    use-ssl: false
    pool-size: 10
```

## Notifications and Join Behavior

XaliRedeem does not send automatic chat reminders when players join. When a player logs in, it quietly loads their vouchers and pending rewards into memory in the background (and clears them on quit). That keeps menus and placeholders fast and gameplay smooth.

Players get automatic reward notifications in these two cases:

- Staff or console gives them a voucher with `/redeem admin give` (`admin.received`).
- Another plugin stores a pending reward with player notifications enabled (`redeem.pending-received`).

> [!TIP]
> Want to remind players about unclaimed rewards after they log in? Add `%xredeem_total%` or `%xredeem_pending%` from [Placeholders](Placeholders) to a **delayed** join message (for example, 1–2 seconds after join) or a refreshing scoreboard/bossbar. An instant on-join line may show blank while the player's database rows finish loading.

## Language Files

All messages live in `plugins/XaliRedeem/language/<language>.yml` (default `en-us.yml`). You can use legacy `&` colors, hex colors, CMI gradients, and MiniMessage tags.

### Language Sections

| Section | What It Controls |
|---|---|
| `commands` | General command errors, `/redeem help` text, reload notices, and `/redeem admin debug` replies. |
| `redeem` | Claim success messages, missing voucher/limit/cooldown errors, refund notices, and pending-reward messages. |
| `status` | Short status labels shown in menus, `/redeem list`, and `%xredeem_status_<id>%` (`ready`, `not-held`, `limit-reached`, `cooling`, `blocked`). Avoid `%` signs here — PlaceholderAPI would try to parse them as placeholders (and XaliMenu strips them from catalog values). |
| `conditions` | Default failure text when a condition has no custom `message` (`inventory-space`, `permission` — shared by both `permission` and `permission-any`, `no-permission`, `world`, `playtime`, `placeholder`). |
| `list` | `/redeem list` header, empty message, row layout, and click hover label. |
| `admin` | Replies for `/redeem admin` subcommands (`give`, `take`, `balance`, `pending`, `reset`, `open`, `menus reset`). |
| `words` | Localized time words used by `{time\|duration}` (`day`, `days`, `hour`, `hours`, `minute`, `minutes`, `second`, `seconds`, `separator`). |

### Customizing Messages and Time Words

Comments right above each key in `en-us.yml` list the exact placeholders it accepts:

**File:** `plugins/XaliRedeem/language/en-us.yml`
```yaml
redeem:
  # Placeholders: {voucher}
  redeemed: "&aYou redeemed {voucher}&a!"
  # Placeholders: {slots}, {reward}
  pending-need-space: "&cClear {slots|number} inventory {slots|plural:slot,slots} to claim {reward}&c."

status:
  ready: "&aClick to redeem"
  # Placeholders: {time}
  cooling: "&cAvailable in {time|duration}"

words:
  day: day
  days: days
  hour: hour
  hours: hours
  minute: minute
  minutes: minutes
  second: second
  seconds: seconds
  separator: " "
```

> [!WARNING]
> Versions before `0.7` used numbered placeholders (`{0}`, `{1}`). XaliRedeem now uses named placeholders like `{voucher}`, `{time|duration}`, and `{slots|plural:slot,slots}`. If you see `{0}` in chat, rename your old language file and run `/redeem admin reload` to generate a fresh one. See [Placeholders](Placeholders#language-file-placeholders).

## Reloading

Run `/redeem admin reload` (requires `xaliredeem.admin`) to reload `config.yml`, `language/<language>.yml`, all `vouchers/*.yml` files, and re-check XaliMenu integration. If `config.yml` or your language file has a syntax error, your running settings stay active while the error is printed.
