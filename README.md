# AdvancedZombie

AdvancedZombie is a Paper plugin that enhances zombie AI and combat. Zombies pathfind intelligently, break blocks to create shortcuts when needed, dig up or down to reach players, cooperate when digging in groups, and can be configured with a set of combat abilities.

## Requirements

- Paper `26.4.1`
- Java `25`
- Gradle (wrapper included)

## Installation

1. Build the plugin:

   ```bash
   ./gradlew build
   ```

2. Copy `build/libs/AdvancedZombie-1.0.0.jar` into your server's `plugins/` directory.
3. Start the server once to generate the configuration files.

## Features

### Zombie AI

- Single Paper `Goal` per zombie, coordinated by a shared goal manager.
- Pure Java A* pathfinding with a `WorldView` snapshot abstraction.
- Two-pass planning:
  1. Tries normal movement first (walk, jump, fall, including diagonal movement). If a normal route to the player exists, the zombie uses it and does not break blocks.
  2. If no normal route exists, plans with block-breaking rules: horizontal and diagonal tunneling, digging down, digging stairs up/down, and breaking the block a player is standing on.
- Executes planned breaking steps in order instead of replanning after every block.
- Looks directly at the block it is breaking and stops pathfinding while breaking.
- Nearby zombies within `dig-share-radius` share one digger/leader. Followers stay with their leader and can assist by breaking planned blocks within reach instead of digging separate tunnels.
- Path planning is limited by node budget and plans-per-tick performance settings.

### Abilities

Each ability has its own config file under `features/` with an `enabled` switch and its own parameters.

- **Zombie Attributes** — overrides base zombie attributes on spawn (health, follow range, speed, damage, armor, knockback resistance, reinforcements).
- **Break Block** — zombies carry tools and break configured blocks to create paths; tool spawn chances, block lists, break speeds and dig-sharing radius are configurable.
- **Undead Rage** — triggers when a zombie is attacked by an entity, temporarily granting bonus damage and speed.
- **Force of the Undead** — applies a keyed fixed-percentage attack damage attribute modifier.
- **Mob Critical Strikes** — chance to deal bonus damage with critical particles and sound.
- **Tanky Monsters** — chance to reduce incoming damage by a configured percentage; void and `/kill` are ignored.
- **Armor Piercing** — chance to deal a percentage of the player's current health while ignoring armor and enchantment reduction; cannot kill and respects game mode, shields, invulnerability frames and cancelled events.
- **Silverfish Summon** — chance to summon silverfish on death; summoned silverfish are tagged and have a chance to parasitize a player, applying Infested and Weakness before dying.

### Management GUI

- `/az gui` opens a schema-driven management menu.
- Main menu lists all features; feature pages expose enable/disable and every configuration option.
- Supports boolean toggles, number/string/list/map chat input with validation, cancellation, timeout, pagination and navigation.
- Edits are stored as drafts and saved atomically when the GUI is closed; changed files are then reloaded.
- Per-file edit locks prevent two admins from overwriting each other.
- Inventory clicks, shift-clicks, number keys, off-hand swaps, drags and drops are blocked inside the GUI.
- Slot positions are hardcoded in `gui/GuiSlots.java` for easy customization.

### Messages and Sounds

- All visible text uses `message.yml` with shared color parsing and placeholders.
- Supports `&`/`§` codes, `&#RRGGBB`, `<#RRGGBB>`, `&x&...`, `§x§...` and `<gradient:...>` tags.
- Placeholder values are inserted literally and are not parsed as MiniMessage tags.
- All sounds are declared in `sound/SoundEffect.java`.

## Commands

Root command: `/advancedzombie`, alias `/az`.

| Command | Description | Permission |
| --- | --- | --- |
| `/az help` | Show commands available to the sender | `advancedzombie.command.help` |
| `/az gui` | Open the management GUI (player only) | `advancedzombie.command.gui` + `advancedzombie.gui.view` |
| `/az reload` | Reload all config files and `message.yml` | `advancedzombie.command.reload` |
| `/az feature <name> <on\|off>` | Enable or disable a feature and reload | `advancedzombie.command.feature` |

The console can use every command except `/az gui`.

## Permissions

- `advancedzombie.admin` — grants all child permissions.
- `advancedzombie.command.help`
- `advancedzombie.command.gui`
- `advancedzombie.command.reload`
- `advancedzombie.command.feature`
- `advancedzombie.gui.view` — view the GUI.
- `advancedzombie.gui.edit` — edit values in the GUI; checked on every click.

All permissions default to `op` and are declared in `paper-plugin.yml`.

## Configuration

```text
plugins/AdvancedZombie/
├── config.yml
├── message.yml
└── features/
    ├── zombie-attributes.yml
    ├── break-block.yml
    ├── undead-rage.yml
    ├── force-of-the-undead.yml
    ├── mob-critical-strikes.yml
    ├── tanky-monsters.yml
    ├── armor-piercing.yml
    └── silverfish-summon.yml
```

### `config.yml`

- `disabled-worlds`: worlds where the plugin is inactive. Worlds created later are active by default unless added.
- `update-check`, `debug`: general flags.
- `performance`: pathfinding limits (`max-nodes`, `plans-per-tick`, `replan-ticks`, `replan-jitter-ticks`, `post-action-replan-ticks`, `walk-timeout-ticks`, `target-search-interval-ticks`).
- `gui.input-timeout-seconds`: chat input timeout in the GUI.

### Feature Files

Each file contains `enabled` and feature-specific options. Missing keys and comments from bundled defaults are merged on startup and `/az reload` without overwriting user values or comments. Files are only written when changes are needed. Legacy configs are backed up and migrated automatically.

### World Behavior

All enabled features apply to every active zombie in worlds not listed in `disabled-worlds`. No per-zombie profile system is used.

## Building and Testing

Run unit tests:

```bash
./gradlew test
```

Run the full build:

```bash
./gradlew build
```

Run a local Paper test server if configured:

```bash
./gradlew runServer
```

## Project Structure

```text
src/main/java/org/nguyendevs/advancedZombie/
├── action/         # Action interface and BreakBlockAction
├── ability/        # Ability modules, hooks, registry, feature schemas
├── brain/          # ZombieBrainGoal, goal manager, listeners, world snapshot
├── combat/         # Pure combat calculations
├── command/        # Brigadier commands
├── config/         # Config loading, merging, migration, locks
├── gui/            # Schema-driven GUI, drafts, slots, chat input
├── message/        # Color parser and message service
├── path/           # Pure Java A* pathfinding and movement rules
├── protection/     # Protection hooks (EntityChangeBlockEvent, optional WorldGuard)
├── sound/          # Shared SoundEffect enum
├── AdvancedZombie.java
└── LogoPrinter.java
```

## Adding a Feature

1. Add a config class and `features/<id>.yml` file, register the id in `FeatureIds`, parse it in `ConfigLoader`, and expose it through `ConfigBundle`.
2. Implement `Ability` (and only the hook interfaces you need: `Spawn`, `Damaged`, `Attack`, `Death`, `Tick`, `Movement`, `Cleanup`, `Shutdown`, `MinionAttack`, `FallbackBreak`, `AssistBreak`).
3. Add a `featureSchema()` method describing all GUI options.
4. Register the ability instance in `AdvancedZombie.onEnable()`.
5. Add its slots to `GuiSlots` and its messages to `message.yml`.
