# Architecture

## Module Overview

| Package | Side | Responsibility |
| --- | --- | --- |
| `codes.honor.cobblemonballlauncher` | Both | Mod entrypoint (`CobblemonBallLauncher`), resource IDs (`Ids`), and fault-isolating error guard (`Guard`). |
| `codes.honor.cobblemonballlauncher.ammo` | Both | Weapon and Poké Ball eligibility, offhand-ball override routing, offhand throw blocking, single-roll ammo consumption, and `Crescendo of Bolts` reload handling. |
| `codes.honor.cobblemonballlauncher.ballistics` | Both | Pure stat formulas (`BallisticsMath`), weapon/attribute inspection (`WeaponStatResolver`), shot-token deduplication (`LaunchedBallTracker`), and entity velocity application (`BallLauncherHooks`). |
| `codes.honor.cobblemonballlauncher.compat` | Both | Cobblemon `THROWN_POKEBALL_HIT`, `POKEMON_CATCH_RATE`, and `POKEMON_CAPTURED` event listeners (`CobblemonCaptureHook`). |
| `codes.honor.cobblemonballlauncher.registry` | Both | `SHOT_TOKEN` item `DataComponentType` registration. |
| `codes.honor.cobblemonballlauncher.event` | Both | NeoForge `LivingGetProjectileEvent`, `PlayerInteractEvent.RightClickItem`, `EntityJoinLevelEvent`, and command listeners. |
| `codes.honor.cobblemonballlauncher.command` | Both | `/balllauncher inspect` Brigadier command. |
| `codes.honor.cobblemonballlauncher.advancement` | Both | Custom `cobblemon_ball_launcher:launched_capture` `SimpleCriterionTrigger`. |
| `codes.honor.cobblemonballlauncher.config` | Both | `CommonConfig` and `ClientConfig` `ModConfigSpec` definitions. |
| `codes.honor.cobblemonballlauncher.mixin` | Both | Java Mixins on `ProjectileWeaponItem`, `CrossbowItem`, `ItemStack`, `PokeBallItem`, and `EmptyPokeBallEntity`. |
| `codes.honor.cobblemonballlauncher.client` | Client | `@Mod(dist = [Dist.CLIENT])` entrypoint, Config GUI factory, weapon tooltip stats, and hotbar next-ammo HUD overlay. |

## Key Design Decisions

### 1. Offhand Poké Ball Override and Hand-Throw Guard

Poké Balls load only from the player's offhand when firing a launcher weapon in the mainhand. `ProjectileWeaponItemMixin` and `CrossbowItemMixin` extend only `getSupportedHeldProjectiles`, leaving `getAllSupportedProjectiles` untouched so inventory scans never pull Poké Balls from hotbar or backpack slots. `LauncherEvents.onGetProjectile` runs at `EventPriority.LOWEST` on `LivingGetProjectileEvent` so an offhand Poké Ball overrides arrows from inventory, Supplementaries Quivers, and third-party quiver mods. While `preventOffhandBallThrowWithRangedWeapon` is enabled (default `true`), both `PlayerInteractEvent.RightClickItem` (`EventPriority.HIGHEST`) and `PokeBallItemMixin` block offhand `PokeBallItem.use` whenever the player holds any ranged weapon in their mainhand.

### 2. Native Player-Owned `EmptyPokeBallEntity`

Every launcher shot spawns Cobblemon's `EmptyPokeBallEntity` with the firing `Player` set as owner. Downstream listeners in Cobblemon, Tim Core, CobbleSafari, Asymmetric Battles, Fight or Flight Reborn, and server KubeJS scripts observe the exact class and owner UUID that a hand throw produces.

### 3. Single Server Consumption Roll and Persistent Shot Tokens

`BallAmmoHooks.drawBallAmmo` executes one consumption roll per shot on `ServerLevel` and attaches a `LaunchedBallToken` (`SHOT_TOKEN` data component) to the drawn `ItemStack`. Crossbows store that component inside `DataComponents.CHARGED_PROJECTILES` across chunk unloads, inventory transfers, and server restarts. Conserved or creative shots also carry `DataComponents.INTANGIBLE_PROJECTILE` and stamp `cobblemon_ball_launcher:non_recoverable` onto the spawned `EmptyPokeBallEntity`. `EmptyPokeBallEntityMixin` overrides `spawnAtLocation(ItemStack, float)` to suppress item drops from both `drop()` and `onHitBlock()` when `non_recoverable` is true.

### 4. Multi-Projectile and Repeater Safety

- **`Multishot`** — `drawBallAmmo` clamps projectile count to `1` for Poké Ball ammo and sets `stabilized = true`, blending shot trajectory toward the player's view vector on `EntityJoinLevelEvent`.
- **Modded multi-shot bows (such as Twilight Forest `TripleBowItem`)** — `LaunchedBallTracker.claimShotId` records each `shotId` in a bounded LRU set. Secondary copies synthesized inside a modded bow's firing loop are flagged `cosmetic_dud` and canceled in `EntityJoinLevelEvent` before entering the world.
- **Legacy modded bows** — `ItemStackMixin` tracks whether a bow's `releaseUsing` drew a Poké Ball without calling `ProjectileWeaponItem.createProjectile`. If a modded bow spawns a fallback `AbstractArrow` instead, `EntityJoinLevelEvent` cancels that arrow and `ItemStackMixin` fires the `EmptyPokeBallEntity`.
- **Apothic Enchanting `Crescendo of Bolts`** — `CrossbowItemMixin` (`priority = 1100`) runs immediately after Apothic's `reloadFromCrescendoCharge` hook. When Crescendo clones an already-claimed Poké Ball into `CHARGED_PROJECTILES`, `postCrescendoShootReload` replaces it with a freshly drawn Poké Ball from the player's offhand (applying the half-rate save roll) or clears the remaining Crescendo charges when the offhand no longer holds that Poké Ball.

### 5. Dynamic Registry Integration Without Hard Coupling

Optional attributes (`apothic_attributes:draw_speed`, `arrow_velocity`, `arrow_damage`, `projectile_damage`), enchantments (`apothic_enchanting:endless_quiver`), and data components (`apothic_enchanting:crescendo_shots`, `crescendo_projectiles`) resolve dynamically through `BuiltInRegistries`. The mod compiles and runs with Cobblemon alone while integrating automatically when Apotheosis and Supplementaries are installed.
