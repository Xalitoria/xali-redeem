# Public API

`net.xalitoria.redeem:api` exposes XaliRedeem's public API through Bukkit's `ServicesManager` for static vouchers, dynamic **pending rewards** (like full-inventory overflow), and opening the voucher GUI.

> [!NOTE]
> - **Pure Java/Bukkit types:** No Kotlin runtime types appear in public signatures, so both Java and Kotlin plugins can depend on it safely without library clashes.
> - **Licensing:** The XaliRedeem plugin is licensed under **GPL-3.0-or-later**, while this public API (`net.xalitoria.redeem:api`) is licensed under **MPL-2.0**.

## Dependency Setup

Add `net.xalitoria.redeem:api` as **`compileOnly`** (Gradle) or **`provided`** (Maven). Never shade the API jar into your plugin; XaliRedeem supplies the classes at runtime.

Current published version: **`0.7.3`**

### Gradle (Kotlin DSL)

**File:** `build.gradle.kts`
```kotlin
repositories {
    maven("https://maven.xali.host/releases")
}

dependencies {
    compileOnly("net.xalitoria.redeem:api:0.7.3")
}
```

### Maven

**File:** `pom.xml`
```xml
<repositories>
    <repository>
        <id>xalitoria-releases</id>
        <url>https://maven.xali.host/releases</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>net.xalitoria.redeem</groupId>
        <artifactId>api</artifactId>
        <version>0.7.3</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### Plugin Descriptor

**File:** `paper-plugin.yml`
```yaml
dependencies:
  server:
    XaliRedeem:
      load: BEFORE
      required: false
