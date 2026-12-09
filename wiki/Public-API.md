# Public API

`redeem/api` (`net.xalitoria.redeem:api`) exposes XaliRedeem's public API through Bukkit's `ServicesManager`. It supports both **static configured vouchers** and **dynamic `PendingReward` entries** (such as full-inventory overflow items or ad-hoc crate rewards).

> [!NOTE]
> The API surface uses **JDK and Bukkit/Paper types only**—no Kotlin runtime types appear in its signatures. Plugins that shade their own Kotlin version or are written in Java can depend on it safely without linkage conflicts.

## Dependency Setup

Depend on `net.xalitoria.redeem:api` as **`compileOnly`** (Gradle) or **`provided`** (Maven). **Never shade the API jar**—XaliRedeem's plugin jar provides the classes at runtime.

Current published version: **`0.7.2`**

### Gradle (Kotlin DSL)

```kotlin
repositories {
    maven("https://maven.xali.host/releases")
}

dependencies {
    compileOnly("net.xalitoria.redeem:api:0.7.2")
}
```

### Maven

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
        <version>0.7.2</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### Plugin Descriptor

Declare `XaliRedeem` as a soft or required dependency in your `paper-plugin.yml` (or `plugin.yml`):

```yaml
dependencies:
  server:
    XaliRedeem:
      load: BEFORE
      required: false
```

If XaliRedeem is optional, isolate all references to `net.xalitoria.redeem.*` inside a dedicated hook class that you instantiate only after confirming `server.pluginManager.isPluginEnabled("XaliRedeem")`.

## Obtaining `XaliRedeemApi`

| Method | Behavior |
|---|---|
| `XaliRedeemApi.find()` | Returns the registered `XaliRedeemApi`, or `null` if XaliRedeem is not enabled. |
| `XaliRedeemApi.get()` | Returns the registered `XaliRedeemApi`, or throws `IllegalStateException` if XaliRedeem is not enabled. |

## `XaliRedeemApi` Reference

### Static Vouchers

| Method | Return Type | Description |
|---|---|---|
| `getVouchers()` | `Set<String>` | Snapshot set of all currently loaded static voucher IDs. |
| `hasVoucher(voucherId)` | `Boolean` | Whether a static voucher with `voucherId` (case-insensitive) is loaded. |
| `giveVoucher(player, voucherId, amount)` | `CompletableFuture<Int>` | Adds `amount` (`>= 1`) of `voucherId` to `player` in the database, refreshes cache, and completes with the new balance. |
| `takeVoucher(player, voucherId, amount)` | `CompletableFuture<Int>` | Removes up to `amount` (`>= 1`) of `voucherId` from `player`, refreshes cache, and completes with how many were actually taken. |
| `getVoucherAmount(player, voucherId)` | `CompletableFuture<Int>` | Reads `player`'s current held balance for `voucherId` from the database. |

### Dynamic Pending Rewards

