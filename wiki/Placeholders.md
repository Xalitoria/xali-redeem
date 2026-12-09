# Placeholders

XaliRedeem uses placeholders in three places:

1. **PlaceholderAPI expansion** (`%xredeem_...%`) for menus, scoreboards, chat plugins, and holograms.
2. **Voucher and pending reward fields** (`{player}`, `{uuid}`, `{voucher}`, `{name}`, plus PlaceholderAPI).
3. **Language file templates** (`SafeFiller` named placeholders with locale-aware formatters).

## PlaceholderAPI Expansion (`%xredeem_...%`)

When [PlaceholderAPI](https://wiki.placeholderapi.com/) is installed, XaliRedeem registers a persistent expansion with identifier **`xredeem`**.

All placeholders read strictly from memory—they never block a region or server thread with a database query.

### Summary Placeholders

| Placeholder | Returns | Notes |
|---|---|---|
| `%xredeem_total%` | Integer | Sum of all held static voucher amounts plus cached dynamic pending rewards. Returns `""` for an offline player until their first background load completes. |
| `%xredeem_pending%` | Integer | Cached count of unclaimed dynamic pending rewards for an online player (`0` if offline or not yet loaded). |
| `%xredeem_count%` | Integer | Count of static vouchers visible to the player (respecting each voucher's `show` mode) plus cached pending rewards. |

### Per-Voucher and Pending Reward Placeholders

Replace `<id>` with either a static voucher ID (e.g., `daily`) or a pending reward synthetic ID (`pending:<id>`, e.g., `pending:42`).

| Placeholder | Static Voucher (`<id>`) | Pending Reward (`pending:<id>`) |
|---|---|---|
| `%xredeem_name_<id>%` | Voucher display `name` (with colors). | Pending reward `title` (with colors). |
| `%xredeem_description_<id>_<line>%` | 1-based line from `description` (`""` if out of bounds). | 1-based line from `description` (`""` if out of bounds). |
| `%xredeem_amount_<id>%` | Held quantity (`0` for free vouchers). | Total item stack quantity across stored items (minimum `1`). |
| `%xredeem_redeemed_<id>%` | Total times the player redeemed this voucher. | `0` |
| `%xredeem_ready_<id>%` | `true` if currently redeemable, otherwise `false`. | `true` if required inventory slots are free, otherwise `false`. |
| `%xredeem_status_<id>%` | Colored status text (`status.ready`, `status.not-held`, `status.limit-reached`, `status.cooling`, or `status.blocked`). | Colored `status.ready` or `status.blocked` (when inventory slots are needed). |
| `%xredeem_cooldown_<id>%` | Remaining cooldown in whole seconds (rounded up), or `0`. | `0` |

If `<id>` does not match a loaded voucher or an online player's cached pending reward, these placeholders return `""`.

### Offline Player Behavior

Placeholders also work for offline players for static vouchers:

- The first request for an offline player triggers an asynchronous database load and returns `""` (`false` for `ready`) until the read finishes.
- Cached offline entries refresh in the background once they are **30 seconds** old while being requested, and are evicted by a periodic sweep every **5 minutes** after **10 minutes** of inactivity.
- Voucher `conditions` (permissions, world, playtime, placeholders) require an online player and are skipped for offline lookups—`count`, `ready`, `status`, and `cooldown` reflect holding balance, `max-redemptions`, and `cooldown` only.
- Dynamic pending rewards (`%xredeem_pending%` and `pending:<id>`) are cached only for online players and return `0` / `""` for offline players.

## Reward Placeholders

Inside static voucher `rewards` and dynamic `PendingReward` commands/messages, XaliRedeem replaces:

| Placeholder | Static Vouchers | Dynamic Pending Rewards |
|---|---|---|
| `{player}` | Player's username | Player's username |
| `{uuid}` | Player's UUID | Player's UUID |
| `{voucher}` | Voucher ID (filename) | *(not substituted)* |
| `{name}` | Voucher `name` | Pending reward `title` |
| `%...%` | Expanded via PlaceholderAPI (if installed) | Expanded via PlaceholderAPI (if installed) |

In `message` and `broadcast` lines, `{player}`, pending reward titles, and PlaceholderAPI results are passed through `verbatim()` to prevent formatting or click-action injection.

## Language File Placeholders (`SafeFiller`)

Every template in `plugins/XaliRedeem/language/<language>.yml` lists its supported placeholder names in a YAML comment directly above the key. Placeholders can be reordered, repeated, or omitted in translations.

### Supported Formatters

| Syntax | Input Type | Output |
|---|---|---|
| `{name}` | Any | Plain value (`toString()`). |
| `{name\|number}` | Number | Locale-formatted number (0 decimals for integers, up to 2 for decimals). |
| `{name\|number:<d>}` | Number | Locale-formatted number with up to `<d>` decimal places (`0`–`8`). |
| `{name\|duration}` | Seconds | Duration formatted with `words` in the language file (e.g., `1 hour 5 minutes`). |
| `{name\|duration:ms}` | Milliseconds | Same as `duration`, converting from milliseconds. |
| `{name\|plural:<one>,<other>}` | Number | `<one>` when the value equals `1`, otherwise `<other>`. |
| `{name\|date:<pattern>}` | Epoch ms or `Instant` | UTC formatted date in the language locale (default pattern `yyyy-MM-dd`). |
| `{name\|upper}` / `{name\|lower}` | Any | Case-converted using the language locale. |

### Paging Placeholders (`list.header`)

The `/redeem list` header (`list.header`) also receives page metadata for interactive chat buttons:

`{previous_page}`, `{current_page}`, `{next_page}`, `{last_page}`, `{per_page}`, `{elements}`, `{command}`

Example clickable next-page button in `language/en-us.yml`:

```yaml
list:
  header: "{#a0a>}&lXALI{#fff<}&f&lREDEEM &7> &dYour vouchers &7(page {current_page}/{last_page}) <click:run_command:'/{command} {next_page}'>&a[Next]</click>"
```

### Input Sanitization

`SafeFiller` automatically wraps player-supplied text (player names, command arguments, unknown IDs) in `verbatim()` so players cannot inject color codes or MiniMessage click actions. Admin-configured formatted fields (`{voucher}`, `{reward}`, `{status}`, `{reason}`, `{last}`) preserve their formatting.

> [!NOTE]
> Positional placeholders (`{0}`, `{1}`) from XaliRedeem `0.6` and earlier are no longer substituted. Use named placeholders instead.
