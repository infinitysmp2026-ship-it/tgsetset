# Pixy Hand Combat

An anime-style, hands-and-feet-only fighting mod for **Minecraft Java Edition 1.21.11** (Fabric).
Punches, kickboxing, grabs and throws, teleport strikes, aerial combos, a Rage Mode and its own
keyframe animation system. By Pixy. MIT license.

> **Status: source release, not yet built against Minecraft or played.**
> Read [What has and has not been verified](#what-has-and-has-not-been-verified) before relying on it.

---

## Build

You need **JDK 21** and an internet connection (the first build downloads Gradle, Minecraft and Fabric).

```bash
./gradlew build          # Windows: gradlew.bat build
```

The mod is written to `build/libs/pixy-hand-combat-1.0.0+mc1.21.11.jar`. Use that file, not the
`-sources` one. The unit tests run as part of the build.

### Build on GitHub instead

1. Create a GitHub repository and upload the **contents** of this folder, including the hidden
   `.github` folder.
2. Open the **Actions** tab and run **Build Pixy Hand Combat** (it also runs on every push).
3. Download the `pixy-hand-combat-jar` artifact from the finished run.

If you upload through a computer that drops the executable bit on `gradlew`, the workflow restores it.

### Run from the source tree

```bash
./gradlew runClient
./gradlew runServer
```

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.18.0 or newer for Minecraft 1.21.11.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11 and the mod JAR in `mods/`.
3. In multiplayer, **the server and every player need the mod.** It adds particle and sound types,
   so unmodded clients cannot join a server that has it.

## How to fight

**Empty both hands.** Combat controls are live only when your main hand and off hand are empty and the
combat stance is on (the HUD shows `✦ Combat Stance`). With anything in your hands, Minecraft behaves
as usual. Blocks are always left to vanilla, so empty-handed mining and opening doors still work.

### Controls

All of these are under **Options → Controls → Key Binds → Pixy Hand Combat**, except the two mouse
buttons, which follow your vanilla Attack and Use bindings.

| Default | Action |
|---|---|
| Left mouse (Attack) | Punch (aimed at open air or a creature or player; armor stands stay vanilla) |
| Right mouse (Use) | Heavy attack (aimed at open air, a hostile mob or a player) |
| B | Kick |
| R | Rapid Punch |
| F | Combat Dash (with Sneak: Quick Dodge) |
| N | Quick Dodge |
| J | Combat Jump, and one extra jump in mid-air |
| G | Grab and Throw |
| V | Teleport Behind |
| X | Sky Uppercut |
| C | Flying Kick |
| Z | Sky Slam |
| Left Alt (hold) | Charged Punch: release to strike |
| H | Rage Mode |
| M | Combat stance on/off |
| unbound | Extra Punch key, extra Heavy key, reload visual settings |

**Shared keys.** F (swap hands) and G (quick actions) are also vanilla keys. While you are combat
ready the mod takes the press; otherwise vanilla gets it. In Creative, C and X are the save/load
toolbar modifiers, so holding them with a number key also triggers the move: rebind if that bothers you.

### Move variants

| Input | Standing | While holding |
|---|---|---|
| Punch | Left → Right → Left → Right → **Punch Combo** (4-hit finisher) | Sneak: **Uppercut** · Strafe: **Hook** · Back: **Double Punch** · Sprint: **Quick Punch** |
| Heavy | **Heavy Punch** | Sneak: **Heavy Kick** |
| Kick | Front → Roundhouse → Double Kick | Sneak: **Double Kick** · Strafe: **Side Kick** · Back: **Spinning Kick** · Sprint: **Roundhouse** · Airborne: **Jump Kick** |

Strafe, sneak, back and sprint variants of the punch apply on the ground; airborne punches follow the
neutral chain.

### Abilities

- **Grab and Throw:** catch an opponent, lift them overhead and hurl them where you look. Large
  creatures (and the Wither, Warden, Ender Dragon and Shulkers) cannot be grabbed.
- **Teleport Behind:** aim at a target within 12 blocks. You reappear behind it and strike. It refuses
  if there is no safe, visible spot (walls, fluids, drops, unloaded chunks, world border).
- **Sky Uppercut:** launches the opponent and carries you up. Airborne opponents can be juggled with up
  to six follow-up hits.
- **Sky Slam:** leap at a target and drive it into the ground, with a small shockwave.
- **Flying Kick:** fly forward foot first and bounce off whatever you hit.
- **Charged Punch:** hold to charge (full after 2 s), release to strike. A tap shorter than 0.3 s
  cancels. Full charge hits up to three targets. Dashing, dodging or jumping cancels the charge.
- **Rage Mode:** 12 s of extra damage and knockback with an aura; 60 s cooldown after it ends.
- **Movement:** ground dash in any direction, one air dash per airtime, a dodge with brief protection
  from entity attacks, a high jump and an air jump. Movement uses normal player physics, so none of it
  passes through blocks.

### Combos

Combos count **landed** moves. Missing, taking a heavy hit, or pausing for more than 1.5 s resets the
chain.

| Name | Sequence | Bonus on the last hit |
|---|---|---|
| Rising Fang | Left Punch → Right Punch → Uppercut | ×1.35 damage, extra launch |
| Breaker | Punch → Punch → Front Kick | ×1.20 damage, ×1.50 knockback |
| Meteor Rush | Flying Kick → Punch → Heavy Punch | ×1.40 damage, ×1.25 knockback |
| Aftershock | Grab → Throw → any follow-up on the same target (3 s window) | ×1.35 damage, ×1.20 knockback |

After a Flying Kick or a throw you need to close the distance again (dash or teleport).

## Configuration

Both files are created in `config/` on first start. Invalid values are clamped. A file with a syntax
error is reported in the log and left untouched, and defaults are used until you fix it.

### `config/pixyhandcombat.json` — gameplay (server or world host)

Reload in game with `/pixycombat reload` (operators).

| Key | Default | Meaning |
|---|---|---|
| `damageMultiplier`, `knockbackMultiplier`, `cooldownMultiplier`, `rangeMultiplier` | 1.0 | Global scaling |
| `comboWindowTicks` | 30 | Time allowed between landed moves (20 ticks = 1 s) |
| `interruptDamage` | 4.0 | Hits at least this strong interrupt the victim |
| `protectAerialFallDamage` | true | No extra fall damage from this mod's aerial moves and launches |
| `slamShockwaveDamage`, `throwLandingDamage` | 2.0 | Landing damage |
| `targeting.players` / `hostileMobs` / `passiveMobs` | true | What can be hit |
| `targeting.armorStands` / `ownPets` / `teammates` | false | " (armor stands: use the combat keys; the mouse buttons stay vanilla on them) |
| `targeting.blacklist`, `targeting.grabBlacklist` | list of ids | Never attack / never grab |
| `targeting.grabMaxWidth`, `grabMaxHeight` | 1.6, 3.0 | Size limit for grabbing |
| `charge.minTicks`, `charge.maxTicks` | 6, 40 | Charged Punch timing |
| `rage.enabled`, `durationTicks`, `cooldownTicks` | true, 240, 1200 | Rage Mode (duration is capped at 1200) |
| `rage.damageMultiplier`, `knockbackMultiplier` | 1.25, 1.15 | Rage strength |
| `movement.dash`, `dodge`, `airDash`, `combatJump` | true | Enable each movement |
| `movement.dashCooldownTicks`, `dodgeCooldownTicks`, `jumpCooldownTicks` | 20, 30, 14 | Cooldowns |
| `movement.dodgeInvulnerableTicks`, `dashSpeed` | 7, 1.0 | Dodge protection and dash speed |
| `moves.<id>.enabled`, `damage`, `finalDamage`, `knockback`, `range`, `cooldownTicks` | per move | See below |

PvP also respects the game's PvP rule and scoreboard teams, and mods that cancel attacks through
Fabric's `AttackEntityCallback`.

Default move values (damage in health points; 2 = one heart). `finalDamage` is the last hit of a
multi-hit move, or the full charge of the Charged Punch.

| Move id | Damage | Knockback | Range | Cooldown |
|---|---|---|---|---|
| `left_punch` | 2.5 | 0.25 | 3 | 0.4 s |
| `right_punch` | 3 | 0.3 | 3 | 0.45 s |
| `heavy_punch` | 6.5 | 0.95 | 3.2 | 1.4 s |
| `quick_punch` | 1.5 | 0.15 | 3 | 0.3 s |
| `double_punch` | 2, then 2.5 | 0.45 | 3 | 0.9 s |
| `uppercut` | 4 | 0.15 | 3 | 1 s |
| `hook_punch` | 4 | 0.55 | 3 | 0.8 s |
| `flurry` | 3 × 1.5, then 3.5 | 0.7 | 3 | 2 s |
| `front_kick` | 3.5 | 0.75 | 3.4 | 0.7 s |
| `roundhouse_kick` | 5 | 0.85 | 3.3 | 1.1 s |
| `side_kick` | 4.5 | 1.05 | 3.6 | 1 s |
| `spinning_kick` | 5.5 | 0.95 | 3.3 | 1.7 s |
| `jump_kick` | 5 | 0.8 | 3.4 | 1.1 s |
| `double_kick` | 3, then 3.5 | 0.7 | 3.3 | 1.4 s |
| `heavy_kick` | 7.5 | 1.4 | 3.5 | 2.25 s |
| `rapid_punch` | 8 × 1, then 5.5 | 1.1 | 3.2 | 6 s |
| `flying_kick` | 7 | 0.6 | 3 | 4 s |
| `grab` | 5 (plus 1 on the catch) | 1.4 | 2.8 | 5 s |
| `teleport_strike` | 7 | 1 | 12 | 7 s |
| `sky_uppercut` | 5 | 0.1 | 3.2 | 4.5 s |
| `sky_slam` | 8 | 0.35 | 7 | 7 s |
| `charged_punch` | 5 to 14 | 0.6 (×3.2 at full) | 3.2 | 4.5 s |

### `config/pixyhandcombat-client.json` — visuals (each player)

| Key | Default | Meaning |
|---|---|---|
| `combatStanceEnabled` | true | Stance on when you join |
| `particleIntensity` | 1.0 | 0 (off) to 2 |
| `cameraShake`, `cameraShakeStrength` | true, 1.0 | Optional camera shake (0 to 2) |
| `impactFlash`, `impactFlashStrength` | true, 1.0 | Short screen flash (0 to 1). Turn off if you are sensitive to flashes |
| `animations`, `blendScale` | true, 1.0 | Combat animations; higher blend is softer |
| `firstPersonAnimations` | true | Animate your hands in first person |
| `autoThirdPerson` | false | Switch to third person during big abilities |
| `showHud` | true | Stance marker, bars, cooldowns, combo counter |

Apply changes with the "Reload Visual Settings" key (unbound by default) or by restarting.

## Animations

Animations are JSON files in `src/main/resources/assets/pixyhandcombat/animations/`, authored with
`tools/generate_animations.py`. Each keyframes the head, torso, both arms, both legs, the whole body
and the first-person hands, with easing and blend-in/out. Resource packs can override any file, and
F3+T reloads them. The mod only poses the model, so skins, skin layers and armor stay as they are. No
animation library is used.

`tools/preview/render_preview.py` draws stick-model previews outside the game (needs Python with
Pillow and a Gson JAR). `tools/generate_textures.py` draws the particle sprites and icon.

## Project layout

```
src/main/java/com/pixygaming/handcombat/
  PixyHandCombat.java   entry point
  abilities/            one class per multi-tick ability
  animation/            keyframes, blending, pose solver (no Minecraft dependencies)
  combat/               moves, input selection, combos, damage, server engine
  config/               settings and /pixycombat
  effects/              sounds, particle types, effect broadcasts
  entity/               target filtering, hit search, thrown/launched tracking
  movement/             dash, dodge, jump
  networking/           packets
  utility/              vector and targeting math
src/client/java/.../client/   controls, animation rendering, particles, HUD, mixins
src/test/java/                unit tests
```

**Authority model:** clients send only "this button was pressed, with these movement keys". The server
checks hands, cooldowns, targets, range, line of sight and collision, applies damage and movement
orders, and tells nearby clients what to animate and draw.

## What has and has not been verified

The environment this was written in could not download Minecraft, Fabric's Maven artifacts or Gradle.

**Checked**

- All Java sources type-check with JDK 21 `javac` against hand-written stand-ins (signature stubs) for
  the Minecraft, Fabric, Mixin and Brigadier APIs. Common code compiles without any client classes.
- Minecraft method and field names and descriptors in those stubs were matched against Yarn
  `1.21.11+build.6` mappings, as were the mixin targets. Constructors, enum constants, record
  components and registry constants cannot be confirmed that way.
- Fabric API calls were written against the source of Fabric API's 1.21.11 branch.
- 48 JUnit tests of the game-independent logic and assets pass (run with plain JUnit, not Gradle).
- Attack poses were reviewed in the standalone previewer.

**Not checked**

- **No Gradle build has been run, and no JAR has been produced.** Your first build is the first real
  compile; version resolution, remapping or a signature the stubs got wrong could fail it.
- **Nothing has been run in Minecraft:** mixins applying, key handling, the look of animations
  (first-person hands especially), particles, sounds, HUD layout, game feel, balance and multiplayer.

If the build fails, the Gradle error output (or the Actions log) shows the file and line to fix.

### Suggested first in-game test

1. Start a world; check the log for `Loaded ... combat animations` and no mixin errors.
2. Empty your hands and try every key on a zombie, in first and third person.
3. Join with a second player: check that animations, grabs and throws look the same on both screens.
4. Grab someone, then disconnect, die or change dimension on either side; nobody should stay stuck.
5. Teleport and dash next to walls and ledges.

## Known limitations

- Limb animation applies to humanoid models (players and zombie-like or skeleton-like mobs). Other
  creatures still take damage, knockback, grabs and whole-body motion, but their limbs do not pose.
  Some humanoid mobs set their own arm pose afterwards, which overrides the arms.
- Other mods that replace the player model or animate it may conflict.
- Movement is carried out by the moving player's client, as in vanilla, so high latency delays it, and
  strict anti-cheat plugins or mods may object to dashes and hovering.
- Cooldowns and Rage Mode are kept in memory and reset when a player reconnects or the server restarts.
- Sounds are vanilla sounds remapped to the mod's own sound events (override them with a resource pack).
- No in-game settings screen; edit the JSON files.
- English only.
- Left Alt is used by some window managers; rebind Charged Punch if needed.

## Credits

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
