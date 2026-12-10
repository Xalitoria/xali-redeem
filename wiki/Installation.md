# Installation

XaliRedeem is a single Paper/Folia plugin jar. No Velocity or proxy plugin is required; multi-server networks sync vouchers and pending rewards through a shared MariaDB or MySQL database.

## Requirements

| Requirement | Version / Status | Purpose |
|---|---|---|
| [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) | 26.2+ (26.3 recommended) | Runtime server platform (`api-version: 26.2`, `folia-supported: true`). |
| Java | Java 25 | Required at runtime. |
| [XaliMenu](https://wiki.xalitoria.com/xali-menu/) | Optional (0.8.0+; 0.10.0+ for web editor) | Provides the `xaliredeem:vouchers` GUI when `menu.enabled: true`. |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Provides `%xredeem_...%` placeholders (used by the shipped menu), `placeholder` conditions, and placeholders in rewards. |

> [!NOTE]
> XaliRedeem loads `POSTWORLD` and declares `PlaceholderAPI` and `XaliMenu` as optional dependencies (`load = BEFORE`). When `menu.enabled` is `false` or XaliMenu is absent, no XaliMenu classes are loaded.

## Installing the Plugin

1. Download `xali-redeem-<version>-paper.jar` from [Releases](https://github.com/Xalitoria/xali-redeem/releases) or build from source below.
2. Copy the jar into `plugins/`.
3. For the GUI menu, also install **XaliMenu** and **PlaceholderAPI** in `plugins/`.
4. Start the server. First start creates:
   - `plugins/XaliRedeem/config.yml`
   - `plugins/XaliRedeem/language/en-us.yml`
   - `plugins/XaliRedeem/vouchers/example.yml`
   - `plugins/XaliRedeem/xaliredeem.db` (default SQLite backend)
   - `plugins/XaliRedeem/menus/vouchers.conf` (when XaliMenu is installed and `menu.write-menu: true`)

> [!TIP]
> Paper's runtime library loader (`loader.json`) downloads `com.xalitoria.util:paper`, `com.xalitoria:database`, Exposed, and JDBC drivers on startup. Ensure the server has internet access on first start after installing or updating.

## Database Setup

XaliRedeem creates and migrates two tables automatically on startup using `database.table-prefix` (default `xaliredeem_`):

- `<prefix>holding` — Static voucher balances, lifetime redemption counts, and last-redeemed timestamps.
- `<prefix>pending` — Dynamic pending rewards.

### SQLite (Single Server)

SQLite is the default backend and stores data in `plugins/XaliRedeem/xaliredeem.db`. No external database server is needed.

**File:** `plugins/XaliRedeem/config.yml`
```yaml
database:
  type: sqlite
  table-prefix: xaliredeem_
  sqlite:
    filename: xaliredeem.db
```

### MariaDB or MySQL (Multi-Server)

Use MariaDB or MySQL when multiple servers share vouchers or pending rewards.

1. Create an empty database and a dedicated user:
   ```sql
   CREATE DATABASE xaliredeem CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'xaliredeem'@'%' IDENTIFIED BY 'change-me';
   GRANT CREATE, ALTER, INDEX, SELECT, INSERT, UPDATE, DELETE ON xaliredeem.* TO 'xaliredeem'@'%';
   FLUSH PRIVILEGES;
   ```
2. Configure the database block on each server:

   **File:** `plugins/XaliRedeem/config.yml`
   ```yaml
   database:
     type: mariadb # Use "mariadb" for MariaDB, or "mysql" for MySQL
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
3. Restart each server to open the new database pool.

> [!WARNING]
> Always set `database.type: mariadb` for MariaDB servers. MySQL Connector/J cannot read MariaDB 11 metadata and fails before schema creation.

> [!NOTE]
> Changing `database.type`, connection details, or `database.table-prefix` requires a full server restart. `/redeem admin reload` does not reopen the connection pool.

## Building from Source

XaliRedeem defines two Gradle subprojects in [build.gradle.kts](https://github.com/Xalitoria/xali-redeem/blob/main/build.gradle.kts):

| Gradle Path | Maven Coordinates | Purpose |
|---|---|---|
| `:api` | `net.xalitoria.redeem:api` | Public Java/Bukkit API (`XaliRedeemApi`, `PendingReward`, `StoredReward`), shaded into the Paper jar. |
| `:paper` | `mc.xalitoria.redeem.paper` | Paper/Folia plugin (`xali-redeem-<version>-paper.jar`). |

Build the plugin jar with Java 25:

```console
user $ git clone https://github.com/Xalitoria/xali-redeem.git
user $ cd xali-redeem
user $ ./gradlew :paper:shadowJar
```

Copy `paper/build/libs/xali-redeem-<version>-paper.jar` into `plugins/`.

Run the unit test suite (strict YAML parsing, condition checks, message templates, and SQLite concurrency tests):

```console
user $ ./gradlew test
```

## Removal

1. Stop the server and remove `xali-redeem-<version>-paper.jar` from `plugins/`.
2. Optionally remove `plugins/XaliRedeem/` and drop the `<prefix>holding` and `<prefix>pending` tables.
3. Remove or edit any custom menus in `plugins/XaliMenu/menus/` referencing `xaliredeem:vouchers`, `xaliredeem:redeem`, or `xaliredeem:pending/<id>` so XaliMenu does not log missing-extension errors.

## Next Steps

- Configure settings and language files in [Configuration](Configuration).
- Define vouchers and conditions in [Vouchers and Conditions](Vouchers-and-Conditions).
- Customize the GUI layout in [Menus and Overflow](Menus-and-Overflow).
