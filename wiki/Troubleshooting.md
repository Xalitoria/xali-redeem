# Troubleshooting

Turn on verbose logging at any time with `/redeem admin debug` (or set `debug: true` in `config.yml`) to trace database connections, voucher loading, menu opening, and reward delivery.

## Full Inventory Blocks Claiming or Drops Items

**Symptom**: Clicking a voucher or pending reward fails with `You need X free inventory slots...`, or a static voucher drops items on the ground.

- **Cause (pending rewards)**: Dynamic pending rewards default to `requiredSlots = -1`, requiring one empty main-inventory storage slot per stored item stack (armor and off-hand slots do not count).
- **Cause (static vouchers)**: Static vouchers only enforce free space when an `inventory-space` condition is configured. Without it (or if `slots` is smaller than the number of item stacks granted), excess items drop naturally at the player's feet so nothing is lost.
- **Fix**:
  - Ask the player to clear enough storage slots and click the reward again (or run `/redeem all`).
  - For static vouchers that give items, always add an `inventory-space` condition matching the worst-case number of stacks in `rewards.items`.
  - If a voucher prints `...could not be redeemed and was given back to you`, the player's inventory filled up (or another condition changed) between the initial click and delivery; the voucher was automatically refunded.

## `/redeem` Opens Chat List Instead of the GUI Menu

**Symptom**: Running `/redeem` prints vouchers in chat, or `/redeem menu` prints `The voucher menu is not turned on; use /redeem list.`

- **Causes**:
  1. `menu.enabled` is `false` in `plugins/XaliRedeem/config.yml`.
  2. **XaliMenu** is not installed or failed to enable (remember XaliMenu requires **PlaceholderAPI**).
  3. `menu.name` points to a menu ID that is not loaded in XaliMenu.
  4. `menu.enabled` was switched from `false` to `true` while the server was already running without reloading XaliMenu.
- **Fix**:
  1. Confirm both XaliMenu (0.8.0+) and PlaceholderAPI are enabled in `/plugins`.
  2. Verify `menu.enabled: true` and `menu.name: xaliredeem:vouchers` in `plugins/XaliRedeem/config.yml`.
  3. Run `/redeem admin reload` followed by `/xmenu reload` (or restart the server).

## Outdated Menu or Broken `redeem.conf` Warning

**Symptom**: Startup logs a warning about `plugins/XaliMenu/menus/redeem.conf` (`layout and legend became matrix`) or the shipped menu does not show newer features such as pending rewards.

- **Cause**: XaliRedeem never overwrites an existing menu file, and older versions wrote `redeem.conf` into XaliMenu's folder instead of `plugins/XaliRedeem/menus/vouchers.conf`.
- **Fix**:
  - To switch from legacy `redeem.conf`: set `menu.name: xaliredeem:vouchers` in `config.yml`, delete `plugins/XaliMenu/menus/redeem.conf`, and run `/redeem admin reload` and `/xmenu reload`.
  - To restore the latest shipped `vouchers.conf` (keeping a backup of your edits as `vouchers.conf.bak`):
    ```console
    user $ /redeem admin menus reset vouchers
    ```

## Voucher File Not Loading

**Symptom**: Console prints `Voucher not loaded, <file>.yml: ...` during startup or `/redeem admin reload`.

- **Common causes**:
  - **Misspelled or unknown key**: Voucher files use strict YAML parsing. Check key names against [Vouchers and Conditions](Vouchers-and-Conditions) (for example, `max-redemptions`, `player-commands`, `inventory-space`).
  - **Invalid filename / reserved ID**: Filenames must match `[a-z0-9_-]{1,64}` (lowercase only, no spaces) and cannot be `list`, `menu`, `help`, `admin`, `give`, `take`, `reload`, or `all`.
  - **`placeholder` condition without PlaceholderAPI**: Vouchers using `type: placeholder` are rejected when PlaceholderAPI is not enabled.
  - **Invalid material or duration**: `rewards.items[].material` must be a valid Bukkit item material, `amount` must be `1`–`2304`, `inventory-space.slots` must be `1`–`36`, and durations must use finite non-negative syntax like `30s`, `5m`, `2h`, `1d`.
- **Fix**: Correct the reported field in `plugins/XaliRedeem/vouchers/<name>.yml` and run `/redeem admin reload`.

## Database Connection or Schema Errors

**Symptom**: XaliRedeem disables on startup with `Failed to connect to the database; disabling.`

- **MariaDB 11 with `type: mysql`**: Set `database.type: mariadb` instead of `mysql`. MySQL Connector/J fails on MariaDB 11 metadata queries.
- **Invalid `table-prefix`**: `database.table-prefix` only allows letters, digits, and underscores (`[A-Za-z0-9_]*`).
- **Credentials / firewall / SSL**: Confirm `host`, `port`, `database`, `username`, `password`, and `use-ssl` in `config.yml`, and verify the database user has `CREATE`, `ALTER`, `INDEX`, `SELECT`, `INSERT`, `UPDATE`, and `DELETE` privileges on the target schema.
- **Reloading database settings**: Database settings are only read at startup. Restart the server after changing anything under `database:`.

## Pending Reward Items Missing or Failing to Decode

**Symptom**: Console logs `Failed to decode pending reward #<id>` or a pending reward claims with fewer items than expected.

- **Cause**: Pending reward `ItemStack`s are serialized using Paper's `ItemStack.serializeAsBytes()`. Deserialization can fail if:
  - A stored item exceeds safety limits (`> 64` items per reward, `> 256 KiB` per serialized item, or `> 1 MiB` uncompressed GZIP payload).
  - The server was **downgraded** to an older Minecraft version that cannot read newer item data versions.
- **Fix**: Keep servers sharing a database on the same Minecraft version, avoid storing excessively nested shulker/book NBT payloads in pending rewards, and inspect or clear affected rows with `/redeem admin pending <player>` (or `XaliRedeemApi.removePendingReward`).

## Placeholders Show Literally or Stay Empty

**Symptom**: Menu items show `%xredeem_name_...%` literally, messages show `{0}` literally, or offline placeholders return blank.

- **Literal `%xredeem_...%`**: Ensure **PlaceholderAPI** is installed and enabled. Run `/papi list` and confirm `xredeem` is registered.
- **Literal `{0}` / `{1}` in chat**: Language files from XaliRedeem `0.6` or earlier used positional placeholders. Rename `plugins/XaliRedeem/language/en-us.yml` and run `/redeem admin reload` to generate the updated named-placeholder file.
- **Blank value for offline player**: The first placeholder lookup for an offline player triggers an asynchronous DB read and returns `""` until it completes. Subsequent requests return the cached value (refreshed after 30 seconds). Note that `%xredeem_pending%` and `pending:<id>` placeholders only read the online cache.
- **Stripped colors in a custom XaliMenu layout**: XaliMenu strips colors from catalog fields like `{name}`. Use `%xredeem_name_{id}%`, `%xredeem_description_{id}_1%`, and `%xredeem_status_{id}%` instead.
