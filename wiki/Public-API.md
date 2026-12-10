# Public API

`net.xalitoria.redeem:api` exposes XaliRedeem's public API through Bukkit's `ServicesManager` for static vouchers, dynamic **pending rewards** (such as full-inventory overflow), and opening the voucher GUI.

> [!NOTE]
> The API uses JDK and Bukkit/Paper types only—no Kotlin runtime types appear in its signatures. Java plugins and plugins shading their own Kotlin version can depend on it without linkage conflicts.

## Dependency Setup

Depend on `net.xalitoria.redeem:api` as **`compileOnly`** (Gradle) or **`provided`** (Maven). Never shade the API jar; XaliRedeem provides the classes at runtime.

Current published version: **`0.7.2`**

### Gradle (Kotlin DSL)

**File:** `build.gradle.kts`
```kotlin
repositories {
    maven("https://maven.xali.host/releases")
}

dependencies {
    compileOnly("net.xalitoria.redeem:api:0.7.2")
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
        <version>0.7.2</version>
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

When XaliRedeem is optional, isolate `net.xalitoria.redeem.*` imports in a separate hook class instantiated only after checking `server.pluginManager.isPluginEnabled("XaliRedeem")`.

## Obtaining `XaliRedeemApi`

| Method | Behavior |
|---|---|
| `XaliRedeemApi.find()` | Returns the registered `XaliRedeemApi`, or `null` if XaliRedeem is not enabled. |
| `XaliRedeemApi.get()` | Returns the registered `XaliRedeemApi`, or throws `IllegalStateException` if not enabled. |

## `XaliRedeemApi` Reference

### Static Vouchers

| Method | Return Type | Description |
|---|---|---|
| `getVouchers()` | `Set<String>` | Snapshot of currently loaded static voucher IDs. |
| `hasVoucher(voucherId)` | `Boolean` | Whether a static voucher with `voucherId` (case-insensitive) is loaded. |
| `giveVoucher(player, voucherId, amount)` | `CompletableFuture<Int>` | Adds `amount` (`>= 1`) of `voucherId`, refreshes cache, and completes with the new balance. |
| `takeVoucher(player, voucherId, amount)` | `CompletableFuture<Int>` | Removes up to `amount` (`>= 1`) of `voucherId`, refreshes cache, and completes with how many were taken. |
| `getVoucherAmount(player, voucherId)` | `CompletableFuture<Int>` | Reads `player`'s current held balance for `voucherId` from the database. |

### Dynamic Pending Rewards

| Method | Return Type | Description |
|---|---|---|
| `giveReward(player, reward)` | `CompletableFuture<Long>` | Stores a `PendingReward` in `<prefix>pending`, notifies if online and `reward.notify` is `true`, refreshes cache, and completes with the database ID. |
| `giveItem(player, item, title, source)` | `CompletableFuture<Long>` | Stores a single `ItemStack` (`item` as icon; if `title` is `null`, derives a title from custom name or material). |
| `giveItems(player, items, title, source)` | `CompletableFuture<Long>` | Stores multiple `ItemStack`s as one claimable reward (uses first item as icon if non-empty). |
| `getPendingRewards(player)` | `CompletableFuture<List<StoredReward>>` | Lists unclaimed, unexpired `StoredReward` entries ordered by ID ascending. |
| `getPendingCount(player)` | `Int` | Non-blocking cached count of pending rewards for an online player (`0` if offline or unloaded). |
| `claimPendingReward(player, rewardId)` | `CompletableFuture<Boolean>` | Atomically claims `rewardId` (checking space and delivering on `player`'s entity thread); completes with `true` if delivered. |
| `removePendingReward(player, rewardId)` | `CompletableFuture<Boolean>` | Deletes an unclaimed pending reward without granting it; refreshes cache and completes with `true` if deleted. |

### Menu

| Method | Return Type | Description |
|---|---|---|
| `openMenu(player)` | `Boolean` | Opens the configured XaliMenu GUI on `player`'s next tick. Returns `false` if disabled, XaliMenu is absent, or the menu is not loaded (no chat fallback). |

> [!NOTE]
> The API defines three public types—`XaliRedeemApi`, `PendingReward` (with `PendingReward.Builder`), and `StoredReward`—and fires no custom Bukkit events.

## `PendingReward` and `PendingReward.Builder`

Create a builder via `PendingReward.builder(title)`. All `ItemStack` inputs and getters are defensively cloned, and all list properties are immutable.

| Builder Method | Default | Description |
|---|---|---|
| `description(lines)` / `addDescription(line)` | `[]` | Lore lines displayed under the title in `/redeem`. |
| `icon(item)` | `null` | Optional GUI icon. Falls back to the first item in `items` or `CHEST`. |
| `items(stacks)` / `addItem(stack)` | `[]` | Exact Bukkit `ItemStack`s delivered on claim (max `64` items). |
| `commands(list)` / `addCommand(cmd)` | `[]` | Console commands run on claim (no leading `/`; supports `{player}`, `{uuid}`, `{name}`, and PAPI). |
| `playerCommands(list)` / `addPlayerCommand(cmd)` | `[]` | Commands run by the claiming player. |
| `messages(list)` / `addMessage(msg)` | `[]` | Chat lines sent to the player on claim. |
| `broadcasts(list)` / `addBroadcast(msg)` | `[]` | Server-wide lines broadcast on claim. |
| `requiredSlots(slots)` | `-1` | Minimum empty main-inventory slots required. `-1` computes `items.size` (`effectiveRequiredSlots()`). |
| `source(tag)` | `null` | Optional origin tag (e.g., `xalicrates:master`, max 128 chars) shown in `/redeem admin pending <player>`. |
| `expiresAt(epochMillis)` | `0L` | Optional expiration in UTC epoch milliseconds (`0L` = never expires). |
| `notifyPlayer(notify)` | `true` | Whether to send `redeem.pending-received` if the player is online. |
| `build()` | — | Builds the immutable `PendingReward`. |

## `StoredReward`

Returned by `getPendingRewards(UUID)`:

| Property | Type | Description |
|---|---|---|
| `id` | `Long` | Database primary key (`pending:<id>`). |
| `player` | `UUID` | Owner's UUID. |
| `reward` | `PendingReward` | Reconstructed reward payload (items, icon, commands, messages, metadata). |
| `createdAt` | `Long` | Creation time in UTC epoch milliseconds. |

## Examples

### Kotlin

```kotlin
import net.xalitoria.redeem.PendingReward
import net.xalitoria.redeem.XaliRedeemApi
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import java.time.Duration

