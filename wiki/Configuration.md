# Configuration

XaliRedeem keeps its configuration, language templates, voucher definitions, shipped menu, and default SQLite database inside `plugins/XaliRedeem/`.

## Directory Layout

| Path | Purpose |
|---|---|
| `plugins/XaliRedeem/config.yml` | Core plugin, menu, pagination, and database settings. |
| `plugins/XaliRedeem/language/<language>.yml` | All player and administrator messages plus duration unit words (default: `en-us.yml`). |
| `plugins/XaliRedeem/vouchers/<name>.yml` | One YAML file per static voucher. First start writes `example.yml` when `vouchers/` does not exist. |
| `plugins/XaliRedeem/menus/vouchers.conf` | Shipped XaliMenu layout (`xaliredeem:vouchers`), written when missing if `menu.write-menu: true`. |
| `plugins/XaliRedeem/xaliredeem.db` | SQLite database file (when `database.type: sqlite`). |

> [!NOTE]
> `config.yml` and `language/<language>.yml` are written with defaults only when missing and are **never overwritten after**. Your comments and formatting stay intact, unknown keys are ignored, and settings added in newer versions fall back to their defaults until you add them. To generate a fresh reference file, rename the existing file and run `/redeem admin reload`.

> [!WARNING]
> Unlike `config.yml`, voucher files in `vouchers/*.yml` are parsed in **strict mode**: misspelled or unknown keys cause that voucher to be skipped with an error in the console, while all other valid vouchers continue loading.

## `config.yml`

### Core, Menu, and Pagination Settings

| Key | Type | Default | Description |
|---|---|---|---|
| `debug` | Boolean | `false` | Enables verbose debug logging. Can also be toggled live with `/redeem admin debug` until the next reload. |
| `language` | String | `en-us` | Base filename (without `.yml`) loaded from `plugins/XaliRedeem/language/`. Also determines the locale used for number formatting (`SafeFiller`). |
| `menu.enabled` | Boolean | `true` | Uses XaliMenu for `/redeem`. If `false` or XaliMenu is not installed, `/redeem` lists vouchers and pending rewards in chat instead. Enabling this at runtime requires `/xmenu reload` if XaliMenu has not read the menu yet; disabling it stops `/redeem` from opening the menu while XaliMenu keeps its loaded registration until restart. |
| `menu.name` | String | `xaliredeem:vouchers` | Menu opened by `/redeem` and `/redeem admin open`. Accepts a namespaced ID (`xaliredeem:vouchers`) or the name of a custom menu in `plugins/XaliMenu/menus/`. Must be non-blank with no whitespace. |
| `menu.write-menu` | Boolean | `true` | Writes `plugins/XaliRedeem/menus/vouchers.conf` when missing on startup or reload. Never overwrites an existing file. |
| `per-page` | Integer | `8` | Entries per page in `/redeem list`. Must be at least `1`. |

### Database Settings

| Key | Type | Default | Description |
|---|---|---|---|
| `database.type` | String | `sqlite` | Backend driver: `sqlite`, `mariadb`, or `mysql` (case-insensitive). Use `mariadb` for MariaDB servers. |
| `database.table-prefix` | String | `xaliredeem_` | Prefix prepended to table names (`holding` and `pending`). Only letters, digits, and underscores (`[A-Za-z0-9_]*`). Requires a restart if changed. |
| `database.sqlite.filename` | String | `xaliredeem.db` | SQLite database file inside `plugins/XaliRedeem/`. |
| `database.mysql.host` | String | `localhost` | MariaDB/MySQL host address. |
| `database.mysql.port` | Integer | `3306` | MariaDB/MySQL TCP port. |
| `database.mysql.database` | String | `xaliredeem` | Target database/schema name. |
| `database.mysql.username` | String | `root` | Database username. |
| `database.mysql.password` | String | `""` | Database password. |
| `database.mysql.use-ssl` | Boolean | `false` | Enables TLS/SSL (`sslMode=verify-full` for MariaDB; `useSSL=true` for MySQL). |
| `database.mysql.pool-size` | Integer | `10` | Maximum HikariCP connection pool size. |

