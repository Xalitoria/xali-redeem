# Configuration

XaliRedeem stores its configuration, language files, voucher definitions, shipped menu, and default SQLite database in `plugins/XaliRedeem/`.

## Directory Layout

| Path | Purpose |
|---|---|
| `plugins/XaliRedeem/config.yml` | Core, menu, pagination, and database settings. |
| `plugins/XaliRedeem/language/<language>.yml` | All player/admin messages and duration words (default: `en-us.yml`). |
| `plugins/XaliRedeem/vouchers/<name>.yml` | One YAML file per static voucher. Creates `example.yml` on first start when `vouchers/` is absent. |
| `plugins/XaliRedeem/menus/vouchers.conf` | Shipped XaliMenu layout (`xaliredeem:vouchers`), written when missing if `menu.write-menu: true`. |
| `plugins/XaliRedeem/xaliredeem.db` | Local SQLite database (used when `database.type: sqlite`). |

> [!NOTE]
> `config.yml` and `language/<language>.yml` are written only when missing and are never overwritten afterward. Comments stay intact, unknown keys are ignored, and new settings default automatically. Rename an existing file and run `/redeem admin reload` to generate a fresh default copy.

> [!WARNING]
> Voucher files in `vouchers/*.yml` use strict parsing. Misspelled or unknown keys cause that file to be skipped with a console error while all valid vouchers continue loading.

## `config.yml` Reference

### General, Menu, and Pagination

| Key | Type | Default | Description |
|---|---|---|---|
| `debug` | Boolean | `false` | Enables verbose debug logging. Can also be toggled live with `/redeem admin debug` until the next reload. |
| `language` | String | `en-us` | Base filename (without `.yml`) loaded from `plugins/XaliRedeem/language/`. Also selects the locale for `SafeFiller` number formatting. |
| `menu.enabled` | Boolean | `true` | Opens XaliMenu on `/redeem`. If `false` or XaliMenu is absent, `/redeem` lists entries in chat. Enabling this live may require `/xmenu reload`; disabling stops `/redeem` from opening the GUI immediately while XaliMenu keeps the registration until restart. |
| `menu.name` | String | `xaliredeem:vouchers` | Menu opened by `/redeem` and `/redeem admin open`. Accepts a namespaced ID (`xaliredeem:vouchers`) or a custom menu name in `plugins/XaliMenu/menus/`. Must be non-blank with no whitespace. |
| `menu.write-menu` | Boolean | `true` | Writes `plugins/XaliRedeem/menus/vouchers.conf` when missing on startup or reload. Never overwrites an existing file. |
| `per-page` | Integer | `8` | Entries per page in `/redeem list`. Minimum `1`. |

### Database

| Key | Type | Default | Description |
|---|---|---|---|
| `database.type` | String | `sqlite` | Driver: `sqlite`, `mariadb`, or `mysql` (case-insensitive). Use `mariadb` for MariaDB servers. |
| `database.table-prefix` | String | `xaliredeem_` | Table name prefix (`holding`, `pending`). Letters, digits, and underscores only (`[A-Za-z0-9_]*`). Requires restart on change. |
| `database.sqlite.filename` | String | `xaliredeem.db` | SQLite file inside `plugins/XaliRedeem/`. |
| `database.mysql.host` | String | `localhost` | MariaDB/MySQL host address. |
| `database.mysql.port` | Integer | `3306` | MariaDB/MySQL TCP port. |
| `database.mysql.database` | String | `xaliredeem` | Target database/schema name. |
| `database.mysql.username` | String | `root` | Database username. |
| `database.mysql.password` | String | `""` | Database password. |
| `database.mysql.use-ssl` | Boolean | `false` | Enables TLS/SSL (`sslMode=verify-full` for MariaDB; `useSSL=true` for MySQL). |
| `database.mysql.pool-size` | Integer | `10` | Maximum HikariCP connection pool size. |

## Copy-Paste Database Setups

### Single Server (SQLite)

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
  type: sqlite
  table-prefix: xaliredeem_
  sqlite:
    filename: xaliredeem.db
