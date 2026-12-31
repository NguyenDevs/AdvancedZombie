# AdvancedZombie

Paper plugin focused on zombie AI and abilities.

- Paper API: `26.4.1.build.+`
- Java: 25
- Gradle Kotlin DSL, wrapper Gradle 9.4.0
- Main class: `org.nguyendevs.advancedZombie.AdvancedZombie`

> **Runtime status:** the project builds and has passing unit tests, but it has **not been verified on a live server/in-game** yet. See [Not Verified In-Game](#not-verified-in-game).

## Build and Tests

```bash
./gradlew clean build
```

Latest verification:

```text
> Task :clean
> Task :processResources
> Task :compileJava
> Task :classes
> Task :jar
> Task :assemble
> Task :compileTestJava
> Task :testClasses
> Task :test
> Task :check
> Task :build
BUILD SUCCESSFUL
```

Unit tests: **52/52 passing**:

- Pathfinding: `PathPlannerTest` — clear path, wall/door preference, wall breaking, jumping, digging down, digging stairs up/down, breaking support block under target, diagonal digging, lava avoidance, node limit, and same-level walking preference.
- Config/values: `MigrationLogicTest`, `ConfigMergerTest`, `ValueParserTest`, `OptionSchemaTest`, `GuiSlotsTest`, `LoreWrapTest`.
- Combat/message logic: `UndeadRageMathTest`, `ForceOfUndeadMathTest`, `CriticalStrikeMathTest`, `DamageReductionMathTest`, `ArmorPiercingMathTest`, `SilverfishMathTest`, `ColorParserTest`.

## Commands and Permissions

Root command: `/advancedzombie`, alias `/az`. Tab completion is permission-aware. The console can use every command except `/az gui`.

| Command | Description | Permission |
| --- | --- | --- |
| `/az help` | Show commands available to the sender | `advancedzombie.command.help` |
| `/az gui` | Open the management GUI (player only) | `advancedzombie.command.gui` + `advancedzombie.gui.view` |
| `/az reload` | Reload all config files and `message.yml` | `advancedzombie.command.reload` |
| `/az feature <name> <on\|off>` | Enable/disable a feature, save atomically, reload | `advancedzombie.command.feature` |

Permissions are declared in `paper-plugin.yml`, default `op`:

- `advancedzombie.admin` — parent permission containing all child permissions.
- `advancedzombie.command.help`, `.command.gui`, `.command.reload`, `.command.feature`.
- `advancedzombie.gui.view` — open/view the GUI.
- `advancedzombie.gui.edit` — edit values in the GUI; checked on every click.

`/az spawn` has been removed.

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

- All default config files have concise English comments.
- On startup and `/az reload`, missing keys/comments from the bundled defaults are added to existing files without overwriting user values or user comments. Files are only written when something actually changes. If validation fails, the running configuration is kept.
- `config.yml`: `disabled-worlds`, `update-check`, `debug`, `performance.*`, `gui.input-timeout-seconds`.
- `features/*.yml`: `enabled` plus that feature's own parameters.
- Legacy config migration creates `config.yml.bak-<timestamp>`, moves old `break.*` values to `features/break-block.yml`, and converts old `enabled-worlds` into `disabled-worlds` based on currently known worlds (never copies the enabled list directly into the disabled list).
- There is no `profiles.yml` anymore; all enabled features apply to every active zombie in worlds not listed in `disabled-worlds`.

### Zombie Attributes (`zombie-attributes.yml`)

Overrides base attributes for spawned zombies: `MAX_HEALTH`, `FOLLOW_RANGE`, `MOVEMENT_SPEED`, `ATTACK_DAMAGE`, `ARMOR`, `ARMOR_TOUGHNESS`, `KNOCKBACK_RESISTANCE`, `SPAWN_REINFORCEMENTS`.

### Break Block (`break-block.yml`)

- `max-target-distance`, `drop-blocks`, break-time formula (`hardness-multiplier`, `speed-factor`, `min-ticks`), `break-path-penalty`.
- `tool-chance-percent`, `tool-chances` (weighted tool selection on spawn), `allowed-tools`, `tool-speeds`, `pickaxe-blocks`, `shovel-blocks`, `axe-blocks`.
- `dig-share-radius`: nearby zombies share one leader's tunnel instead of digging separate routes; followers assist breaking remaining planned blocks within reach.
- Breaking ignores blocks with negative hardness, `TileState`, protected blocks, and lava.
- Long lore values (block lists, tool lists) wrap automatically in the GUI.

### Other Features

- `undead-rage.yml`: `duration-seconds`, `damage-bonus-percent`, `speed-bonus-percent`. Only triggers when the zombie is attacked by an entity.
- `force-of-the-undead.yml`: `damage-bonus-percent` via a keyed `ADD_SCALAR` attribute modifier.
- `mob-critical-strikes.yml`: `chance-percent`, `damage-percent`.
- `tanky-monsters.yml`: `chance-percent` (default `40.0`), `damage-reduction-percent` (0–100); VOID and KILL are never reduced.
- `armor-piercing.yml`: `chance-percent`, `health-percent`, `leave-health`. Ignores armor and enchantment reduction, cannot kill, respects game mode, shield, invulnerability frames and cancelled events.
- `silverfish-summon.yml`: `chance-percent`, `min-count`, `max-count`, `parasite.*` (`chance-percent`, `min-duration-seconds`, `max-duration-seconds`, `infested-amplifier`, `weakness-amplifier`). Summoned silverfish are tagged with PDC; when one attacks a player there is a chance it dies after applying `INFESTED` + `WEAKNESS` for a random configured duration. Normal silverfish hits do not apply regular debuffs.

## Zombie AI

- A single Paper `Goal` per zombie (`ZombieBrainGoal`) coordinates targeting, movement and actions.
- Pure Java A* pathfinder in `path/` (no Bukkit imports), reading the world through `WorldView` snapshots.
- **Two-pass planning**:
  1. First run A* with only normal movement rules (`Walk`, `Jump`, `Fall`) including diagonal movement. If a normal route to the player exists, the zombie uses that route and does not break blocks.
  2. Only when no normal route exists does it run A* with breaking rules: `BreakThrough` (cardinal + diagonal tunneling), `BreakSupport` (break the block the player stands on), `DigDown`, `DigStairUp`, `DigStairDown`.
- Planned action steps are kept in order and executed sequentially, so the zombie follows one tunnel instead of replanning a different hole after every block.
- When breaking, pathfinding is stopped and the zombie looks directly at the block center every tick; it does not spin randomly.
- Group digging: one nearby zombie acts as digger/leader for the same target within `dig-share-radius`. Followers keep their assigned leader, do not dig separate tunnels, and assist by breaking remaining blocks in the leader's plan within reach. A follower that already has a normal path to the player ignores digging groups.
- Breaking actions skip blocks that are already air/passable (for example when another zombie broke the same block first) instead of cancelling the whole plan.
- No periodic full-world zombie scan; zombies are attached on enable and via entity world events.

## Messages and Color Formatting

All visible text (chat, GUI titles/items/lore, errors, help) comes from `message.yml`. A shared `ColorParser` + `MessageService` supports and mixes:

- Legacy codes with `&` and `§`: `&a`, `&l`, `§c`, `&r`, ...
- HEX: `&#RRGGBB`, `<#RRGGBB>`, `&x&R&R&G&G&B&B`, `§x§R§R§G§G§B§B`.
- Gradients: `<gradient:#FF0000:#FFAA00:#FFFF00>text</gradient>`.

Placeholder values are inserted with `Placeholder.unparsed`, so user-entered text is not parsed as MiniMessage tags. Missing keys fall back to the bundled default `message.yml` with a warning; `/az reload` reloads `message.yml`.

## Sounds

All sound contexts live in a single enum: `sound/SoundEffect.java` (no `sounds.yml`). Contexts include GUI open/close/navigate/page/toggle/edit/save, command success/reload/syntax/error, permission denied, and ability sounds (rage, force, critical, armor piercing, tanky, silverfish summon/debuff/parasite). Console is skipped.

## GUI

- Menus use a dedicated `GuiHolder` (`InventoryHolder`); identification never relies on inventory title.
- Hardcoded slot positions are in `gui/GuiSlots.java`. Edit that enum to move items/buttons per feature/menu.
- Main menu lists features and states; feature detail has `enabled` + all feature options from its schema; general config menu edits global/performance/GUI timeout values.
- Schema-driven: each `Ability` declares `featureSchema()` with `OptionSchema` entries (path, type, min, max, icon, message keys, validator). Adding a feature only needs its config file, ability schema, registration, and `GuiSlots` entry.
- Text is forced non-italic by default; long lore wraps via `LoreWrap` using continuation message keys.
- Boolean values toggle on click; numbers, strings, lists (`a, b, c`) and maps (`KEY:VALUE, ...`) open chat input. Type `cancel` to abort. Input is validated (type/min/max/validators); invalid input shows an error and allows retry. Input has a timeout from `gui.input-timeout-seconds`; completion/cancel/timeout reopens the exact menu and page.
- `AsyncChatEvent` cancels the message and processes input on the main thread.
- Edits are stored only in per-file `DraftFile` objects. Real GUI close validates all drafts, writes changed files atomically while preserving comments, and reloads config/message/manager. Navigating pages/menus and opening chat input do not count as closing the GUI.
- Per-file locking allows only one editor per file; other admins can view but not edit. `/az feature` respects the same locks. Players quitting discard drafts and release locks; plugin shutdown closes all GUIs safely.
- Inventory clicks, shift-clicks, number keys, off-hand swaps, drags and item drops are blocked while the GUI is open.

## In-Game Test Checklist

Not run in-game yet:

- [ ] `/az help`, `/az reload`, `/az feature <name> on|off`; console works for all except `/az gui`.
- [ ] Permission-aware tab completion, denied messages, and permission sounds; `advancedzombie.admin` children.
- [ ] `/az reload` reloads `message.yml`; a broken file reports file + key and keeps the old config.
- [ ] `message.yml` color formats mixed; missing key uses default + warning; placeholder containing `<red>&c` appears literally.
- [ ] All GUI sounds and ability sounds; console is silent.
- [ ] GUI main/feature/general pages respect `GuiSlots`, pagination, back/close, and missing permissions.
- [ ] Chat input validation, cancel, timeout, reopening the original page; chat messages never leak publicly.
- [ ] Draft save on real close only; no write/reload on navigation/chat input; atomic write and error recovery; lock conflict between two admins.
- [ ] Quit/plugin shutdown closes GUI safely; inventory interactions are blocked.
- [ ] No profile files/menus are loaded; all enabled features affect zombies in non-disabled worlds.
- [ ] Break Block: normal path preferred (walk/door/jump); wall/room/pillar/cave-wall tunneling; diagonal digging; dig up/down; breaks support block under elevated player; no breaking bedrock/tile/lava/protected blocks; tool spawn chances; look direction during breaking; smooth movement between blocks.
- [ ] Group digging: nearby zombies choose one leader, followers stay with their own leader, assist breaking planned blocks, and do not dig separate tunnels; distant groups still dig separately.
- [ ] Undead Rage only triggers on entity attack; Force attribute modifier; Critical; Tanky chance + reduction + effects; Armor Piercing chance, non-lethal, game mode/shield/invulnerability/event respect; Silverfish summon count, PDC tag, parasite chance, Infested + Weakness duration, death after parasitizing.
- [ ] Zombie Attributes override all configured attributes on spawn.
- [ ] Existing legacy `config.yml` migration + config key/comment merge.

## Not Verified In-Game

- The plugin has not been started on a live Paper server in this environment; all runtime behavior is unverified.
- Paper `permissions` loading from `paper-plugin.yml`, Brigadier command registration, inventory event timing, async chat cancellation, and sound playback have not been confirmed on a real server.
- WorldGuard protection hook uses reflection and has not been tested against a real WorldGuard installation.
- Migration and GUI file writing have only been validated by pure logic/YAML tests, not against a live server data folder.
- Multi-admin lock behavior and I/O failure handling have not been tested with real concurrent players.
- No performance benchmark has been run for many zombies/pathfinding/group digging.
