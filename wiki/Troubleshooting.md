# Troubleshooting

Enable verbose logging with `/redeem admin debug` (or `debug: true` in `plugins/XaliRedeem/config.yml`) to trace database connections, voucher loading, menu opening, and reward delivery.

## Full Inventory Blocks Claiming or Drops Items

**Problem**: Claiming fails with `You need X free inventory slots...`, or a static voucher drops items on the ground.

**Cause**:
- Pending rewards default to `requiredSlots = -1`, requiring one empty main-inventory slot per stored stack (armor and off-hand slots do not count).
- Static vouchers only check inventory space when an `inventory-space` condition is configured; otherwise excess items drop at the player's feet.

**Fix**:
1. Clear enough main-inventory slots and click the reward again (or run `/redeem all`).
2. Add an `inventory-space` condition matching the stack count in `rewards.items`:

   **File:** `plugins/XaliRedeem/vouchers/<name>.yml`
   ```yaml
   conditions:
     - type: inventory-space
       slots: 3
   ```
3. If `...could not be redeemed and was given back to you` appears, the inventory filled (or a condition changed) between click and delivery; the voucher was refunded automatically.

## `/redeem` Opens Chat List Instead of GUI

**Problem**: `/redeem` prints vouchers in chat, or `/redeem menu` prints `The voucher menu is not turned on; use /redeem list.`

**Cause**: `menu.enabled` is `false`, XaliMenu (or PlaceholderAPI) is missing/disabled, `menu.name` is not loaded in XaliMenu, or `menu.enabled` was turned on live without reloading XaliMenu.

**Fix**:
1. Run `/plugins` and confirm both **XaliMenu** (0.8.0+) and **PlaceholderAPI** are enabled.
2. Verify `plugins/XaliRedeem/config.yml`:

   **File:** `plugins/XaliRedeem/config.yml`
   ```yaml
   menu:
     enabled: true
     name: xaliredeem:vouchers
     write-menu: true
   ```
3. Reload both plugins (or restart):
   ```text
   /redeem admin reload
   /xmenu reload
   ```

## Outdated Menu or Legacy `redeem.conf` Warning

**Problem**: Startup warns about `plugins/XaliMenu/menus/redeem.conf` (`layout and legend became matrix`), or the menu lacks newer features such as pending rewards.

**Cause**: XaliRedeem never overwrites an existing menu file, and older versions wrote `redeem.conf` in XaliMenu's folder instead of `plugins/XaliRedeem/menus/vouchers.conf`.

**Fix**:
- Migrate from `redeem.conf`: set `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`, delete `plugins/XaliMenu/menus/redeem.conf`, and run `/redeem admin reload` and `/xmenu reload`.
- Reset `vouchers.conf` to the latest shipped version (old file backed up as `vouchers.conf.bak`):
  ```text
  /redeem admin menus reset vouchers
  ```

## Voucher File Not Loading

**Problem**: Console prints `Voucher not loaded, <file>.yml: ...` on startup or reload.

**Cause**:
- Misspelled or unknown key (strict YAML parsing; check [Vouchers and Conditions](Vouchers-and-Conditions)—note there is no `sound` key in `rewards`).
- Invalid filename (must match `[a-z0-9_-]{1,64}`) or reserved ID (`list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, `all`).
- `type: placeholder` condition used while PlaceholderAPI is not enabled.
- Invalid Bukkit material, `amount` outside `1`–`2304`, `inventory-space.slots` outside `1`–`36`, or invalid duration syntax.

**Fix**: Correct the reported key in `plugins/XaliRedeem/vouchers/<name>.yml` and run `/redeem admin reload`.

## Database Connection or Schema Failure

**Problem**: XaliRedeem disables on startup with `Failed to connect to the database; disabling.`

**Cause**:
- `database.type: mysql` used against MariaDB 11 (MySQL Connector/J fails on MariaDB 11 metadata).
- Invalid `database.table-prefix` (allowed characters: `[A-Za-z0-9_]*`).
- Wrong host, port, credentials, SSL setting, firewall, or missing `CREATE`, `ALTER`, `INDEX`, `SELECT`, `INSERT`, `UPDATE`, `DELETE` privileges.

**Fix**:
1. For MariaDB, set `type: mariadb` in `plugins/XaliRedeem/config.yml`:
   ```yaml
   database:
     type: mariadb
   ```
2. Verify connection details and privileges, then perform a full server restart (`/redeem admin reload` does not reopen the database pool).

## Pending Reward Fails to Decode or Loses Items

**Problem**: Console logs `Failed to decode pending reward #<id>`, or a claimed reward delivers fewer items than expected.

**Cause**: Pending items use `ItemStack.serializeAsBytes()`. Decoding fails if an entry exceeds limits (`> 64` items, `> 256 KiB` per item, or `> 1 MiB` uncompressed GZIP payload) or if the server was downgraded to an older Minecraft version.

**Fix**: Keep servers sharing a database on the same Minecraft version, avoid deeply nested shulker/book NBT in pending rewards, and inspect or remove affected rows using `/redeem admin pending <player>` (or `XaliRedeemApi.removePendingReward`).

## Placeholders Show Literally, Stay Blank, or Lose Colors

**Problem**: Menu items display `%xredeem_...%` literally, messages print `{0}`, offline lookups return blank, or custom menus lose colors.

**Fix**:
- **Literal `%xredeem_...%`**: Confirm PlaceholderAPI is enabled and `xredeem` appears in `/papi list`.
- **Literal `{0}` / `{1}`**: Rename `plugins/XaliRedeem/language/en-us.yml` (legacy `0.6` format) and run `/redeem admin reload` to generate named `SafeFiller` placeholders. See [Placeholders](Placeholders#language-file-placeholders-safefiller).
- **Blank offline value**: The first offline lookup triggers an async DB read and returns `""` until complete; subsequent requests return the cached value (refreshed after 30 seconds). `%xredeem_pending%` and `pending:<id>` read the online cache only.
- **Missing colors in custom XaliMenu layouts**: XaliMenu strips colors from catalog fields like `{name}`. Use PlaceholderAPI tags instead:

  **File:** `plugins/XaliRedeem/menus/vouchers.conf` (snippet)
  ```hocon
  name = "%xredeem_name_{id}%"
  lore = [
    "%xredeem_description_{id}_1%",
    "%xredeem_status_{id}%"
  ]
  ```