```

When XaliRedeem is optional, keep all `net.xalitoria.redeem.*` imports inside a separate hook class created only after checking `server.pluginManager.isPluginEnabled("XaliRedeem")`.

## Obtaining `XaliRedeemApi`

| Method | Behavior |
|---|---|
| `XaliRedeemApi.find()` | Returns the registered `XaliRedeemApi`, or `null` if XaliRedeem is not enabled. |
| `XaliRedeemApi.get()` | Returns the registered `XaliRedeemApi`, or throws `IllegalStateException` if not enabled. |

```kotlin
val api: XaliRedeemApi = XaliRedeemApi.find() ?: return
```

```java
XaliRedeemApi api = XaliRedeemApi.find();
if (api == null) return;
```

## `XaliRedeemApi` Reference

*(Note: Methods that refresh the in-memory cache schedule that refresh asynchronously, so the cache update may finish slightly after the returned `CompletableFuture` completes.)*

### Static Vouchers

| Method | Return Type | Description |
|---|---|---|
| `getVouchers()` | `Set<String>` | Snapshot of currently loaded static voucher IDs. |
| `hasVoucher(String voucherId)` | `boolean` | Whether a static voucher with `voucherId` (case-insensitive) is loaded. |
| `giveVoucher(UUID player, String voucherId, int amount)` | `CompletableFuture<Integer>` | Adds `amount` (`>= 1`) of `voucherId`, stops increasing at `2,147,483,647` (`Integer.MAX_VALUE`), triggers an async cache refresh, and completes with the new balance. Unlike `/redeem admin give`, does **not** reject `free: true` vouchers or unknown voucher IDs. |
| `takeVoucher(UUID player, String voucherId, int amount)` | `CompletableFuture<Integer>` | Removes up to `amount` (`>= 1`) of `voucherId`, triggers an async cache refresh, and completes with how many were taken. Unlike `/redeem admin take`, does **not** reject `free: true` vouchers or unknown voucher IDs. |
| `getVoucherAmount(UUID player, String voucherId)` | `CompletableFuture<Integer>` | Reads `player`'s current held balance for `voucherId` from the database. |

### Dynamic Pending Rewards

| Method | Return Type | Description |
|---|---|---|
| `giveReward(UUID player, PendingReward reward)` | `CompletableFuture<Long>` | Stores a `PendingReward`, notifies the player if online and `reward.notify` is `true`, triggers an async cache refresh, and completes with the reward ID. |
| `giveItem(UUID player, ItemStack item, @Nullable String title, @Nullable String source)` | `CompletableFuture<Long>` | Stores a single `ItemStack` (`item` as icon). Both `title` and `source` are nullable; when `title` is `null`, builds a title from the item's custom name or material. |
| `giveItems(UUID player, List<ItemStack> items, String title, @Nullable String source)` | `CompletableFuture<Long>` | Stores multiple `ItemStack`s as one claimable reward (uses the first item as icon if non-empty). `title` is **non-null**; `source` is nullable. Keep `items.size() <= 64` so decoding succeeds when read back. |
| `getPendingRewards(UUID player)` | `CompletableFuture<List<StoredReward>>` | Lists unclaimed, unexpired `StoredReward` entries ordered oldest first. |
| `getPendingCount(UUID player)` | `int` | Non-blocking cached count of pending rewards for an online player (`0` if offline or unloaded). |
| `claimPendingReward(Player player, long rewardId)` | `CompletableFuture<Boolean>` | Atomically claims `rewardId` (checking free slots and delivering on `player`'s entity thread); triggers an async cache refresh and completes with `true` if delivered. |
| `removePendingReward(UUID player, long rewardId)` | `CompletableFuture<Boolean>` | Deletes an unclaimed pending reward without granting it; triggers an async cache refresh and completes with `true` if deleted. |

### Menu

| Method | Return Type | Description |
|---|---|---|
| `openMenu(Player player)` | `boolean` | Opens the configured XaliMenu GUI on `player`'s next tick. Unlike `/redeem`, does **not** refresh the player's database cache before opening. Returns `false` if disabled, XaliMenu is missing, or the menu is not loaded (no chat fallback). |

> [!NOTE]
> The API includes three public types — `XaliRedeemApi`, `PendingReward` (with `PendingReward.Builder`), and `StoredReward` — and fires no custom Bukkit events.

## `PendingReward` and `PendingReward.Builder`

Start a builder with `PendingReward.builder(title)`. All `ItemStack` inputs and getters are safely cloned, and all list properties are immutable.

| Builder Method | Default | Description |
|---|---|---|
| `description(List<String> lines)` / `addDescription(String line)` | `[]` | Lore lines displayed under the title in `/redeem`. |
| `icon(@Nullable ItemStack item)` | `null` | Optional GUI icon. Falls back to the first item in `items` or `CHEST`. |
| `items(List<ItemStack> stacks)` / `addItem(ItemStack stack)` | `[]` | Exact Bukkit `ItemStack`s delivered on claim. **Keep to `64` stacks or fewer per reward** — the 64-stack limit is checked when **reading**, so saving more than 64 stacks prevents that reward from loading later! |
| `commands(List<String> list)` / `addCommand(String cmd)` | `[]` | Console commands run on claim (no leading `/`; supports `{player}`, `{uuid}`, `{name}`, and PlaceholderAPI). |
| `playerCommands(List<String> list)` / `addPlayerCommand(String cmd)` | `[]` | Commands run as the claiming player. |
| `messages(List<String> list)` / `addMessage(String msg)` | `[]` | Chat lines sent to the player on claim. |
| `broadcasts(List<String> list)` / `addBroadcast(String msg)` | `[]` | Server-wide lines broadcast on claim. |
| `requiredSlots(int slots)` | `-1` | Minimum empty main-inventory slots required. `-1` calculates slots needed by skipping empty stacks and accounting for each item's `maxStackSize` (`effectiveRequiredSlots()`). |
| `source(@Nullable String tag)` | `null` | Optional origin tag (such as `xalicrates:mythic`, trimmed to 128 chars) shown in `/redeem admin pending <player>`. |
| `expiresAt(long epochMillis)` | `0L` | Optional expiration in **UTC epoch milliseconds** (milliseconds since January 1, 1970 UTC; `0L` = never expires). |
| `notifyPlayer(boolean notify)` | `true` | Whether to send `redeem.pending-received` if the player is online. |
| `build()` | — | Builds the immutable `PendingReward`. |

## `StoredReward`

Returned by `getPendingRewards(UUID)`:

| Property / Java Getter | Type | Description |
|---|---|---|
| `id` / `getId()` | `long` | Reward database ID (`pending:<id>`). |
| `player` / `getPlayer()` | `UUID` | Owner's UUID. |
| `reward` / `getReward()` | `PendingReward` | Reconstructed reward payload (items, icon, commands, messages, and metadata). |
| `createdAt` / `getCreatedAt()` | `long` | Creation time in UTC epoch milliseconds (milliseconds since January 1, 1970 UTC). |

## Examples

### Kotlin

```kotlin
import net.xalitoria.redeem.PendingReward
import net.xalitoria.redeem.XaliRedeemApi
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.time.Duration
import java.util.logging.Level