| Method | Return Type | Description |
|---|---|---|
| `giveReward(player, reward)` | `CompletableFuture<Long>` | Persists a `PendingReward` in `<prefix>pending`, notifies the player if online and `reward.notify` is `true`, refreshes cache, and completes with the assigned database ID. |
| `giveItem(player, item, title, source)` | `CompletableFuture<Long>` | Convenience helper storing a single `ItemStack` (uses `item` as the icon; if `title` is `null`, derives a plain title from the item's custom name or material). |
| `giveItems(player, items, title, source)` | `CompletableFuture<Long>` | Convenience helper storing multiple `ItemStack`s as one claimable reward (uses the first item as the icon, if non-empty). |
| `getPendingRewards(player)` | `CompletableFuture<List<StoredReward>>` | Lists all unclaimed, unexpired `StoredReward` entries for `player` from the database, ordered by ID ascending. |
| `getPendingCount(player)` | `Int` | Non-blocking cached count of pending rewards for an online player (`0` if offline or not yet loaded). |
| `claimPendingReward(player, rewardId)` | `CompletableFuture<Boolean>` | Atomically claims `rewardId` for `player` (checking inventory space and delivering on `player`'s entity thread); completes with `true` if delivered. |
| `removePendingReward(player, rewardId)` | `CompletableFuture<Boolean>` | Deletes an unclaimed pending reward without granting it; refreshes cache and completes with `true` if deleted. |

### Menu

| Method | Return Type | Description |
|---|---|---|
| `openMenu(player)` | `Boolean` | Opens the configured XaliMenu voucher menu for `player` on their next tick. Returns `false` if `menu.enabled` is `false`, XaliMenu is not installed, or the configured menu ID is not loaded (does not open the chat list fallback). |

> [!NOTE]
> `redeem/api` defines three public types—`XaliRedeemApi`, `PendingReward` (with `PendingReward.Builder`), and `StoredReward`—and does not fire custom Bukkit events.

## `PendingReward` and `PendingReward.Builder`

Start a builder with `PendingReward.builder(title)`. All `ItemStack` inputs and getters are defensively cloned, and all list properties are immutable.

| Builder Method | Default | Description |
|---|---|---|
| `description(lines)` / `addDescription(line)` | `[]` | Lore lines displayed under the title in the menu. |
| `icon(item)` | `null` | Optional display icon in XaliMenu. When `null`, XaliRedeem falls back to the first item in `items` or a `CHEST`. |
| `items(stacks)` / `addItem(stack)` | `[]` | Exact Bukkit `ItemStack`s granted when claimed (max `64` items per reward). |
| `commands(list)` / `addCommand(cmd)` | `[]` | Console commands executed on claim (without leading `/`; substitutes `{player}`, `{uuid}`, `{name}`, and PAPI). |
| `playerCommands(list)` / `addPlayerCommand(cmd)` | `[]` | Commands executed by the claiming player as themselves. |
| `messages(list)` / `addMessage(msg)` | `[]` | Chat messages sent to the player on claim. |
| `broadcasts(list)` / `addBroadcast(msg)` | `[]` | Server-wide messages broadcast on claim. |
| `requiredSlots(slots)` | `-1` | Minimum empty storage slots required to claim. `-1` automatically computes `items.size` (`effectiveRequiredSlots()`). |
| `source(tag)` | `null` | Optional origin tag (e.g., `xalicrates:master`, max 128 chars) displayed in `/redeem admin pending <player>`. |
| `expiresAt(epochMillis)` | `0L` | Optional expiration timestamp in UTC epoch milliseconds (`0L` = never expires). |
| `notifyPlayer(notify)` | `true` | Whether to send `redeem.pending-received` in chat if the recipient is currently online. |
| `build()` | — | Builds the immutable `PendingReward`. |

## `StoredReward`

Returned by `getPendingRewards(UUID)`:

| Property | Type | Description |
|---|---|---|
| `id` | `Long` | Database primary key (corresponds to `pending:<id>`). |
| `player` | `UUID` | Owner's UUID. |
| `reward` | `PendingReward` | Reconstructed reward payload (items, icon, commands, messages, metadata). |
| `createdAt` | `Long` | Creation timestamp in UTC epoch milliseconds. |

## Examples

### Kotlin

```kotlin
import net.xalitoria.redeem.PendingReward
import net.xalitoria.redeem.XaliRedeemApi
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import java.time.Duration

fun handleOverflowAndVoucher(player: Player, overflow: List<ItemStack>) {
    val redeem = XaliRedeemApi.find() ?: return

    // 1. Grant a configured static voucher
    if (redeem.hasVoucher("starter")) {
        redeem.giveVoucher(player.uniqueId, "starter", 1).thenAccept { newBalance ->
            // Runs asynchronously on XaliRedeem's coroutine dispatcher
        }
    }

    // 2. Store ad-hoc overflow items with a 7-day expiry
    val expiresAt = System.currentTimeMillis() + Duration.ofDays(7).toMillis()
    val pending = PendingReward.builder("&dCrate Overflow")
        .addDescription("&7Your inventory was full when opening a crate.")
        .items(overflow)
        .icon(overflow.firstOrNull())
        .source("myplugin:loot")
        .expiresAt(expiresAt)
        .notifyPlayer(true)
        .build()

    redeem.giveReward(player.uniqueId, pending).thenAccept { rewardId ->
        // Stored as pending:<rewardId>
    }
}

fun claimFirstPending(player: Player) {
    val redeem = XaliRedeemApi.find() ?: return
    redeem.getPendingRewards(player.uniqueId).thenAccept { list ->
        val first = list.firstOrNull() ?: return@thenAccept
        redeem.claimPendingReward(player, first.id)
    }
}
```

### Java

```java
import net.xalitoria.redeem.PendingReward;
import net.xalitoria.redeem.XaliRedeemApi;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class RedeemBridge {
    public void storeOverflow(Player player, List<ItemStack> items) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        // Grant a static voucher
        if (api.hasVoucher("vip-kit")) {
            api.giveVoucher(player.getUniqueId(), "vip-kit", 1);
        }

        // Store a custom dynamic pending reward
        PendingReward reward = PendingReward.builder("&dBoss Drop Overflow")
                .addDescription("&7Make room in your inventory and click to claim.")
                .items(items)
                .source("mybosses:dragon")
                .build();

        api.giveReward(player.getUniqueId(), reward);
    }

    public void storeSingleItem(Player player, ItemStack item) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        api.giveItem(player.getUniqueId(), item, "&eRecovered Item", "myplugin:drop");
    }
}
```

## Folia Threading Notes

- **Async `CompletableFuture` methods** (`giveVoucher`, `takeVoucher`, `getVoucherAmount`, `giveReward`, `giveItem`, `giveItems`, `getPendingRewards`, `removePendingReward`): Safe to call from any thread. Database work runs asynchronously off region threads. Always schedule back onto the player's entity scheduler (`player.getScheduler().run(...)`) or global region scheduler before touching Bukkit entities or worlds inside `thenAccept` / `whenComplete` callbacks.
- **`claimPendingReward(player, rewardId)`**: Safe to call from any thread; XaliRedeem performs the atomic DB claim off-thread and schedules inventory checks, item delivery, player commands, and messages onto `player.getScheduler()`, while queuing console commands on the global region.
- **Fast memory reads** (`getVouchers()`, `hasVoucher()`, `getPendingCount()`): Lock-free in-memory reads safe from any thread.
- **Avoid blocking `.join()` / `.get()`** on region or main server threads, which can stall ticks or deadlock if a delivery callback is waiting on the same thread.
