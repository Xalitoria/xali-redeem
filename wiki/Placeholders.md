# Placeholders

XaliRedeem supports placeholders in three places:

1. **PlaceholderAPI (`%xredeem_...%`)** — scoreboards, menus, chat, join messages, and holograms.
2. **Reward fields** — `{player}`, `{uuid}`, `{voucher}`, `{name}`, plus PlaceholderAPI tags.
3. **Language files** — named placeholders with number, plural, date, and duration formatters.

## PlaceholderAPI Expansion (`%xredeem_...%`)

When [PlaceholderAPI](https://wiki.placeholderapi.com/) is installed, XaliRedeem registers under the **`xredeem`** prefix (staying loaded across `/papi reload`). Every placeholder reads from memory so scoreboards and menus never lag the server.

### Summary Placeholders

| Placeholder | Returns | Notes |
|---|---|---|
| `%xredeem_total%` | Number | Total held static vouchers plus cached pending rewards. Returns empty offline until the first background lookup finishes, and briefly for an online player until their initial login load completes. |
| `%xredeem_pending%` | Number | Cached count of unclaimed pending rewards for an online player (`0` if offline or not loaded yet). |
| `%xredeem_count%` | Number | Number of static vouchers visible to the player (respecting `show`) plus cached pending rewards. |

### Per-Entry Placeholders

Replace `<id>` with a static voucher ID (`daily`) or a pending reward ID (`pending:42`). Unknown or uncached IDs return empty text.

| Placeholder | Static Voucher (`<id>`) | Pending Reward (`pending:<id>`) |
|---|---|---|
| `%xredeem_name_<id>%` | Display `name` (with colors). | Pending `title` (with colors). |
| `%xredeem_description_<id>_<line>%` | 1-based line from `description` (empty if out of range). | 1-based line from `description` (empty if out of range). |
| `%xredeem_amount_<id>%` | Held balance (`0` for free vouchers). | Total stored item quantity (at least `1`). |
| `%xredeem_redeemed_<id>%` | Lifetime claim count. | `0` |
| `%xredeem_ready_<id>%` | `true` if claimable now, else `false`. | `true` if required inventory slots are free, else `false`. |
| `%xredeem_status_<id>%` | Colored status (`status.ready`, `status.not-held`, `status.limit-reached`, `status.cooling`, `status.blocked`). | Colored `status.ready` or `status.blocked`. |
| `%xredeem_cooldown_<id>%` | Remaining cooldown in whole seconds (rounded up), or `0`. | `0` |

### Usage Examples

#### Scoreboard

**File:** `plugins/TAB/config.yml` *(scoreboard snippet)*
```yaml
lines:
  - "&7Rewards: &e%xredeem_total% &7(&d%xredeem_pending% overflow&7)"
  - "&7Daily: %xredeem_status_daily%"
```

**What you see in-game** *(player holds 2 static vouchers, 1 pending overflow reward, and `daily` is ready)*:

```text
Rewards: 3 (1 overflow)
Daily: Click to redeem
```

#### XaliMenu Hub Item

**File:** `plugins/XaliMenu/menus/hub.conf` *(snippet)*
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
    update = true
    click.any.actions = [{ type = "player", command = "redeem" }]
  }
}
```

**What you see in-game:**

```text
My Rewards
Total unclaimed: 3
Overflow inbox: 1
Visible items: 2

Daily Gift: Click to redeem
Click to open /redeem
```

#### Chat or Join MOTD

Because XaliRedeem has no built-in join reminder, drop `%xredeem_total%` into your join or chat plugin:

**File:** `plugins/YourJoinPlugin/config.yml` *(example)*
```yaml
join-message:
  - "&7Welcome back, &e{player}&7. You have &d%xredeem_total% &7unclaimed rewards in &f/redeem&7."
