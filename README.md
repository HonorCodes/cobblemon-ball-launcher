# Cobblemon Ball Launcher

**Cobblemon Ball Launcher** is a NeoForge 1.21.1 addon for Cobblemon 1.8.x that lets players launch Poké Balls from vanilla and modded bows and crossbows. Hold any Poké Ball in your offhand and fire with your mainhand weapon — the offhand Poké Ball overrides all arrows while held, and swapping it out returns your weapon to normal arrow combat immediately.

## Features

- **Offhand ball override** — Hold the Poké Ball you want to fire in your offhand and shoot with a bow or crossbow in your mainhand. While a Poké Ball is in your offhand, it overrides inventory arrows, equipped Supplementaries Quivers, and creative default arrows. Swap the Poké Ball out of your offhand to fire arrows again.
- **Offhand hand-throw guard** — Prevents Poké Balls held in the offhand from being hand-thrown while holding any ranged weapon in the mainhand (`preventOffhandBallThrowWithRangedWeapon = true` by default, configurable in settings).
- **Broad weapon support** — Works with vanilla Bows, Crossbows, and modded `ProjectileWeaponItem` weapons that fire arrows (such as Allthemodium, Mekanism, Aether, Deep Aether, Twilight Forest, Cataclysm, and Iron's Spells).
- **Native Cobblemon capture entity** — Spawns Cobblemon's player-owned `EmptyPokeBallEntity` so Safari rules, Tim Core protections, boss reservations, quests, and Pokédex events run unchanged.
- **Velocity scaling** — Scales ball speed from bow draw ratio, weapon shot velocity, `Quick Charge`, and `apothic_attributes:draw_speed` and `apothic_attributes:arrow_velocity`. Preserves each Poké Ball's own `throwPower` ratio (such as Heavy Ball and Ancient Jet Ball).
- **Damage-to-catch-rate scaling** — Converts full-draw weapon damage (`Power`, modded bow `customArrow` base damage, `apothic_attributes:arrow_damage`, and `apothic_attributes:projectile_damage`) into a bounded logarithmic catch-rate multiplier (`1.00x` to `2.50x` by default).
- **Marksman longshot bonus** — Grants up to `+15%` extra catch rate on hits between 24 and 56 blocks from the launch position, within the global multiplier cap.
- **Half-rate ammo conservation** — Divides arrow non-consumption chance by `2.0`. `Endless Quiver` (`100%` arrow save) gives a `50%` chance not to spend any non-guaranteed Poké Ball. Vanilla `Infinity` gives a `50%` chance on basic 1x Poké Balls (`#cobblemon_ball_launcher:basic_balls`).
- **Anti-duplication guarantees** — Free or conserved shots never drop a recoverable Poké Ball on block impact or canceled capture. `Multishot` fires one stabilized Poké Ball with reduced spread instead of spawning duplicate balls. `Crescendo of Bolts` reloads real Poké Balls from your offhand per shot.
- **Tooltips, HUD, and advancements** — Weapon tooltips display live ballistics, a compact HUD indicator shows the queued projectile next to the hotbar, and three advancements branch from `Adventure -> Take Aim`: *Ready, Aim, Catch!*, *Lucky Quiver*, and *Marksman Trainer*.

## Stat Formulas

### Launch Velocity

$$v_{\text{ball}} = \text{clamp}\!\left(2.25 \times \frac{v_{\text{weapon}}}{3.0} \times m_{\text{arrowVel}} \times \left(1 + 0.25(\text{drawSpeed} - 1)\right) \times \frac{p_{\text{ball}}}{1.25},\; 0.35,\; 6.50\right)$$

### Catch-Rate Multiplier

$$M_{\text{catch}}(D) = \text{clamp}\!\left(1.0 + 0.50 \cdot \ln\!\left(1 + \frac{\max(0, D - 4.0)}{6.0}\right),\; 1.00,\; 2.50\right)$$

Uncharged tap shots ($D \le 4.0$) receive `1.00x`. A full-draw vanilla bow ($D = 6.0$) receives `1.14x`, a `Power V` bow ($D = 13.5$) receives `1.47x`, and high-tier Apotheosis bows approach the `2.50x` ceiling.

### Ball Conservation

$$P(\text{save ball}) = \min\!\left(0.50,\; \frac{P(\text{save arrow})}{2.0}\right)$$

## Commands

- `/balllauncher inspect` — Print the computed ball speed, catch multiplier, save chances, and queued ammo for the launcher weapon in your main hand.

## Datapack Item Tags

- `#cobblemon_ball_launcher:launchers` — Extra ranged weapons enabled as ball launchers.
- `#cobblemon_ball_launcher:excluded_weapons` — Ranged weapons excluded from ball launching (defaults to `ars_nouveau:spell_bow` and `ars_nouveau:spell_crossbow`).
- `#cobblemon_ball_launcher:excluded_balls` — Poké Balls excluded from launcher ammo.
- `#cobblemon_ball_launcher:basic_balls` — Basic 1x Poké Balls eligible for vanilla `Infinity` conservation.
- `#cobblemon_ball_launcher:never_save_balls` — Poké Balls excluded from ammo-conservation rolls (`Master Ball`, `Ancient Origin Ball`, `Cherish Ball`, `reverie:ultimate_ball`).

## Configuration

Common settings (including `preventOffhandBallThrowWithRangedWeapon`) write to `config/cobblemon_ball_launcher-common.toml`. Client HUD and tooltip settings write to `config/cobblemon_ball_launcher-client.toml`. Both appear in the in-game NeoForge Mods configuration menu.

## Building

1. Install JDK 21.
2. Run `./gradlew build` from the repository root.
3. Find the built jar in `build/libs/`.

## License

Released under the [Mozilla Public License 2.0](LICENSE). See [CREDITS.md](CREDITS.md) for dependency notices.

## Disclaimer

Cobblemon Ball Launcher is an unofficial addon. It is not affiliated with or endorsed by the Cobblemon team, The Pokémon Company, Nintendo, Game Freak or Creatures. Pokémon is a trademark of Nintendo, Creatures and Game Freak.
