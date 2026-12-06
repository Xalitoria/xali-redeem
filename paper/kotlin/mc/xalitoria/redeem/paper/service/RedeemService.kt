package mc.xalitoria.redeem.paper.service

import com.xalitoria.util.cache.OfflineCache
import com.xalitoria.util.message.fail
import com.xalitoria.util.message.send
import kotlinx.coroutines.launch
import mc.xalitoria.redeem.paper.XaliRedeem
import mc.xalitoria.redeem.paper.XaliRedeem.Companion.debug
import mc.xalitoria.redeem.paper.data.db.DatabaseManager.dbTransaction
import mc.xalitoria.redeem.paper.data.db.repository.HoldingRepository
import mc.xalitoria.redeem.paper.data.db.repository.HoldingRepository.of0
import mc.xalitoria.redeem.paper.data.db.repository.PendingRecord
import mc.xalitoria.redeem.paper.data.db.repository.PendingRewardRepository
import mc.xalitoria.redeem.paper.data.db.repository.PendingRewardRepository.listUnclaimed0
import mc.xalitoria.redeem.paper.data.model.Consume
import mc.xalitoria.redeem.paper.data.model.Holding
import mc.xalitoria.redeem.paper.voucher.Show
import mc.xalitoria.redeem.paper.voucher.Status
import mc.xalitoria.redeem.paper.voucher.Voucher
import net.xalitoria.redeem.PendingReward
import net.xalitoria.redeem.StoredReward
import org.bukkit.entity.Player
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

/** A voucher as one player sees it: what they hold of it, and whether they can redeem it. */
class Entry(val voucher: Voucher, val holding: Holding, val status: Status)

/** A stored dynamic pending reward as one player sees it. */
class PendingEntry(val stored: StoredReward, val status: Status) {
    val syntheticId: String get() = "$PENDING_PREFIX${stored.id}"

    companion object {
        const val PENDING_PREFIX = "pending:"
    }
}

/**
 * What redeeming goes through. The database is the truth ([HoldingRepository.consume] and [PendingRewardRepository.claim]
 * are single guarded statements, so two servers cannot use the last voucher or claim the same pending reward twice), while
 * online players' holdings and pending rewards are cached in memory for menus and placeholders on region threads.
 */
class RedeemService(private val plugin: XaliRedeem) {
    /** The vouchers that are loaded, by name. A reload replaces the map. */
    @Volatile
    var vouchers: Map<String, Voucher> = emptyMap()

    val rewards = RewardRunner(plugin)

    private val holdings = ConcurrentHashMap<UUID, Map<String, Holding>>()
    private val pending = ConcurrentHashMap<UUID, List<StoredReward>>()
    private val pendingById = ConcurrentHashMap<Long, StoredReward>()

    /** What players who are not online here hold, as the database had it when it was last read in the background; for the placeholders. */
    private val offline = OfflineCache<UUID, Map<String, Holding>>(plugin.scope, { OFFLINE_MAX_AGE_MILLIS }, { player, e -> plugin.logger.warning("Could not read the vouchers of $player: ${e.message}") }) {
        HoldingRepository.of(it)
    }

    /**
     * Per-player token lock for in-flight redemptions. Only the owning operation releases its own token
     * (`busy.remove(id, token)`), so a disconnect + reconnect can never clear a new session's lock.
     */
    private val busy = ConcurrentHashMap<UUID, Any>()

    private fun acquireBusy(player: UUID): Any? = Any().takeIf { busy.putIfAbsent(player, it) == null }

    private fun releaseBusy(player: UUID, token: Any) {
        busy.remove(player, token)
    }

    private val msg get() = plugin.messageConfig.data

    // --- What a player holds -------------------------------------------------------------------------------

    fun holding(player: UUID, voucher: String): Holding = holdings[player]?.get(voucher) ?: Holding.NONE

    fun pendingOf(player: UUID): List<StoredReward> = pending[player].orEmpty()

    fun pendingById(id: Long): StoredReward? = pendingById[id]