fun handleOverflowAndVoucher(plugin: Plugin, player: Player, overflow: List<ItemStack>) {
    val redeem = XaliRedeemApi.find() ?: return

    // Grant a static voucher and hop back onto the entity thread inside the callback
    if (redeem.hasVoucher("starter")) {
        redeem.giveVoucher(player.uniqueId, "starter", 1).thenAccept { newBalance ->
            player.scheduler.run(plugin, { _ ->
                player.sendMessage("Starter voucher balance: $newBalance")
            }, null)
        }
    }

    // Store overflow items with a 7-day expiry
    val expiresAt = System.currentTimeMillis() + Duration.ofDays(7).toMillis()
    val pending = PendingReward.builder("&dCrate Overflow")
        .addDescription("&7Inventory was full when opening a crate.")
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

        if (api.hasVoucher("vip-kit")) {
            api.giveVoucher(player.getUniqueId(), "vip-kit", 1);
        }

        PendingReward reward = PendingReward.builder("&dBoss Drop Overflow")
                .addDescription("&7Clear inventory space and click to claim.")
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

## Folia Threading

- **Async `CompletableFuture` methods** (`giveVoucher`, `takeVoucher`, `getVoucherAmount`, `giveReward`, `giveItem`, `giveItems`, `getPendingRewards`, `removePendingReward`): Safe from any thread; database I/O runs off region threads. Schedule back onto `player.getScheduler().run(...)` or the global region scheduler inside `thenAccept` / `whenComplete` before touching Bukkit entities or worlds.
- **`claimPendingReward(player, rewardId)`**: Safe from any thread. Database claiming runs off-thread; inventory checks, item delivery, player commands, and messages run on `player.getScheduler()`, while console commands queue on the global region.
- **In-memory reads** (`getVouchers()`, `hasVoucher()`, `getPendingCount()`): Lock-free and safe from any thread.
- **Do not block**: Never call `.join()` or `.get()` on main or Folia region threads, which can stall ticks or deadlock delivery callbacks.
