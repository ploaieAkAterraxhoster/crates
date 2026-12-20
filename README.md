# Crates (TerraxSMP)

Plugin name must stay `Crates`: TerraxSpawn reads `plugins/Crates/crates.yml` for its podiums.

## Build
Push this folder to a GitHub repo -> Actions -> "Build" -> download the `Crates` artifact (Crates-1.0.0.jar).
Or locally: `mvn package` (Java 21).

## Install
1. Put Crates-1.0.0.jar in `plugins/`, restart.
2. Run `/spawnbuild structures` so TerraxSpawn rebuilds the podiums with the new crate names.

## Commands (permission crates.admin)
- `/crates` - menu (left-click: choose a reward with 1 key, right-click: preview). Keys are stored on the player, not items.
- `/crates keys [player]` - show keys
- `/crates takeKey <player> <crate> [amount]`
- `/crates giveKey <player> <crate> [amount]` - crates: venom, rift, nova, solar, glacier
- `/crates giveItem <player> <voucher|pickaxe|shovel|sellaxe> [crate]`
- `/crates reload`

## DonutCore milestones (plugins/DonutCore/config.yml)
Old keys no longer exist, so point them at the new crates:
```yaml
milestones:
  key-command:
    rare: "crates giveKey %player% venom %amount%"
    spawner: "crates giveKey %player% rift %amount%"
    apex: "crates giveKey %player% nova %amount%"
    core: "crates giveKey %player% solar %amount%"
```
