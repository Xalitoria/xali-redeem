# Placeholders

XaliRedeem uses placeholders in three contexts:

1. **PlaceholderAPI expansion (`%xredeem_...%`)** — Scoreboards, menus, chat, join messages, and holograms.
2. **Reward fields** — `{player}`, `{uuid}`, `{voucher}`, `{name}`, plus PlaceholderAPI tags.
3. **Language files (`SafeFiller`)** — Named placeholders with locale-aware formatters.

## PlaceholderAPI Expansion (`%xredeem_...%`)

When [PlaceholderAPI](https://wiki.placeholderapi.com/) is installed, XaliRedeem registers a persistent expansion under identifier **`xredeem`**. All placeholders read from memory and never execute blocking database queries on server or region threads.

### Summary Placeholders

| Placeholder | Returns | Notes |
|---|---|---|
| `%xredeem_total%` | Integer | Sum of held static voucher balances plus cached pending rewards. Returns `""` offline until the first background load completes. |
| `%xredeem_pending%` | Integer | Cached count of unclaimed pending rewards for an online player (`0` if offline or not yet loaded). |
| `%xredeem_count%` | Integer | Count of static vouchers visible to the player (respecting `show`) plus cached pending rewards. |

### Per-Entry Placeholders

Replace `<id>` with a static voucher ID (`daily`) or a pending reward ID (`pending:42`). Unknown or uncached IDs return `""`.

| Placeholder | Static Voucher (`<id>`) | Pending Reward (`pending:<id>`) |
|---|---|---|
| `%xredeem_name_<id>%` | Display `name` (with colors). | Pending `title` (with colors). |
| `%xredeem_description_<id>_<line>%` | 1-based line from `description` (`""` if out of bounds). | 1-based line from `description` (`""` if out of bounds). |
| `%xredeem_amount_<id>%` | Held balance (`0` for free vouchers). | Total stored item quantity (minimum `1`). |
| `%xredeem_redeemed_<id>%` | Lifetime redemption count. | `0` |
| `%xredeem_ready_<id>%` | `true` if claimable now, else `false`. | `true` if required slots are free, else `false`. |
| `%xredeem_status_<id>%` | Colored status (`status.ready`, `status.not-held`, `status.limit-reached`, `status.cooling`, `status.blocked`). | Colored `status.ready` or `status.blocked`. |
| `%xredeem_cooldown_<id>%` | Remaining cooldown in whole seconds (rounded up), or `0`. | `0` |

### Usage Examples

#### Scoreboard

```yaml
lines:
  - "&7Rewards: &e%xredeem_total% &7(&d%xredeem_pending% overflow&7)"
  - "&7Daily: %xredeem_status_daily%"
```

Sample output (player holds 2 static vouchers, 1 pending overflow item, and `daily` is ready):

```text
Rewards: 3 (1 overflow)
Daily: Ready to redeem
```

#### XaliMenu Hub Item

**File:** `plugins/XaliMenu/menus/hub.conf` (snippet)
```hocon
items {
  rewards {
    material = "chest"
    slot = 13
    name = "&6&lMy Rewards"
    lore = [
      "&7Total unclaimed: &e%xredeem_total%",
      "&7Overflow inbox: &d%xredeem_pending%",
      "&7Visible items: &f%xredeem_count%",
      "",
      "&7Daily Gift: %xredeem_status_daily%",
      "&eClick to open /redeem"
    ]
    click.any.actions = [{ type = "player_command", command = "redeem" }]
  }
}
```

Sample item tooltip:

```text
My Rewards
Total unclaimed: 3
Overflow inbox: 1
Visible items: 2

Daily Gift: Ready to redeem
Click to open /redeem
```

#### Chat or Join MOTD

Because XaliRedeem has no built-in join reminder, use `%xredeem_total%` in your join or chat plugin:

```yaml
join-message:
  - "&7Welcome back, &e{player}&7. You have &d%xredeem_total% &7unclaimed rewards in &f/redeem&7."
```

Sample output:

```text
Welcome back, Steve. You have 3 unclaimed rewards in /redeem.
```

### Offline Player Behavior

Static voucher placeholders also support offline lookups:

- The first lookup starts an async database load and returns `""` (`false` for `ready`) until it completes.
- Cached offline entries refresh in the background once **30 seconds** old while requested, and a sweep every **5 minutes** evicts entries inactive for **10 minutes**.
- Voucher `conditions` require an online player and are skipped offline; `count`, `ready`, `status`, and `cooldown` reflect balance, `max-redemptions`, and `cooldown` only.
- Dynamic pending rewards (`%xredeem_pending%` and `pending:<id>`) use the online cache only and return `0` or `""` offline.

## Reward Placeholders

Substituted inside static voucher `rewards:` and dynamic `PendingReward` commands and messages:

| Placeholder | Static Vouchers | Dynamic Pending Rewards |
|---|---|---|
| `{player}` | Player username | Player username |
| `{uuid}` | Player UUID | Player UUID |
| `{voucher}` | Voucher ID (filename) | *(not substituted)* |
| `{name}` | Voucher `name` | Pending reward `title` |
| `%...%` | PlaceholderAPI (if installed) | PlaceholderAPI (if installed) |

In `message` and `broadcast`, `{player}`, pending titles, and PlaceholderAPI results pass through `verbatim()` to prevent formatting or click-action injection.

## Language File Placeholders (SafeFiller)

Each template in `plugins/XaliRedeem/language/<language>.yml` lists its supported placeholder names in the YAML comment directly above the key. Placeholders may be reordered, repeated, or omitted. See [Configuration](Configuration#language-files).

### Formatters

| Syntax | Input Type | Output |
|---|---|---|
| `{name}` | Any | Plain value (`toString()`). |
| `{name\|number}` | Number | Locale-formatted number (0 decimals for integers, up to 2 for decimals). |
| `{name\|number:<d>}` | Number | Locale-formatted number with up to `<d>` decimals (`0`–`8`). |
| `{name\|duration}` | Seconds | Duration using `words` from the language file (e.g., `1 hour 5 minutes`). |
| `{name\|duration:ms}` | Milliseconds | Same as `duration`, converting from milliseconds. |
| `{name\|plural:<one>,<other>}` | Number | `<one>` when value equals `1`, otherwise `<other>`. |
| `{name\|date:<pattern>}` | Epoch ms or `Instant` | UTC date in the language locale (default `yyyy-MM-dd`). |
| `{name\|upper}` / `{name\|lower}` | Any | Case-converted in the language locale. |

### Paging Placeholders (`list.header`)

`/redeem list` passes page metadata to `list.header`:

`{previous_page}`, `{current_page}`, `{next_page}`, `{last_page}`, `{per_page}`, `{elements}`, `{command}`

**File:** `plugins/XaliRedeem/language/en-us.yml` (snippet)
```yaml
list:
  header: "{#a0a>}&lXALI{#fff<}&f&lREDEEM &7> &dYour vouchers &7(page {current_page}/{last_page}) <click:run_command:'/{command} {next_page}'>&a[Next]</click>"
```

### Input Sanitization

`SafeFiller` wraps player-supplied text (usernames, typed arguments, unknown IDs) in `verbatim()` to prevent color or click injection. Admin-configured formatted fields (`{voucher}`, `{reward}`, `{status}`, `{reason}`, `{last}`) preserve their styling.

> [!NOTE]
> Positional placeholders (`{0}`, `{1}`) from XaliRedeem `0.6` and earlier are no longer substituted.