    fun pendingCount(player: UUID): Int = pending[player]?.size ?: 0

    /**
     * Everything [player] holds, by voucher, for a placeholder: from memory for a player who is online here, and for anyone else what
     * the database held when it was last read in the background. Null until that first read is done.
     */
    fun held(player: UUID): Map<String, Holding>? = holdings[player] ?: offline.get(player)?.let { it.value ?: emptyMap() }

    /** Called on a timer: drops what was read of players who nobody has asked about lately. */
    fun sweep() = offline.sweep()

    private val cacheLock = Any()

    /** Reads both holdings and unclaimed pending rewards of [player] in a single DB transaction. Off the region thread. */
    suspend fun load(player: UUID) {
        val now = System.currentTimeMillis()
        val [read, records] = dbTransaction {
            of0(player) to listUnclaimed0(player, now)
        }
        val stored = records.map { it.toStoredReward() }
        // A player who left while it was read is not kept.
        synchronized(cacheLock) {
            if (plugin.server.getPlayer(player) != null) {
                holdings[player] = read
                val previous = pending.put(player, stored)
                previous?.forEach { pendingById.remove(it.id) }
                stored.forEach { pendingById[it.id] = it }
            }
        }
    }

    /** Reloads only voucher holdings for [player] (avoids re-reading and deserializing pending reward items). */
    suspend fun loadHoldings(player: UUID) {
        val read = HoldingRepository.of(player)
        synchronized(cacheLock) {
            if (plugin.server.getPlayer(player) != null) {
                holdings[player] = read
            }
        }
    }

    /** Reloads only unclaimed pending rewards for [player] (avoids re-reading voucher holdings). */
    suspend fun loadPending(player: UUID) {
        val stored = PendingRewardRepository.listUnclaimed(player).map { it.toStoredReward() }
        synchronized(cacheLock) {
            if (plugin.server.getPlayer(player) != null) {
                val previous = pending.put(player, stored)
                previous?.forEach { pendingById.remove(it.id) }
                stored.forEach { pendingById[it.id] = it }
            }
        }
    }

    /** A player who is online has changed, or may have changed, in the database (a give or take, perhaps on another server). */
    fun refresh(player: UUID) {
        offline.invalidate(player)
        if (holdings.containsKey(player) || plugin.server.getPlayer(player) != null) {
            plugin.scope.launch { runCatching { load(player) }.onFailure { plugin.logger.fail("Failed to read the vouchers of $player", it) } }
        }
    }

    /** Refreshes only voucher holdings for [player] after a holding mutation. */
    fun refreshHoldings(player: UUID) {
        offline.invalidate(player)
        if (holdings.containsKey(player) || plugin.server.getPlayer(player) != null) {
            plugin.scope.launch { runCatching { loadHoldings(player) }.onFailure { plugin.logger.fail("Failed to read the vouchers of $player", it) } }
        }
    }

    /** Refreshes only pending rewards for [player] after a pending reward mutation. */
    fun refreshPending(player: UUID) {
        if (pending.containsKey(player) || plugin.server.getPlayer(player) != null) {
            plugin.scope.launch { runCatching { loadPending(player) }.onFailure { plugin.logger.fail("Failed to read pending rewards of $player", it) } }
        }
    }

    fun forget(player: UUID) {
        synchronized(cacheLock) {
            holdings.remove(player)
            pending.remove(player)?.forEach { pendingById.remove(it.id) }
        }
        offline.invalidate(player)
    }

