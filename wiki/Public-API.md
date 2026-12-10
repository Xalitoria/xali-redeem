# Public API

`net.xalitoria.redeem:api` exposes XaliRedeem's public API through Bukkit's `ServicesManager` for static vouchers, dynamic **pending rewards** (like full-inventory overflow), and opening the voucher GUI.

> [!NOTE]
> The API uses pure Java and Bukkit/Paper types only — no Kotlin runtime types appear in its signatures. Both Java plugins and Kotlin plugins can depend on it safely without linkage clashes.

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

### Static Vouchers

| Method | Return Type | Description |
|---|---|---|
| `getVouchers()` | `Set<String>` | Snapshot of currently loaded static voucher IDs. |
| `hasVoucher(voucherId: String)` | `boolean` | Whether a static voucher with `voucherId` (case-insensitive) is loaded. |
| `giveVoucher(player: UUID, voucherId: String, amount: Int)` | `CompletableFuture<Integer>` | Adds `amount` (`>= 1`) of `voucherId`, saturates at `Int.MAX_VALUE`, refreshes cache, and completes with the new balance. Unlike `/redeem admin give`, does **not** reject `free: true` vouchers or unknown voucher IDs. |
| `takeVoucher(player: UUID, voucherId: String, amount: Int)` | `CompletableFuture<Integer>` | Removes up to `amount` (`>= 1`) of `voucherId`, refreshes cache, and completes with how many were taken. Unlike `/redeem admin take`, does **not** reject `free: true` vouchers or unknown voucher IDs. |
| `getVoucherAmount(player: UUID, voucherId: String)` | `CompletableFuture<Integer>` | Reads `player`'s current held balance for `voucherId` from the database. |

### Dynamic Pending Rewards

