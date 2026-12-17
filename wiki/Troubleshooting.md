# Troubleshooting

Quick answers and fixes for common XaliRedeem problems on Paper and Folia.

> [!TIP]
> Turn on extra troubleshooting logs live with `/redeem admin debug` (or set `debug: true` in `plugins/XaliRedeem/config.yml`) to trace database connections, voucher loading, menu opening, and reward delivery.

## Inventory and Claiming

### Full Inventory Blocks Claiming or Drops Items

**Why this happens:** By default, pending rewards automatically count how many empty main-inventory slots they need using each item's stack limit. For example, 64 ender pearls need 4 slots, and armor or off-hand slots do not count. Static vouchers only check free slots when you add an `inventory-space` condition; otherwise extra items drop at the player's feet.

**How to fix it:**

1. Free up enough main-inventory slots and click the reward again (or run `/redeem all`).
2. Add an `inventory-space` condition matching the slots your `rewards.items` need:

   **File:** `plugins/XaliRedeem/vouchers/<name>.yml`
   ```yaml
   conditions:
     - type: inventory-space
       slots: 3
   ```

3. If you see `...could not be redeemed and was given back to you`, your inventory filled (or a condition changed) right before delivery started — your voucher was refunded automatically.

### Pending Reward Fails to Load or Loses Items

**Why this happens:** XaliRedeem checks size limits when **reading** stored pending rewards (not when saving them). A reward allows up to `64` item stacks, `256 KiB` serialized per item, `1 MiB` uncompressed **per gzip-compressed item**, and `16 MiB` total. Servers downgraded to an older Minecraft version also cannot decode newer item formats. A damaged or oversized pending row can even prevent `/redeem admin pending <player>` from listing cleanly.

**How to fix it:**

1. **Back up your database first** (copy `xaliredeem.db` or run `mysqldump`) before inspecting or removing any broken rows.
2. Keep every server sharing a database on the same Minecraft version, and avoid deeply nested shulkers, huge written books, or more than 64 stacks per pending reward.
3. Try `/redeem admin pending <player>` to see if healthy entries list cleanly. If a specific bad row blocks listing, check your console logs for the failing row ID, then remove it via the [Public API](Public-API) (`removePendingReward`) or directly in the `<prefix>pending` table after taking your backup.

## Menus and XaliMenu

### `/redeem` Opens the Chat List Instead of the GUI

**Why this happens:** `menu.enabled` is `false`, XaliMenu or PlaceholderAPI is missing, `menu.name` is not loaded in XaliMenu, or `menu.enabled` was turned on without reloading XaliMenu.

**How to fix it:**

1. Run `/plugins` and confirm both **[XaliMenu](https://wiki.xalitoria.com/xali-menu/)** (`0.8.0+`) and **PlaceholderAPI** are enabled.
2. Check `plugins/XaliRedeem/config.yml`:

   **File:** `plugins/XaliRedeem/config.yml`
   ```yaml
   menu:
     enabled: true
     name: xaliredeem:vouchers
     write-menu: true
   ```

3. Reload both plugins (or restart the server):

   ```text
   /redeem admin reload
   /xmenu reload
   ```

### Outdated Menu or Legacy `redeem.conf` Warning

**Why this happens:** XaliRedeem never overwrites an existing menu file, and older versions wrote `redeem.conf` into XaliMenu's folder instead of `plugins/XaliRedeem/menus/vouchers.conf`.

**How to fix it:**

- **Migrating from `redeem.conf`:**
  1. Back up `plugins/XaliMenu/menus/redeem.conf` if you customized it.
  2. Set `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`.
  3. Run `/redeem admin reload` and `/xmenu reload`, then test `/redeem` in-game to confirm the new menu opens cleanly.
  4. Delete the old `plugins/XaliMenu/menus/redeem.conf` once verified.
- **Resetting `vouchers.conf`:** Restore the latest default menu (your edited file is backed up as `vouchers.conf.bak`):

  ```text
  /redeem admin menus reset vouchers
  ```

## Vouchers and Config Files

### Voucher File Does Not Load

**Why this happens:** Console prints `Voucher not loaded, <file>.yml: ...` because XaliRedeem checks every voucher file strictly. Common causes:

- A misspelled or unknown key (remember `rewards` has no `sound` key).
- An invalid filename (only lowercase letters, numbers, `_`, and `-`, up to 64 characters) or a reserved name (`list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, `all`).
- A `type: placeholder` condition used without PlaceholderAPI installed.
- An invalid material name, an `amount` outside `1`–`2,304` (`36 inventory slots x 64`), `inventory-space.slots` outside `1`–`36`, or a bad duration format.

**How to fix it:** Fix the reported key or value in `plugins/XaliRedeem/vouchers/<name>.yml` (see [Vouchers and Conditions](Vouchers-and-Conditions)) and run:

```text
/redeem admin reload
```

## Database

### XaliRedeem Fails to Connect and Disables on Startup

**Why this happens:** MariaDB 11+ was set to `database.type: mysql`, or `database.table-prefix` uses invalid characters (only letters, numbers, and underscores are allowed). Your host, port, login details, SSL setting, firewall, or database user permissions may also be wrong.

**How to fix it:**

1. For MariaDB servers, always use `type: mariadb` in `plugins/XaliRedeem/config.yml`:

   **File:** `plugins/XaliRedeem/config.yml`
   ```yaml
   database:
     type: mariadb
   ```

2. Double-check your host, port, credentials, and SQL user permissions (`CREATE`, `ALTER`, `INDEX`, `SELECT`, `INSERT`, `UPDATE`, `DELETE`), then do a full server restart (`/redeem admin reload` does not reopen the database connection).

## Placeholders and Formatting

### Placeholders Show Literally, Stay Blank, or Lose Colors

**Why this happens:** PlaceholderAPI is missing, or an old pre-0.7 language file still uses numbered `{0}` placeholders. It can also happen if an offline lookup has not finished loading yet, or a custom menu used `{name}` instead of `%xredeem_name_{id}%`.

**How to fix it:**

- **Literal `%xredeem_...%`:** Make sure **PlaceholderAPI** is enabled and `xredeem` appears in `/papi list`.
- **Literal `{0}` or `{1}`:** Rename your old `plugins/XaliRedeem/language/en-us.yml` and run `/redeem admin reload` to generate fresh named placeholders. See [Placeholders](Placeholders#language-file-placeholders).
- **Blank values on login or offline:** Database-backed placeholders load in the background and return empty until ready; later lookups return cached values (refreshed every 30 seconds offline). `%xredeem_pending%` and `pending:<id>` work for online players only.
- **Missing colors in custom XaliMenu menus:** XaliMenu strips color codes from catalog fields like `{name}`. Use PlaceholderAPI tags instead:

  **File:** `plugins/XaliRedeem/menus/vouchers.conf` *(snippet)*
  ```hocon
  name = "%xredeem_name_{id}%"
  lore = [
    "%xredeem_description_{id}_1%",
    "%xredeem_status_{id}%"
  ]
  ```