```

**What you see in-game:**

```text
Welcome back, Steve. You have 3 unclaimed rewards in /redeem.
```

### Offline Player Behavior

Static voucher placeholders work for offline players too:

- The first offline lookup loads in the background and returns empty (`false` for `ready`) until it finishes.
- Cached offline entries refresh every **30 seconds** while in use and clear automatically after **10 minutes** of inactivity.
- Voucher `conditions` need an online player and are skipped offline, so `count`, `ready`, `status`, and `cooldown` reflect balance, `max-redemptions`, and `cooldown` only.
- Dynamic pending rewards (`%xredeem_pending%` and `pending:<id>`) read from the online cache only and return `0` or empty offline.

## Reward Placeholders

Used inside static voucher `rewards:` and dynamic `PendingReward` commands and messages:

| Placeholder | Static Vouchers | Dynamic Pending Rewards |
|---|---|---|
| `{player}` | Player username | Player username |
| `{uuid}` | Player UUID | Player UUID |
| `{voucher}` | Voucher ID (filename) | *(not replaced)* |
| `{name}` | Voucher `name` | Pending reward `title` |
| `%...%` | PlaceholderAPI (if installed) | PlaceholderAPI (if installed) |

In `message`, `broadcast`, `rewards.items[].name`, and `rewards.items[].lore`, player names, pending reward `{name}` titles, and PlaceholderAPI results are treated as plain text so players cannot inject colors or clickable commands. Static voucher `{name}` values are **not** stripped and keep their colors. PlaceholderAPI tokens that contain spaces are ignored in plain-text mode.

## Language File Placeholders

Every template in `plugins/XaliRedeem/language/<language>.yml` lists its supported placeholder names in the comment right above the key. You can reorder, repeat, or leave out placeholders freely. See [Configuration](Configuration#language-files).

### Formatters

| Syntax | Input Type | Output |
|---|---|---|
| `{name}` | Any | Plain value as text. |
| `{name\|number}` | Number | Locale-formatted number using your language's grouping separator (for example, commas in `en-us`; 0 decimals for whole numbers, up to 2 for decimals). |
| `{name\|number:<d>}` | Number | Locale-formatted number with up to `<d>` decimal places (`0`–`8`). |
| `{name\|duration}` | Seconds | Readable duration using `words` from your language file (for example, `1 hour 5 minutes`). |
| `{name\|duration:ms}` | Milliseconds | Same as `duration`, starting from milliseconds. |
| `{name\|plural:<one>,<other>}` | Number | `<one>` when the value is `1`, otherwise `<other>`. |
| `{name\|date}` / `{name\|date:<pattern>}` | Epoch ms or `Instant` | UTC date formatted in your language locale (default `yyyy-MM-dd`; `:<pattern>` is optional). |
| `{name\|upper}` / `{name\|lower}` | Any | Converts to uppercase or lowercase. |

### Paging Placeholders (`list.header`)

`/redeem list` provides page details to `list.header`:

`{previous_page}`, `{current_page}`, `{next_page}`, `{last_page}`, `{per_page}`, `{elements}`, and `{command}`

**File:** `plugins/XaliRedeem/language/en-us.yml` *(snippet)*
```yaml
list:
  header: "{#a0a>}&lXALI{#fff<}&f&lREDEEM &7> &dYour vouchers &7(page {current_page}/{last_page}) <click:run_command:'/{command} {next_page}'>&a[Next]</click>"
```

### Injection Protection

Player-typed text (usernames, command arguments, unknown IDs) is always treated as plain text so players cannot inject colors or click actions. Admin-configured formatted fields (`{voucher}`, `{reward}`, `{status}`, `{reason}`, `{last}`) keep their colors and styling — except `{voucher}` in `unknown-voucher` and `{reason}` in `reload-failed` / `voucher-error`, which are escaped as plain text.

> [!NOTE]
> Numbered placeholders (`{0}`, `{1}`) from XaliRedeem `0.6` and older are no longer supported.
