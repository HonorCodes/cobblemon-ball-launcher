# Architecture

## Module Overview

| Package | Side | Responsibility |
| --- | --- | --- |
| `codes.honor.cobblemonballlauncher` | Both | Mod entrypoint (`CobblemonBallLauncher`), resource IDs (`Ids`), and fault-isolating error guard (`Guard`). |
| `codes.honor.cobblemonballlauncher.ammo` | Both | Weapon and Poké Ball eligibility, offhand-ball override routing, offhand throw blocking, single-roll ammo consumption, and `Crescendo of Bolts` reload handling. |
| `codes.honor.cobblemonballlauncher.ballistics` | Both | Pure stat formulas (`BallisticsMath`), weapon/attribute inspection (`WeaponStatResolver`), vanilla `CustomData` shot-token persistence (`ShotTokenStorage`), shot-token deduplication (`LaunchedBallTracker`), and entity velocity application (`BallLauncherHooks`). |
| `codes.honor.cobblemonballlauncher.compat` | Both | Cobblemon `THROWN_POKEBALL_HIT`, `POKEMON_CATCH_RATE`, and `POKEMON_CAPTURED` event listeners (`CobblemonCaptureHook`). |
| `codes.honor.cobblemonballlauncher.event` | Both | NeoForge `LivingGetProjectileEvent`, `PlayerInteractEvent.RightClickItem`, `EntityJoinLevelEvent`, and command listeners. |
| `codes.honor.cobblemonballlauncher.command` | Both | `/balllauncher inspect` Brigadier command with server-side English fallbacks. |
| `codes.honor.cobblemonballlauncher.advancement` | Both | Server-side `cobblemon_ball_launcher:launched_capture` `SimpleCriterionTrigger` (`Registries.TRIGGER_TYPE`, unsynced). |
| `codes.honor.cobblemonballlauncher.config` | Both | `CommonConfig` and `ClientConfig` `ModConfigSpec` definitions. |
| `codes.honor.cobblemonballlauncher.mixin` | Both | Java Mixins on `ProjectileWeaponItem`, `CrossbowItem`, `ItemStack`, `PokeBallItem`, and `EmptyPokeBallEntity`. |
| `codes.honor.cobblemonballlauncher.client` | Client | `@Mod(dist = [Dist.CLIENT])` entrypoint, Config GUI factory, weapon tooltip stats, and hotbar next-ammo HUD overlay. |

## Key Design Decisions

### 1. Zero Synced Registries and Network Handshake Safety

The mod registers zero items, blocks, entities, attributes, data components, synced attachments, or custom network payloads. The only registered entry is `cobblemon_ball_launcher:launched_capture` in `Registries.TRIGGER_TYPE`, which NeoForge keeps server-only (`doesSync() == false`). Clients without the mod can connect to a server running the mod without registry or channel disconnects. Installing the jar on both client and server enables client-side 0-arrow bow/crossbow charging prediction, client-side offhand throw blocking without arm-swing flicker, weapon ballistics tooltips, and the HUD next-ammo indicator.

### 2. Offhand Poké Ball Override and Hand-Throw Guard

Poké Balls load only from the player's offhand when firing a launcher weapon in the mainhand. `ProjectileWeaponItemMixin` and `CrossbowItemMixin` extend only `getSupportedHeldProjectiles`, leaving `getAllSupportedProjectiles` untouched so inventory scans never pull Poké Balls from hotbar or backpack slots. `LauncherEvents.onGetProjectile` runs at `EventPriority.LOWEST` on `LivingGetProjectileEvent` so an offhand Poké Ball overrides arrows from inventory, Supplementaries Quivers, and third-party quiver mods. While `preventOffhandBallThrowWithRangedWeapon` is enabled (default `true`), both `PlayerInteractEvent.RightClickItem` (`EventPriority.HIGHEST`) and `PokeBallItemMixin` block offhand `PokeBallItem.use` whenever the player holds any ranged weapon in their mainhand.

### 3. Native Player-Owned `EmptyPokeBallEntity`

Every launcher shot spawns Cobblemon's `EmptyPokeBallEntity` with the firing `Player` set as owner. Downstream listeners in Cobblemon, Tim Core, CobbleSafari, Asymmetric Battles, Fight or Flight Reborn, and server KubeJS scripts observe the exact class and owner UUID that a hand throw produces.

### 4. Single Server Consumption Roll and Vanilla `CustomData` Shot Tokens

`BallAmmoHooks.drawBallAmmo` executes one consumption roll per shot on `ServerLevel` and writes a `LaunchedBallToken` into vanilla `DataComponents.CUSTOM_DATA` via `ShotTokenStorage`. Crossbows persist that component inside `DataComponents.CHARGED_PROJECTILES` across chunk unloads, inventory transfers, and server restarts without adding a modded `DataComponentType`. Conserved or creative shots also carry `DataComponents.INTANGIBLE_PROJECTILE` and stamp `cobblemon_ball_launcher:non_recoverable` onto the spawned `EmptyPokeBallEntity`. `EmptyPokeBallEntityMixin` overrides `spawnAtLocation(ItemStack, float)` to suppress item drops from both `drop()` and `onHitBlock()` when `non_recoverable` is true.

### 5. Multi-Projectile and Repeater Safety

- **`Multishot`** — `drawBallAmmo` clamps projectile count to `1` for Poké Ball ammo and sets `stabilized = true`, blending shot trajectory toward the player's view vector on `EntityJoinLevelEvent`.
- **Modded multi-shot bows (such as Twilight Forest `TripleBowItem`)** — `LaunchedBallTracker.claimShotId` records each `shotId` in a bounded LRU set. Secondary copies synthesized inside a modded bow's firing loop are flagged `cosmetic_dud` and canceled in `EntityJoinLevelEvent` before entering the world.
- **Legacy modded bows** — `ItemStackMixin` tracks whether a bow's `releaseUsing` drew a Poké Ball without calling `ProjectileWeaponItem.createProjectile`. If a modded bow spawns a fallback `AbstractArrow` instead, `EntityJoinLevelEvent` cancels that arrow and `ItemStackMixin` fires the `EmptyPokeBallEntity`.
- **Apothic Enchanting `Crescendo of Bolts`** — `CrossbowItemMixin` (`priority = 1100`) runs immediately after Apothic's `reloadFromCrescendoCharge` hook. When Crescendo clones an already-claimed Poké Ball into `CHARGED_PROJECTILES`, `postCrescendoShootReload` replaces it with a freshly drawn Poké Ball from the player's offhand (applying the half-rate save roll) or clears the remaining Crescendo charges when the offhand no longer holds that Poké Ball.
