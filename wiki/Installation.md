# Installation

XaliRedeem ships as a single Paper/Folia plugin jar. There is no Velocity or proxy jar—multi-server networks share vouchers and pending rewards through a shared MariaDB or MySQL database.

## Requirements

| Requirement | Version / Status | Purpose |
|---|---|---|
| Paper or Folia | 26.2+ (26.3 recommended) | Runtime server platform (`api-version: 26.2`, `folia-supported: true`). |
| Java | Java 25 | Required at runtime. |
| XaliMenu | Optional (0.8.0+; 0.10.0+ for web editor) | Provides the `xaliredeem:vouchers` GUI when `menu.enabled: true`. |
| PlaceholderAPI | Optional | Provides `%xredeem_...%` placeholders (used by the shipped menu), `placeholder` voucher conditions, and placeholders in rewards. |

> [!NOTE]
> XaliRedeem loads `POSTWORLD` and declares `PlaceholderAPI` and `XaliMenu` as optional dependencies with `load = BEFORE`. Neither plugin's API is shaded into XaliRedeem: when `menu.enabled` is `false` or XaliMenu is absent, no XaliMenu classes are loaded.

## Installing the Plugin

1. Download `xali-redeem-<version>-paper.jar` from [Releases](https://github.com/Xalitoria/xali-redeem/releases) (or build it from source below).
2. Copy the jar into your server's `plugins/` directory.
3. If you want the GUI menu, install both **XaliMenu** and **PlaceholderAPI** in `plugins/` as well.
4. Start the server. On first start, XaliRedeem creates:
   - `plugins/XaliRedeem/config.yml`
   - `plugins/XaliRedeem/language/en-us.yml`
   - `plugins/XaliRedeem/vouchers/example.yml`
   - `plugins/XaliRedeem/xaliredeem.db` (with default SQLite settings)
   - `plugins/XaliRedeem/menus/vouchers.conf` (when XaliMenu is installed and `menu.write-menu: true`)

> [!TIP]
> XaliRedeem relies on Paper's runtime library loader (`loader.json`) to download `com.xalitoria.util:paper`, `com.xalitoria:database`, Exposed, and JDBC drivers on startup. Make sure the server has internet access on its first start after installing or updating.

## Database Setup

XaliRedeem creates and migrates two tables automatically on startup: `<prefix>holding` (static voucher balances, redemption counts, and last-redeemed timestamps) and `<prefix>pending` (dynamic pending rewards). The default prefix is `xaliredeem_`.

### SQLite (Default)

SQLite requires no external server and stores data in `plugins/XaliRedeem/xaliredeem.db`:

```yaml
database:
  type: sqlite
  table-prefix: xaliredeem_
  sqlite:
    filename: xaliredeem.db
```

Use SQLite for single-server setups. For networks where players can earn or claim vouchers across multiple servers, configure MariaDB or MySQL.

### MariaDB or MySQL (Multi-Server)

Create an empty database and dedicated user on your database server, update `plugins/XaliRedeem/config.yml`, and restart the server:

```yaml
database:
  type: mariadb # Use "mariadb" for MariaDB servers, or "mysql" for MySQL servers
  table-prefix: xaliredeem_
  mysql:
    host: 127.0.0.1
    port: 3306
    database: xaliredeem
    username: xaliredeem
    password: "change-me"
    use-ssl: false
    pool-size: 10
```

> [!WARNING]
> Always set `database.type: mariadb` for MariaDB servers. MySQL Connector/J cannot read MariaDB 11 metadata and fails before schema initialization.

> [!NOTE]
> Changing `database.type`, connection settings, or `database.table-prefix` requires a full server restart—`/redeem admin reload` does not reopen the connection pool.

## Building from Source

XaliRedeem consists of two Gradle subprojects defined in [build.gradle.kts](https://github.com/Xalitoria/xali-redeem/blob/main/build.gradle.kts):

| Gradle Path | Maven Coordinates | Purpose |
|---|---|---|
| `:api` | `net.xalitoria.redeem:api` | Public Java/Bukkit API (`XaliRedeemApi`, `PendingReward`, `StoredReward`), shaded into the Paper plugin jar. |
| `:paper` | `mc.xalitoria.redeem.paper` | Paper/Folia plugin (`xali-redeem-<version>-paper.jar`). |

Clone the repository and build with Java 25:

```console
user $ git clone https://github.com/Xalitoria/xali-redeem.git
user $ cd xali-redeem
user $ ./gradlew :paper:shadowJar
```

Copy `paper/build/libs/xali-redeem-<version>-paper.jar` into your server's `plugins/` folder.

To run the unit test suite (strict voucher file parsing, condition comparisons, message templates, and SQLite concurrency/race-condition tests):

```console
user $ ./gradlew test
```

## Removal

1. Stop the server and remove `xali-redeem-<version>-paper.jar` from `plugins/`.
2. Optionally delete `plugins/XaliRedeem/` and drop the `<prefix>holding` and `<prefix>pending` tables from your database.
3. If you added custom menus under `plugins/XaliMenu/menus/` that reference `xaliredeem:vouchers`, `xaliredeem:redeem`, or `xaliredeem:pending/<id>`, remove or edit those menus so XaliMenu does not log errors about missing extensions.

## Next Steps

- Review every setting in [Configuration](Configuration).
- Create vouchers and conditions in [Vouchers and Conditions](Vouchers-and-Conditions).
- Customize the GUI layout in [Menus and Overflow](Menus-and-Overflow).
