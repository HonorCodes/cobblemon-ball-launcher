# Cobblemon Ball Launcher

Fire Poké Balls from vanilla and modded bows and crossbows on NeoForge 1.21.1.

Put the Poké Ball you want to shoot in your **offhand**, hold your bow or crossbow in your **mainhand**, and fire. While a Poké Ball is in your offhand, it overrides your arrows. Swap it out and you're right back to shooting arrows.

## Mechanics

- **Ball speed**: Scales with bow draw charge, weapon projectile speed, `Quick Charge`, and Apotheosis draw speed / arrow velocity stats. Heavy Balls still fly heavier; Feather, Wing, and Jet Balls still fly faster.
- **Catch rate**: Scales with your weapon's full-draw damage (`Power`, modded bow base damage, and Apotheosis arrow/projectile damage), up to `2.5x` by default, with a small bonus on long shots past 24 blocks. Uncharged tap-shots get no bonus.
- **Ammo saving**: Arrow-saving effects apply at half strength (`chance / 2`). `Endless Quiver` gives a 50% chance not to consume your ball; vanilla `Infinity` gives 50% on standard 1x Poké Balls. Guaranteed-catch balls like Master Balls are never duplicated, and saved shots never drop an item on a miss.
- **Offhand safety**: Blocks accidental hand-throws from your offhand while holding a ranged weapon. Enabled by default in settings.
- **Draw visuals, HUD & tooltips**: Optional on the client. Clients with the mod installed see the queued Poké Ball drawn back on the bowstring or loaded on the crossbow instead of an arrow, plus a hotbar ammo indicator and launcher stats on weapon tooltips.

## Requirements & Compatibility

Requires **Minecraft 1.21.1** (NeoForge), **[Cobblemon](https://modrinth.com/mod/cobblemon) 1.8.x**, and **[Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge)**. Works out of the box with modded bows and crossbows, Supplementaries Quivers, and Apotheosis (`Endless Quiver`, `Crescendo of Bolts`, and ranged attributes).

## Configuration

Config files generate at `config/cobblemon_ball_launcher-common.toml` and `config/cobblemon_ball_launcher-client.toml`, and can also be edited in-game from the NeoForge **Mods** menu.

## License

Released under the [Mozilla Public License 2.0](LICENSE).

## Disclaimer

Cobblemon Ball Launcher is an unofficial addon. It is not affiliated with or endorsed by the Cobblemon team, The Pokémon Company, Nintendo, Game Freak or Creatures. Pokémon is a trademark of Nintendo, Creatures and Game Freak.