| Method | Return Type | Description |
|---|---|---|
| `giveReward(player: UUID, reward: PendingReward)` | `CompletableFuture<Long>` | Stores a `PendingReward`, notifies the player if online and `reward.notify` is `true`, refreshes cache, and completes with the reward ID. |
| `giveItem(player: UUID, item: ItemStack, title: String?, source: String?)` | `CompletableFuture<Long>` | Stores a single `ItemStack` (`item` as icon). Both `title` and `source` are nullable; when `title` is `null`, builds a title from the item's custom name or material. |
| `giveItems(player: UUID, items: List<ItemStack>, title: String, source: String?)` | `CompletableFuture<Long>` | Stores multiple `ItemStack`s as one claimable reward (uses the first item as icon if non-empty). `title` is **non-null**; `source` is nullable. |
| `getPendingRewards(player: UUID)` | `CompletableFuture<List<StoredReward>>` | Lists unclaimed, unexpired `StoredReward` entries ordered oldest first. |
| `getPendingCount(player: UUID)` | `int` | Non-blocking cached count of pending rewards for an online player (`0` if offline or unloaded). |
| `claimPendingReward(player: Player, rewardId: Long)` | `CompletableFuture<Boolean>` | Atomically claims `rewardId` (checking free slots and delivering on `player`'s entity thread); completes with `true` if delivered. |
| `removePendingReward(player: UUID, rewardId: Long)` | `CompletableFuture<Boolean>` | Deletes an unclaimed pending reward without granting it; refreshes cache and completes with `true` if deleted. |

### Menu

| Method | Return Type | Description |
|---|---|---|
| `openMenu(player: Player)` | `boolean` | Opens the configured XaliMenu GUI on `player`'s next tick. Unlike `/redeem`, does **not** refresh the player's database cache before opening. Returns `false` if disabled, XaliMenu is missing, or the menu is not loaded (no chat fallback). |

> [!NOTE]
> The API includes three public types — `XaliRedeemApi`, `PendingReward` (with `PendingReward.Builder`), and `StoredReward` — and fires no custom Bukkit events.

## `PendingReward` and `PendingReward.Builder`

Start a builder with `PendingReward.builder(title)`. All `ItemStack` inputs and getters are safely cloned, and all list properties are immutable.

| Builder Method | Default | Description |
|---|---|---|
| `description(lines)` / `addDescription(line)` | `[]` | Lore lines displayed under the title in `/redeem`. |
| `icon(item)` | `null` | Optional GUI icon. Falls back to the first item in `items` or `CHEST`. |
| `items(stacks)` / `addItem(stack)` | `[]` | Exact Bukkit `ItemStack`s delivered on claim (up to `64` items). |
| `commands(list)` / `addCommand(cmd)` | `[]` | Console commands run on claim (no leading `/`; supports `{player}`, `{uuid}`, `{name}`, and PlaceholderAPI). |
| `playerCommands(list)` / `addPlayerCommand(cmd)` | `[]` | Commands run as the claiming player. |
| `messages(list)` / `addMessage(msg)` | `[]` | Chat lines sent to the player on claim. |
| `broadcasts(list)` / `addBroadcast(msg)` | `[]` | Server-wide lines broadcast on claim. |
| `requiredSlots(slots)` | `-1` | Minimum empty main-inventory slots required. `-1` calculates slots needed by skipping empty stacks and accounting for each item's `maxStackSize` (`effectiveRequiredSlots()`). |
| `source(tag)` | `null` | Optional origin tag (such as `xalicrates:master`, max 128 chars) shown in `/redeem admin pending <player>`. |
| `expiresAt(epochMillis)` | `0L` | Optional expiration in UTC epoch milliseconds (`0L` = never expires). |
| `notifyPlayer(notify)` | `true` | Whether to send `redeem.pending-received` if the player is online. |
| `build()` | — | Builds the immutable `PendingReward`. |

## `StoredReward`

Returned by `getPendingRewards(UUID)`:

| Property / Java Getter | Type | Description |
|---|---|---|
| `id` / `getId()` | `Long` (`long`) | Reward database ID (`pending:<id>`). |
| `player` / `getPlayer()` | `UUID` | Owner's UUID. |
| `reward` / `getReward()` | `PendingReward` | Reconstructed reward payload (items, icon, commands, messages, and metadata). |
| `createdAt` / `getCreatedAt()` | `Long` (`long`) | Creation time in UTC epoch milliseconds. |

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

    // Store overflow items with a 7-day expiration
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
import org.bukkit.plugin.Plugin;

import java.util.List;

public final class RedeemBridge {
    private final Plugin plugin;

    public RedeemBridge(Plugin plugin) {
        this.plugin = plugin;
    }

    public void storeOverflow(Player player, List<ItemStack> items) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        if (api.hasVoucher("vip-kit")) {
            api.giveVoucher(player.getUniqueId(), "vip-kit", 1).thenAccept(newBalance ->
                player.getScheduler().run(plugin, task ->
                    player.sendMessage("VIP kit voucher balance: " + newBalance), null)
            );
        }

        PendingReward reward = PendingReward.builder("&dBoss Drop Overflow")
                .addDescription("&7Clear inventory space and click to claim.")
                .items(items)
                .source("mybosses:dragon")
                .build();

        api.giveReward(player.getUniqueId(), reward).thenAccept(rewardId ->
            player.getScheduler().run(plugin, task ->
                player.sendMessage("Saved overflow reward #" + rewardId + " in /redeem."), null)
        );
    }

    public void storeSingleItem(Player player, ItemStack item) {
        XaliRedeemApi api = XaliRedeemApi.find();
        if (api == null) return;

        api.giveItem(player.getUniqueId(), item, "&eRecovered Item", "myplugin:drop");
    }
}
```

## Folia Threading

- **Async `CompletableFuture` methods** (`giveVoucher`, `takeVoucher`, `getVoucherAmount`, `giveReward`, `giveItem`, `giveItems`, `getPendingRewards`, `removePendingReward`): Safe from any thread. Always hop back onto `player.getScheduler().run(...)` or the global region scheduler inside `thenAccept` / `whenComplete` before touching players, inventories, or worlds.
- **`claimPendingReward(player, rewardId)`**: Safe from any thread. Database claiming runs asynchronously; inventory checks, item delivery, player commands, and messages run on `player.getScheduler()`, while console commands queue on the global region.
- **In-memory reads** (`getVouchers()`, `hasVoucher()`, `getPendingCount()`): Lock-free and safe from any thread.
- **Never block**: Do not call `.join()` or `.get()` on main or Folia region threads, which can freeze ticks or deadlock delivery callbacks.