fun handleOverflowAndVoucher(plugin: Plugin, player: Player, overflow: List<ItemStack>) {
    val redeem = XaliRedeemApi.find() ?: return

    // Grant a static voucher, handle errors, and hop back onto the player's Folia thread
    if (redeem.hasVoucher("starter-kit")) {
        redeem.giveVoucher(player.uniqueId, "starter-kit", 1).whenComplete { newBalance, err ->
            if (err != null) {
                plugin.logger.log(Level.WARNING, "Failed to grant starter-kit voucher", err)
                return@whenComplete
            }
            player.scheduler.run(plugin, { _ ->
                player.sendMessage("Starter voucher balance: $newBalance")
            }, null)
        }
    }

    // Split large overflow lists into chunks of at most 64 stacks (the read-time decoding limit)
    val expiresAt = System.currentTimeMillis() + Duration.ofDays(7).toMillis()
    for (batch in overflow.chunked(64)) {
        val pending = PendingReward.builder("&dCrate Overflow")
            .addDescription("&7Inventory was full when opening a crate.")
            .items(batch)
            .icon(batch.firstOrNull())
            .source("myplugin:loot")
            .expiresAt(expiresAt)
            .notifyPlayer(true)
            .build()

        redeem.giveReward(player.uniqueId, pending).whenComplete { rewardId, err ->
            if (err != null) {
                plugin.logger.log(Level.WARNING, "Failed to save pending reward", err)
            }
            // Stored as pending:<rewardId>
        }
    }
}

fun claimFirstPending(plugin: Plugin, player: Player) {
    val redeem = XaliRedeemApi.find() ?: return
    redeem.getPendingRewards(player.uniqueId).whenComplete { list, err ->
        if (err != null || list.isNullOrEmpty()) return@whenComplete
        val first = list.first()
        // Call player-dependent claim methods from the player's owning scheduler
        player.scheduler.run(plugin, { _ ->
            redeem.claimPendingReward(player, first.id)
        }, null)
    }
}
```

### Java

```java
import net.xalitoria.redeem.PendingReward;
import net.xalitoria.redeem.XaliRedeemApi;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.logging.Level;

public final class RedeemBridge {
    private final Plugin plugin;

    public RedeemBridge(Plugin plugin) {
        this.plugin = plugin;
    }

    public void storeOverflow(Player player, List<ItemStack> items) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        if (api.hasVoucher("vip-voucher")) {
            api.giveVoucher(player.getUniqueId(), "vip-voucher", 1).whenComplete((newBalance, err) -> {
                if (err != null) {
                    plugin.getLogger().log(Level.WARNING, "Failed to grant vip-voucher", err);
                    return;
                }
                player.getScheduler().run(plugin, task ->
                    player.sendMessage("VIP voucher balance: " + newBalance), null);
            });
        }

        // Split into batches of at most 64 stacks so decoding always succeeds on read
        for (int i = 0; i < items.size(); i += 64) {
            List<ItemStack> batch = items.subList(i, Math.min(i + 64, items.size()));
            PendingReward reward = PendingReward.builder("&dBoss Drop Overflow")
                    .addDescription("&7Clear inventory space and click to claim.")
                    .items(batch)
                    .source("mybosses:dragon")
                    .build();

            api.giveReward(player.getUniqueId(), reward).whenComplete((rewardId, err) -> {
                if (err != null) {
                    plugin.getLogger().log(Level.WARNING, "Failed to save overflow reward", err);
                    return;
                }
                player.getScheduler().run(plugin, task ->
                    player.sendMessage("Saved overflow reward #" + rewardId + " in /redeem."), null);
            });
        }
    }

    public void storeSingleItem(Player player, ItemStack item) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        api.giveItem(player.getUniqueId(), item, "&eRecovered Item", "myplugin:drop")
                .exceptionally(err -> {
                    plugin.getLogger().log(Level.WARNING, "Failed to save item", err);
                    return null;
                });
    }
}
```

## Folia Threading

- **Async `CompletableFuture` database methods** (`giveVoucher`, `takeVoucher`, `getVoucherAmount`, `giveReward`, `giveItem`, `giveItems`, `getPendingRewards`, `removePendingReward`): Safe to call from any thread. Always hop back onto `player.getScheduler().run(...)` or the global region scheduler inside `thenAccept` / `whenComplete` before touching players, inventories, or worlds. Cache refreshes run asynchronously and may finish slightly after the future completes.
- **Player-dependent methods** (`claimPendingReward(player, rewardId)`, `openMenu(player)`): Call these from the player's owning scheduler (`player.getScheduler().run(...)`) so live player checks stay Folia-safe. Inside `claimPendingReward`, database work runs asynchronously, inventory checks and item delivery run on `player.getScheduler()`, and console commands queue on the global region.
- **In-memory reads** (`getVouchers()`, `hasVoucher()`, `getPendingCount()`): Lock-free and safe from any thread.
- **Never block**: Do not call `.join()` or `.get()` on main or Folia region threads, which can freeze ticks or deadlock delivery callbacks.