### Full Default `config.yml`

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
  mysql:
    host: localhost
    port: 3306
    database: xaliredeem
    username: root
    password: ""
    use-ssl: false
    pool-size: 10
```

## Notifications and Join Behavior

XaliRedeem does **not** send automated chat reminders when a player joins the server. On `PlayerJoinEvent`, XaliRedeem asynchronously loads the player's static voucher holdings and unclaimed pending rewards into memory (and evicts them on `PlayerQuitEvent`) so menus and placeholders respond immediately without hitting the database on region threads.

Online players are notified in chat when:

- An administrator or console grants a static voucher via `/redeem admin give` (uses `admin.received` in the language file).
- Another plugin stores a dynamic `PendingReward` with `notifyPlayer(true)` (the default; uses `redeem.pending-received` in the language file).

> [!TIP]
> If you want a join reminder on your server, use `%xredeem_total%` or `%xredeem_pending%` from [Placeholders](Placeholders) inside your join/welcome plugin (such as XaliChat or a custom join command).

## Language Files (`language/<language>.yml`)

Every player-facing and administrator-facing string lives in `plugins/XaliRedeem/language/<language>.yml` (default `en-us.yml`). Messages support legacy `&` codes, hex colors, CMI gradients, and MiniMessage tags.

### Top-Level Sections

| Section | Purpose |
|---|---|
| `commands` | General command errors (`no-permission`, `player-only`, `player-not-found`, `not-a-number`, `usage`, `menu-off`, `unexpected-error`), `/redeem help` (`help`, `admin-help`), reload feedback (`reload`, `reload-failed`, `voucher-error`), and `debug` toggle (`on`/`off`). |
| `redeem` | Voucher redemption and pending-reward claim messages (`unknown-voucher`, `not-held`, `limit-reached`, `cooling`, `busy`, `not-ready`, `redeemed`, `interrupted`, `pending-received`, `pending-not-found`, `pending-need-space`, `pending-none-ready`, `pending-claimed-all`). |
| `status` | Status lines shown in the XaliMenu GUI, `/redeem list`, and `%xredeem_status_<id>%` (`ready`, `not-held`, `limit-reached`, `cooling`, `blocked`). Avoid `%` characters in these values. |
| `conditions` | Default failure messages when a voucher condition does not specify its own `message` (`inventory-space`, `permission`, `no-permission`, `world`, `playtime`, `placeholder`). |
| `list` | Chat `/redeem list` templates (`header`, `empty`, `entry`, `click-to-redeem`). |
| `admin` | Feedback for `/redeem admin` subcommands (`menus-reset`, `menus-current`, `menus-unknown`, `given`, `taken`, `none-to-take`, `received`, `balance-header`, `balance-entry`, `balance-empty`, `pending-header`, `pending-entry`, `pending-empty`, `reset`, `nothing-to-reset`, `opened`, `free-voucher`, `not-online`, `never`, `ago`). |
| `words` | Localized duration words used by `{time\|duration}` (`day`, `days`, `hour`, `hours`, `minute`, `minutes`, `second`, `seconds`, `separator`). |

### Duration Words (`words`)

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
> Versions prior to `0.7` used positional placeholders (`{0}`, `{1}`). XaliRedeem now uses named `SafeFiller` placeholders (`{voucher}`, `{time|duration}`, `{slots|plural:slot,slots}`). Old positional placeholders render literally—update your language file or rename it and run `/redeem admin reload` to regenerate defaults. See [Placeholders](Placeholders#language-file-placeholders-safefiller) for full formatting rules.

## Reloading

Run `/redeem admin reload` (requires `xaliredeem.admin`) to reload `config.yml`, `language/<language>.yml`, all files in `vouchers/`, and re-check `menu.write-menu` / XaliMenu integration. If `config.yml` or the language file fails to parse or validate, XaliRedeem keeps the previous configuration active and reports the reason.
