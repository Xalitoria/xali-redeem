# Installation

XaliRedeem is a single Paper/Folia plugin jar. You do not need a Velocity or proxy plugin — multiple servers share vouchers and pending rewards by pointing at the same MariaDB or MySQL database. *(When a player gets a reward on another server, reopening `/redeem` pulls the latest rows from the database; the menu's 5-second auto-refresh only redraws cached memory to update timers.)*

## Requirements

| Requirement | Version / Status | What It Does |
|---|---|---|
| [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) | `26.2+` (`26.3` recommended) | Server platform (Folia-safe). |
| Java | Java `25` | Required at runtime. |
| [XaliMenu](https://wiki.xalitoria.com/xali-menu/) | Optional (`0.8.0+`; `0.10.0+` for web editor) | Powers the `xaliredeem:vouchers` GUI when `menu.enabled: true`. Requires PlaceholderAPI. |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Adds `%xredeem_...%` placeholders (needed for the default menu), `placeholder` conditions, and placeholders inside rewards. |

> [!NOTE]
> XaliMenu and PlaceholderAPI are completely optional. If XaliMenu is not installed or `menu.enabled` is `false`, `/redeem` switches to a clickable chat list instead.

## Installing the Plugin

1. Download `xali-redeem-<version>-paper.jar` from [GitHub Releases](https://github.com/Xalitoria/xali-redeem/releases) or build it from source below.
2. Put the jar into your server's `plugins/` folder.
3. For the GUI menu, also put **XaliMenu** and **PlaceholderAPI** into `plugins/`.
4. Start the server. First startup creates:
   - `plugins/XaliRedeem/config.yml` — plugin and database settings
   - `plugins/XaliRedeem/language/en-us.yml` — chat and menu messages
   - `plugins/XaliRedeem/vouchers/example.yml` — starter voucher example
   - `plugins/XaliRedeem/xaliredeem.db` — default SQLite database
   - `plugins/XaliRedeem/menus/vouchers.conf` — default XaliMenu layout (when XaliMenu is installed and `menu.write-menu: true`)

> [!TIP]
> Paper automatically downloads required runtime libraries and database drivers on startup. Make sure your server has internet access the first time you install or update XaliRedeem.

## Database Setup

XaliRedeem creates and upgrades two tables automatically on startup using `database.table-prefix` (default `xaliredeem_`):

- `<prefix>holding` — Static voucher balances, lifetime claim counts, and cooldown timestamps.
- `<prefix>pending` — Dynamic pending rewards created by other plugins.

> [!NOTE]
> Changing `database.type`, connection settings, or `database.table-prefix` requires a full server restart. `/redeem admin reload` does not reconnect to a new database.

### SQLite (Single Server)

SQLite is the default and needs no external database server. Everything saves to `plugins/XaliRedeem/xaliredeem.db`:

**File:** `plugins/XaliRedeem/config.yml`
```yaml
database:
  # Local file database (best for single servers)
  type: sqlite
  # Prefix added to every table name
  table-prefix: xaliredeem_
  sqlite:
    # Stored inside plugins/XaliRedeem/
    filename: xaliredeem.db
```

### MariaDB / MySQL (Multi-Server)

Use MariaDB or MySQL when multiple servers share vouchers or pending rewards.

1. Create an empty database and a dedicated user (restrict the host to your private subnet or server IP — such as `'10.0.0.%'` — instead of `'%'` so the user cannot log in from anywhere on the internet):

   ```sql
   CREATE DATABASE xaliredeem CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'xaliredeem'@'10.0.0.%' IDENTIFIED BY 'replace-with-strong-password';
   GRANT CREATE, ALTER, INDEX, SELECT, INSERT, UPDATE, DELETE ON xaliredeem.* TO 'xaliredeem'@'10.0.0.%';
   FLUSH PRIVILEGES;
   ```

2. Add the matching `database` section to `config.yml` on each server, using your shared private DB hostname or LAN IP (`127.0.0.1` only works when all servers run on the exact same machine):

   **File:** `plugins/XaliRedeem/config.yml`
   ```yaml
   database:
     # Always use "mariadb" for MariaDB (especially MariaDB 11+), or "mysql" for MySQL
     type: mariadb
     table-prefix: xaliredeem_
     remote:
       host: db.internal
       port: 3306
       database: xaliredeem
       username: xaliredeem
       password: "replace-with-strong-password"
       # Enable TLS encryption if your database requires it
       use-ssl: false
       pool-size: 10
   ```

3. Restart each server so XaliRedeem connects to the shared database.

> [!WARNING]
> Always set `database.type: mariadb` when connecting to MariaDB (especially MariaDB 11+). Using `mysql` with MariaDB 11 causes startup errors.

## Building from Source

XaliRedeem has two Gradle subprojects in [settings.gradle.kts](https://github.com/Xalitoria/xali-redeem/blob/main/settings.gradle.kts):

| Gradle Path | Maven Coordinates | Purpose |
|---|---|---|
| `:api` | `net.xalitoria.redeem:api` | Public Java/Bukkit API (**MPL-2.0**: `XaliRedeemApi`, `PendingReward`, `StoredReward`), bundled in the Paper jar. |
| `:paper` | — *(not published)* | Paper/Folia plugin (`xali-redeem-<version>-paper.jar`). |

Build the plugin jar with Java `25`:

```bash
git clone https://github.com/Xalitoria/xali-redeem.git
cd xali-redeem
./gradlew :paper:shadowJar
```

Copy `build/libs/xali-redeem-<version>-paper.jar` into `plugins/`.

Run the test suite:

```bash
./gradlew test
```

## Removal

1. Stop the server and delete `xali-redeem-<version>-paper.jar` from `plugins/`.
2. Optionally remove `plugins/XaliRedeem/` and drop the `<prefix>holding` and `<prefix>pending` database tables.
3. Delete or edit any custom menus in `plugins/XaliMenu/menus/` that reference `xaliredeem:vouchers`, `xaliredeem:redeem`, or `xaliredeem:pending/<id>` so XaliMenu does not log warnings about missing extensions.

## Next Steps

- Adjust settings and messages in [Configuration](Configuration).
- Create vouchers and conditions in [Vouchers and Conditions](Vouchers-and-Conditions).
- Customize your GUI and overflow inbox in [Menus and Overflow](Menus-and-Overflow).