```

### Multi-Server Network (Shared MariaDB)

Use the same database block on every server sharing vouchers and pending rewards, then restart each server.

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
  type: mariadb
  table-prefix: xaliredeem_
  mysql:
    host: 10.0.0.15
    port: 3306
    database: xaliredeem
    username: xaliredeem
    password: "change-me"
    use-ssl: false
    pool-size: 10
```

> [!WARNING]
> Restart the server after editing any key under `database:`. `/redeem admin reload` does not reopen the database pool.

## Notifications and Join Behavior

XaliRedeem does not send automatic chat reminders when a player joins. On `PlayerJoinEvent`, it loads the player's static voucher holdings and unclaimed pending rewards into memory asynchronously (and clears them on `PlayerQuitEvent`) so menus and placeholders answer from memory without hitting the database on region threads.

Online players receive a chat notification only when:

- An admin or console grants a static voucher with `/redeem admin give` (`admin.received`).
- Another plugin stores a `PendingReward` with `notifyPlayer(true)` (the default; `redeem.pending-received`).

> [!TIP]
> To remind players on join, place `%xredeem_total%` or `%xredeem_pending%` from [Placeholders](Placeholders) into your join/welcome plugin.

## Language Files

All player and admin messages live in `plugins/XaliRedeem/language/<language>.yml` (default `en-us.yml`). Strings support legacy `&` codes, hex colors, CMI gradients, and MiniMessage tags.

### Sections

| Section | Contents |
|---|---|
| `commands` | General command replies (`no-permission`, `player-only`, `player-not-found`, `not-a-number`, `usage`, `menu-off`, `unexpected-error`), `/redeem help` (`help`, `admin-help`), reload status (`reload`, `reload-failed`, `voucher-error`), and `debug` toggle (`on`/`off`). |
| `redeem` | Claiming feedback (`unknown-voucher`, `not-held`, `limit-reached`, `cooling`, `busy`, `not-ready`, `redeemed`, `interrupted`, `pending-received`, `pending-not-found`, `pending-need-space`, `pending-none-ready`, `pending-claimed-all`). |
| `status` | Status lines for the GUI, `/redeem list`, and `%xredeem_status_<id>%` (`ready`, `not-held`, `limit-reached`, `cooling`, `blocked`). Avoid `%` characters here. |
| `conditions` | Default failure messages when a condition omits `message` (`inventory-space`, `permission`, `no-permission`, `world`, `playtime`, `placeholder`). |
| `list` | `/redeem list` templates (`header`, `empty`, `entry`, `click-to-redeem`). |
| `admin` | `/redeem admin` replies (`menus-reset`, `menus-current`, `menus-unknown`, `given`, `taken`, `none-to-take`, `received`, `balance-header`, `balance-entry`, `balance-empty`, `pending-header`, `pending-entry`, `pending-empty`, `reset`, `nothing-to-reset`, `opened`, `free-voucher`, `not-online`, `never`, `ago`). |
| `words` | Localized duration units for `{time\|duration}` (`day`, `days`, `hour`, `hours`, `minute`, `minutes`, `second`, `seconds`, `separator`). |

### Duration Words (`words`)

**File:** `plugins/XaliRedeem/language/en-us.yml`
```yaml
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
> Versions before `0.7` used positional placeholders (`{0}`, `{1}`). XaliRedeem now uses named `SafeFiller` placeholders (`{voucher}`, `{time|duration}`, `{slots|plural:slot,slots}`). Old positional placeholders render literally; update your language file or rename it and run `/redeem admin reload` to regenerate defaults. See [Placeholders](Placeholders#language-file-placeholders-safefiller).

## Reloading

Run `/redeem admin reload` (requires `xaliredeem.admin`) to reload `config.yml`, `language/<language>.yml`, all `vouchers/*.yml` files, and re-check `menu.write-menu` and XaliMenu integration. If `config.yml` or the language file fails to parse or validate, the previous configuration remains active and the error is reported.