    /** How many vouchers + pending rewards [player] holds. */
    fun total(player: UUID): Int {
        val held = holdings[player]?.values?.sumOf { it.amount.toLong() } ?: 0L
        return (held + pendingCount(player).toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    // --- Can they redeem -----------------------------------------------------------------------------------

    fun status(player: Player, voucher: Voucher, now: Long = System.currentTimeMillis()): Status {
        heldStatus(holding(player.uniqueId, voucher.id), voucher, now)?.let { return it }
        for (condition in voucher.config.conditions) {
            if (!condition.test(player)) return Status.Blocked(msg.conditions.failure(plugin.filler, condition))
        }
        return Status.Ready
    }

    fun pendingStatus(player: Player, stored: StoredReward): Status {
        val needed = stored.reward.effectiveRequiredSlots()
        if (needed > 0 && freeSlots(player) < needed) {
            return Status.Blocked(msg.redeem.pendingNeedSpace(plugin.filler, needed, stored.reward.title))
        }
        return Status.Ready
    }

    /** What stands in the way of redeeming [voucher] given what is [held] of it: the rules that need no player. Null when nothing does. */
    private fun heldStatus(held: Holding, voucher: Voucher, now: Long): Status? {
        val max = voucher.config.maxRedemptions
        if (voucher.needsHeld && held.amount < 1) return Status.NotHeld
        if (max > 0 && held.redeemed >= max) return Status.LimitReached
        val cooldown = voucher.cooldown.inWholeMilliseconds
        if (cooldown > 0 && held.last > 0 && now < held.last + cooldown) return Status.Cooling(held.last + cooldown - now)
        return null
    }

    /**
     * [status] for a player who is not online, for a placeholder. The conditions of a voucher test a player (a permission, a world,
     * a placeholder), so they cannot be tested and are left out: what is told is what holding, the limit and the cooldown say.
     * Null until what the player holds has been read.
     */
    fun statusOf(player: UUID, voucher: Voucher, now: Long = System.currentTimeMillis()): Status? {
        val held = held(player) ?: return null
        return heldStatus(held[voucher.id] ?: Holding.NONE, voucher, now) ?: Status.Ready
    }

    /** How many vouchers a player who is not online is to see, by the same rules as [entries] but without the conditions; null until read. */
    fun visibleTo(player: UUID): Int? {
        val now = System.currentTimeMillis()
        val held = held(player) ?: return null
        return vouchers.values.count { voucher ->
            when (voucher.config.show) {
                Show.ALWAYS -> true
                Show.HELD -> voucher.free || (held[voucher.id]?.amount ?: 0) > 0
                Show.READY -> (heldStatus(held[voucher.id] ?: Holding.NONE, voucher, now)) == null
            }
        }
    }

    /** What [status] says, as the text of the menu and the list. */
    fun describe(status: Status): String = when (status) {
        Status.Ready -> msg.statuses.ready
        Status.NotHeld -> msg.statuses.notHeld
        Status.LimitReached -> msg.statuses.limitReached
        is Status.Cooling -> msg.statuses.cooling(plugin.filler, (status.remainingMillis + 999) / 1000)
        is Status.Blocked -> msg.statuses.blocked(plugin.filler, status.reason)
    }

    /** Lightweight count of vouchers visible to [player] (for `%xredeem_count%`) without building [Entry] objects or error messages. */
    fun visibleCount(player: Player): Int {
        val now = System.currentTimeMillis()
        val heldMap = holdings[player.uniqueId]
        var count = 0
        for (voucher in vouchers.values) {
            val shown = when (voucher.config.show) {
                Show.ALWAYS -> true
                Show.HELD -> voucher.free || (heldMap?.get(voucher.id)?.amount ?: 0) > 0
                Show.READY -> {
                    val held = heldMap?.get(voucher.id) ?: Holding.NONE
                    heldStatus(held, voucher, now) == null && voucher.config.conditions.all { it.test(player) }
                }
            }
            if (shown) count++
        }
        return count
    }

    /** The vouchers [player] is to see, by name: each one's `show` decides. */
    fun entries(player: Player): List<Entry> {
        val now = System.currentTimeMillis()
        val heldMap = holdings[player.uniqueId]
        return vouchers.values.mapNotNull { voucher ->
            val held = heldMap?.get(voucher.id) ?: Holding.NONE
            val status = status(player, voucher, now)
            val shown = when (voucher.config.show) {
                Show.ALWAYS -> true
                Show.HELD -> voucher.free || held.amount > 0
                Show.READY -> status == Status.Ready
            }
            if (shown) Entry(voucher, held, status) else null
        }
    }

    /** The dynamic pending rewards [player] holds. */
    fun pendingEntries(player: Player): List<PendingEntry> {
        val list = pendingOf(player.uniqueId)
        if (list.isEmpty()) return []
        var cachedFree = -1
        return list.map { stored ->
            val needed = stored.reward.effectiveRequiredSlots()
            val status = if (needed > 0) {
                if (cachedFree < 0) cachedFree = freeSlots(player)
                if (cachedFree < needed) Status.Blocked(msg.redeem.pendingNeedSpace(plugin.filler, needed, stored.reward.title)) else Status.Ready
            } else Status.Ready
            PendingEntry(stored, status)
        }
    }

    // --- Storing & claiming dynamic pending rewards --------------------------------------------------------

    /** Stores an ad-hoc [reward] for [player] in the database and notifies them if online. */
    suspend fun givePending(player: UUID, reward: PendingReward): Long {
        val record = PendingRecord.fromReward(player, reward, System.currentTimeMillis())
        val id = PendingRewardRepository.insert(record)
        debug("Stored pending reward #{0} ({1}) for {2} from {3}", id, reward.title, player, reward.source ?: "api")
        val online = plugin.server.getPlayer(player)
        if (online != null) {
            if (reward.notify) {
                online.scheduler.run(plugin, { online send msg.redeem.pendingReceived(plugin.filler, reward.title) }, null)
            }
            refreshPending(player)
        }
        return id
    }

    private enum class DeliveryState { DELIVERED, PRECHECK_FAILED, DELIVERY_ERROR }

    /** Claims a single pending reward [rewardId] for [player] with double-checked inventory space and atomic DB claim. */
    fun claimPending(player: Player, rewardId: Long, after: Runnable? = null): CompletableFuture<Boolean> {
        val future = CompletableFuture<Boolean>()
        if (!player.isOnline || !player.isConnected || player.isDead) {
            future.complete(false)
            return future
        }
        val cached = pendingById[rewardId]?.takeIf { it.player == player.uniqueId }
        if (cached != null && plugin.server.isOwnedByCurrentRegion(player)) {
            val needed = cached.reward.effectiveRequiredSlots()
            if (needed > 0 && freeSlots(player) < needed) {
                player send msg.redeem.pendingNeedSpace(plugin.filler, needed, cached.reward.title)
                after?.run()
                future.complete(false)
                return future
            }
        }
        val lock = acquireBusy(player.uniqueId)
        if (lock == null) {
            player send msg.redeem.busy
            future.complete(false)
            return future
        }
        plugin.scope.launch {
            var claimedRecord: PendingRecord? = null
            var lockReleased = false
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    val claimed = PendingRewardRepository.claim(player.uniqueId, rewardId, System.currentTimeMillis())
                    if (claimed == null) {
                        if (pending.containsKey(player.uniqueId)) runCatching { loadPending(player.uniqueId) }
                        lockReleased = true
                        onPlayer(player, lock, after, onRetired = { future.complete(false) }) {
                            player send msg.redeem.pendingNotFound
                            future.complete(false)
                        }
                        return@withContext
                    }
                    claimedRecord = claimed
                    val stored = claimed.toStoredReward()
                    if (pending.containsKey(player.uniqueId)) runCatching { loadPending(player.uniqueId) }
                    val state = deliverPending(player, stored)
                    if (state == DeliveryState.PRECHECK_FAILED) {
                        PendingRewardRepository.unclaim(player.uniqueId, claimed.id)
                        if (pending.containsKey(player.uniqueId)) runCatching { loadPending(player.uniqueId) }
                    }
                    future.complete(state == DeliveryState.DELIVERED)
                    releaseBusy(player.uniqueId, lock)
                    lockReleased = true
                    if (after != null && player.isOnline && player.isConnected) {
                        runCatching { player.scheduler.run(plugin, { after.run() }, null) }
                    }
                }
            } catch (e: Throwable) {
                plugin.logger.fail("Failed to claim pending reward #$rewardId for ${player.name}", e)
                val record = claimedRecord
                if (record != null) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                        runCatching { PendingRewardRepository.unclaim(player.uniqueId, record.id) }
                        if (pending.containsKey(player.uniqueId)) runCatching { loadPending(player.uniqueId) }
                    }
                }
                if (!lockReleased) {
                    releaseBusy(player.uniqueId, lock)
                    if (record == null) {
                        runCatching {
                            player.scheduler.run(plugin, {
                                player send msg.commands.unexpectedError
                                after?.run()
                            }, null)
                        }
                    }
                }
                future.complete(false)
            }
        }
        return future
    }

    private suspend fun deliverPending(player: Player, stored: StoredReward): DeliveryState {
        val needed = stored.reward.effectiveRequiredSlots()
        val done = kotlinx.coroutines.CompletableDeferred<DeliveryState>()
        val scheduled = runCatching {
            player.scheduler.run(plugin, {
                var deliveryStarted = false
                try {
                    if (!player.isOnline || !player.isConnected || player.isDead) {
                        done.complete(DeliveryState.PRECHECK_FAILED)
                    } else if (needed > 0 && freeSlots(player) < needed) {
                        player send msg.redeem.pendingNeedSpace(plugin.filler, needed, stored.reward.title)
                        done.complete(DeliveryState.PRECHECK_FAILED)
                    } else {
                        debug("{0} claims pending reward #{1} ({2})", player.name, stored.id, stored.reward.title)
                        deliveryStarted = true
                        rewards.runPending(player, stored.reward)
                        player send msg.redeem.redeemed(plugin.filler, stored.reward.title)
                        done.complete(DeliveryState.DELIVERED)
                    }
                } catch (e: Throwable) {
                    plugin.logger.fail("Failed to deliver pending reward #${stored.id} to ${player.name}", e)
                    if (deliveryStarted) runCatching { player send msg.commands.unexpectedError }
                    done.complete(if (deliveryStarted) DeliveryState.DELIVERY_ERROR else DeliveryState.PRECHECK_FAILED)
                }
            }, { done.complete(DeliveryState.PRECHECK_FAILED) })
        }.getOrNull()
        if (scheduled == null) return DeliveryState.PRECHECK_FAILED
        return done.await()
    }

    /** Claims as many ready pending rewards as fit in [player]'s inventory. */
    fun claimAllPending(player: Player, after: Runnable? = null) {
        if (!player.isOnline || !player.isConnected || player.isDead) return
        val lock = acquireBusy(player.uniqueId)
        if (lock == null) {
            player send msg.redeem.busy
            return
        }
        plugin.scope.launch {
            var claimedCount = 0
            try {
                val records = PendingRewardRepository.listUnclaimed(player.uniqueId)
                for (record in records) {
                    val needed = record.effectiveRequiredSlots()
                    val state = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                        if (!PendingRewardRepository.claimId(player.uniqueId, record.id, System.currentTimeMillis())) return@withContext null
                        val stored = try {
                            record.toStoredReward()
                        } catch (e: Exception) {
                            plugin.logger.fail("Failed to decode pending reward #${record.id} for ${player.name}", e)
                            PendingRewardRepository.unclaim(player.uniqueId, record.id)
                            return@withContext DeliveryState.PRECHECK_FAILED
                        }
                        val done = kotlinx.coroutines.CompletableDeferred<DeliveryState>()
                        val scheduled = runCatching {
                            player.scheduler.run(plugin, {
                                var started = false
                                try {
                                    if (!player.isOnline || !player.isConnected || player.isDead || (needed > 0 && freeSlots(player) < needed)) {
                                        done.complete(DeliveryState.PRECHECK_FAILED)
                                    } else {
                                        started = true
                                        rewards.runPending(player, stored.reward)
                                        done.complete(DeliveryState.DELIVERED)
                                    }
                                } catch (e: Throwable) {
                                    plugin.logger.fail("Failed to deliver pending reward #${record.id} to ${player.name}", e)
                                    done.complete(if (started) DeliveryState.DELIVERY_ERROR else DeliveryState.PRECHECK_FAILED)
                                }
                            }, { done.complete(DeliveryState.PRECHECK_FAILED) })
                        }.getOrNull()
                        if (scheduled == null) {
                            PendingRewardRepository.unclaim(player.uniqueId, record.id)
                            return@withContext DeliveryState.PRECHECK_FAILED
                        }
                        val outcome = done.await()
                        // NEVER unclaim once delivery started, or partial items/commands would be duplicated on retry.
                        if (outcome == DeliveryState.PRECHECK_FAILED) {
                            PendingRewardRepository.unclaim(player.uniqueId, record.id)
                        }
                        outcome
                    }
                    when (state) {
                        null -> continue
                        DeliveryState.DELIVERED -> claimedCount++
                        DeliveryState.PRECHECK_FAILED, DeliveryState.DELIVERY_ERROR -> break
                    }
                }
                if (pending.containsKey(player.uniqueId)) runCatching { loadPending(player.uniqueId) }
                val finalCount = claimedCount
                onPlayer(player, lock, after) {
                    if (finalCount > 0) player send msg.redeem.pendingClaimedAll(plugin.filler, finalCount)
                    else player send msg.redeem.pendingNoneReady
                }
            } catch (e: Throwable) {
                plugin.logger.fail("Failed to claim all pending rewards for ${player.name}", e)
                onPlayer(player, lock, after) { player send msg.commands.unexpectedError }
            }
        }
    }

    // --- Redeeming -----------------------------------------------------------------------------------------

    /**
     * Redeems the voucher (or `pending:<id>` dynamic reward) called [id] for [player], from their own thread, and tells
     * them how it went. [after] runs on their thread once it is over, whichever way it went (the menu draws itself again there).
     */
    fun redeem(player: Player, id: String, after: Runnable? = null) {
        if (!player.isOnline || !player.isConnected || player.isDead) return
        if (id.startsWith(PendingEntry.PENDING_PREFIX, ignoreCase = true)) {
            val rewardId = id.substring(PendingEntry.PENDING_PREFIX.length).toLongOrNull()
            if (rewardId == null) {
                player send msg.redeem.pendingNotFound
                after?.run()
                return
            }
            claimPending(player, rewardId, after)
            return
        }
        val voucher = vouchers[id.lowercase()]
        if (voucher == null) {
            player send msg.redeem.unknownVoucher(plugin.filler, id)
            after?.run()
            return
        }
        val refused = refusal(voucher, status(player, voucher))
        if (refused != null) {
            player send refused
            after?.run()
            return
        }
        val lock = acquireBusy(player.uniqueId)
        if (lock == null) {
            player send msg.redeem.busy
            return
        }
        val now = System.currentTimeMillis()
        plugin.scope.launch {
            var lockReleased = false
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    val outcome = HoldingRepository.consume(
                        player.uniqueId, voucher.id, voucher.needsHeld,
                        voucher.cooldown.inWholeMilliseconds, voucher.config.maxRedemptions, now,
                    )
                    // Brought up to date whatever happened: the database may know better than the memory did.
                    if (holdings.containsKey(player.uniqueId)) runCatching { loadHoldings(player.uniqueId) }
                    if (outcome !is Consume.Done) {
                        lockReleased = true
                        onPlayer(player, lock, after) { player send turnedAway(voucher, outcome) }
                        return@withContext
                    }
                    val state = deliverVoucher(player, voucher)
                    if (state == DeliveryState.PRECHECK_FAILED) {
                        HoldingRepository.refund(player.uniqueId, voucher.id, voucher.needsHeld, outcome.previousLast, now)
                        if (holdings.containsKey(player.uniqueId)) runCatching { loadHoldings(player.uniqueId) }
                    }
                    releaseBusy(player.uniqueId, lock)
                    lockReleased = true
                    if (after != null && player.isOnline && player.isConnected) {
                        runCatching { player.scheduler.run(plugin, { after.run() }, null) }
                    }
                }
            } catch (e: Throwable) {
                plugin.logger.fail("Failed to redeem ${voucher.id} for ${player.name}", e)
                if (!lockReleased) {
                    onPlayer(player, lock, after) { player send msg.commands.unexpectedError }
                }
            }
        }
    }

    /** What to tell a player whose redeem the database refused ([outcome] is not [Consume.Done]). */
    private fun turnedAway(voucher: Voucher, outcome: Consume): String = when (outcome) {
        is Consume.Done, Consume.NoneHeld -> msg.redeem.notHeld(plugin.filler, voucher.name)
        Consume.LimitReached -> msg.redeem.limitReached(plugin.filler, voucher.name)
        is Consume.Cooling -> msg.redeem.cooling(plugin.filler, voucher.name, (outcome.remainingMillis + 999) / 1000)
    }

    /** What to tell a player whose [status] does not allow redeeming [voucher]; null when it does. */
    private fun refusal(voucher: Voucher, status: Status): String? = when (status) {
        Status.Ready -> null
        Status.NotHeld -> msg.redeem.notHeld(plugin.filler, voucher.name)
        Status.LimitReached -> msg.redeem.limitReached(plugin.filler, voucher.name)
        is Status.Cooling -> msg.redeem.cooling(plugin.filler, voucher.name, (status.remainingMillis + 999) / 1000)
        is Status.Blocked -> status.reason
    }

    /**
     * The voucher has been used up; gives what it is for on the player's thread. Re-checks conditions first;
     * returns [DeliveryState.PRECHECK_FAILED] only when delivery never started so the caller can safely refund.
     */
    private suspend fun deliverVoucher(player: Player, voucher: Voucher): DeliveryState {
        val done = kotlinx.coroutines.CompletableDeferred<DeliveryState>()
        val scheduled = runCatching {
            player.scheduler.run(plugin, {
                var deliveryStarted = false
                try {
                    if (!player.isOnline || !player.isConnected || player.isDead) {
                        done.complete(DeliveryState.PRECHECK_FAILED)
                        return@run
                    }
                    val blocked = voucher.config.conditions.firstOrNull { !it.test(player) }
                    if (blocked != null) {
                        player send msg.redeem.interrupted(plugin.filler, voucher.name)
                        player send msg.conditions.failure(plugin.filler, blocked)
                        done.complete(DeliveryState.PRECHECK_FAILED)
                    } else {
                        debug("{0} redeems {1}", player.name, voucher.id)
                        deliveryStarted = true
                        rewards.run(player, voucher)
                        player send msg.redeem.redeemed(plugin.filler, voucher.name)
                        done.complete(DeliveryState.DELIVERED)
                    }
                } catch (e: Throwable) {
                    plugin.logger.fail("Failed to give the rewards of ${voucher.id} to ${player.name}", e)
                    if (deliveryStarted) runCatching { player send msg.commands.unexpectedError }
                    done.complete(if (deliveryStarted) DeliveryState.DELIVERY_ERROR else DeliveryState.PRECHECK_FAILED)
                }
            }, { done.complete(DeliveryState.PRECHECK_FAILED) })
        }.getOrNull()
        if (scheduled == null) return DeliveryState.PRECHECK_FAILED
        return done.await()
    }

    /** Runs [task] on the player's thread, then [after]; always releases [lock] and notifies [onRetired] if they have left. */
    private fun onPlayer(player: Player, lock: Any, after: Runnable?, onRetired: () -> Unit = {}, task: () -> Unit) {
        val scheduled = runCatching {
            player.scheduler.run(
                plugin,
                {
                    try {
                        task()
                    } finally {
                        after?.run()
                        releaseBusy(player.uniqueId, lock)
                    }
                },
                {
                    releaseBusy(player.uniqueId, lock)
                    onRetired()
                },
            )
        }.getOrNull()
        if (scheduled == null) {
            releaseBusy(player.uniqueId, lock)
            onRetired()
        }
    }

    private fun freeSlots(player: Player): Int = player.inventory.storageContents.count { it == null || it.isEmpty }

    private companion object {
        const val OFFLINE_MAX_AGE_MILLIS = 30_000L
    }
}
