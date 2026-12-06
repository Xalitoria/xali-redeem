# XaliRedeem Public API

`redeem/api` (`net.xalitoria.redeem:api`) exposes only JDK and Bukkit types via Bukkit's `ServicesManager`.

```kotlin
val redeem = XaliRedeemApi.find() ?: return

// Grant a configured static voucher
redeem.giveVoucher(player.uniqueId, "starter", 1)

// Hand off an ad-hoc overflow reward
val reward = PendingReward.builder("&dCrate Overflow")
    .addDescription("&7Your inventory was full.")
    .addItem(itemStack)
    .source("myplugin:loot")
    .build()

redeem.giveReward(player.uniqueId, reward)
```
