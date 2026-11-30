# Architecture

## Module Overview

| Package | Side | Responsibility |
| --- | --- | --- |
| `codes.honor.cobblemonballlauncher` | Both | Mod entrypoint (`CobblemonBallLauncher`), resource IDs (`Ids`), and fault-isolating error guard (`Guard`). |
| `codes.honor.cobblemonballlauncher.ammo` | Both | Weapon and Poké Ball eligibility, `AmmoMode` routing, single-roll ammo consumption, and `Crescendo of Bolts` reload handling. |
| `codes.honor.cobblemonballlauncher.ballistics` | Both | Pure stat formulas (`BallisticsMath`), weapon/attribute inspection (`WeaponStatResolver`), shot-token deduplication (`LaunchedBallTracker`), and entity velocity application (`BallLauncherHooks`). |
| `codes.honor.cobblemonballlauncher.compat` | Both | Cobblemon `THROWN_POKEBALL_HIT`, `POKEMON_CATCH_RATE`, and `POKEMON_CAPTURED` event listeners (`CobblemonCaptureHook`). |
| `codes.honor.cobblemonballlauncher.registry` | Both | `SHOT_TOKEN` item `DataComponentType` and `AMMO_MODE` player `AttachmentType` registrations. |
| `codes.honor.cobblemonballlauncher.network` | Both | Optional NeoForge 1.21.1 `CustomPacketPayload` synchronization for `AmmoMode`. |
| `codes.honor.cobblemonballlauncher.command` | Both | `/balllauncher` mode and weapon-inspection Brigadier commands. |
| `codes.honor.cobblemonballlauncher.advancement` | Both | Custom `cobblemon_ball_launcher:launched_capture` `SimpleCriterionTrigger`. |
| `codes.honor.cobblemonballlauncher.config` | Both | `CommonConfig` and `ClientConfig` `ModConfigSpec` definitions. |
| `codes.honor.cobblemonballlauncher.mixin` | Both | Java Mixins on `ProjectileWeaponItem`, `BowItem`, `CrossbowItem`, `ItemStack`, and `EmptyPokeBallEntity`. |
| `codes.honor.cobblemonballlauncher.client` | Client | `@Mod(dist = [Dist.CLIENT])` entrypoint, keybind handling, weapon tooltip stats, and hotbar next-ammo HUD overlay. |

## Key Design Decisions

### 1. Native Player-Owned `EmptyPokeBallEntity`

Every launcher shot spawns Cobblemon's `EmptyPokeBallEntity` with the firing `Player` set as owner. Downstream listeners in Cobblemon, Tim Core, CobbleSafari, Asymmetric Battles, Fight or Flight Reborn, and server KubeJS scripts observe the exact class and owner UUID that a hand throw produces.

### 2. Single Server Consumption Roll and Persistent Shot Tokens

`BallAmmoHooks.drawBallAmmo` executes one consumption roll per shot on `ServerLevel` and attaches a `LaunchedBallToken` (`SHOT_TOKEN` data component) to the drawn `ItemStack`. Crossbows store that component inside `DataComponents.CHARGED_PROJECTILES` across chunk unloads, inventory transfers, and server restarts. Conserved or creative shots also carry `DataComponents.INTANGIBLE_PROJECTILE` and stamp `cobblemon_ball_launcher:non_recoverable` onto the spawned `EmptyPokeBallEntity`. `EmptyPokeBallEntityMixin` overrides `spawnAtLocation(ItemStack, float)` to suppress item drops from both `drop()` and `onHitBlock()` when `non_recoverable` is true.

### 3. Multi-Projectile and Repeater Safety

- **`Multishot`** — `drawBallAmmo` clamps projectile count to `1` for Poké Ball ammo and sets `stabilized = true`, blending shot trajectory toward the player's view vector on `EntityJoinLevelEvent`.
- **Modded multi-shot bows (such as Twilight Forest `TripleBowItem`)** — `LaunchedBallTracker.claimShotId` records each `shotId` in a bounded LRU set. Secondary copies synthesized inside a modded bow's firing loop are flagged `cosmetic_dud` and canceled in `EntityJoinLevelEvent` before entering the world.
- **Legacy modded bows** — `ItemStackMixin` tracks whether a bow's `releaseUsing` drew a Poké Ball without calling `ProjectileWeaponItem.createProjectile`. If a modded bow spawns a fallback `AbstractArrow` instead, `EntityJoinLevelEvent` cancels that arrow and `ItemStackMixin` fires the `EmptyPokeBallEntity`.
- **Apothic Enchanting `Crescendo of Bolts`** — `CrossbowItemMixin` (`priority = 1100`) runs immediately after Apothic's `reloadFromCrescendoCharge` hook. When Crescendo clones an already-claimed Poké Ball into `CHARGED_PROJECTILES`, `postCrescendoShootReload` replaces it with a freshly drawn Poké Ball from the player's inventory (applying the half-rate save roll) or clears the remaining Crescendo charges when out of balls.

### 4. Dynamic Registry Integration Without Hard Coupling

Optional attributes (`apothic_attributes:draw_speed`, `arrow_velocity`, `arrow_damage`, `projectile_damage`), enchantments (`apothic_enchanting:endless_quiver`), and data components (`apothic_enchanting:crescendo_shots`, `crescendo_projectiles`) resolve dynamically through `BuiltInRegistries`. The mod compiles and runs with Cobblemon alone while integrating automatically when Apotheosis and Supplementaries are installed.
