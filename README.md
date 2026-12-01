# Pixy Hand Combat

An anime-style, hands-and-feet-only fighting mod for **Minecraft Java Edition 1.21.11** (Fabric).
Punches, kickboxing, grabs and throws, teleport strikes, aerial combos, a Rage Mode and its own
keyframe animation system. By Pixy. MIT license.

> **Status:** version 1.0.0 passed a Gradle build on GitHub Actions. The 1.1.0 control changes have
> not been built there yet, and neither version has been confirmed in game. See
> [What has and has not been verified](#what-has-and-has-not-been-verified).

---

## Build

You need **JDK 21** and an internet connection (the first build downloads Gradle, Minecraft and Fabric).

```bash
./gradlew build          # Windows: gradlew.bat build
```

The mod is written to `build/libs/pixy-hand-combat-1.1.0+mc1.21.11.jar`. Use that file, not the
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

| Input | What you get |
|---|---|
| **Left click** | Light attack combo: each click is the next punch or kick |
| **Q** | Random Dodge (air dash in mid-air) |
| **Space** | Normal jump, Combat Jump and air moves |
| **Left Alt** (tap) | Heavy attack, picked to suit the situation |
| **Left Alt** (hold, then release) | Charged Punch |
| **Left Alt + Right click** | Grab and Throw, appearing behind the opponent when possible |
| H | Rage Mode |
| M | Combat stance on/off |

Right click on its own is plain vanilla. All keys are under **Options → Controls → Key Binds →
Pixy Hand Combat**; the two mouse buttons and Space follow your vanilla Attack, Use and Jump bindings.

The category also lists optional "direct" keys that call one particular move (kick, teleport, sky slam
and so on). They are **unbound**; set them only if you want them. Updating from 1.0.0 needs no key
reset: the new binding names ignore the old saved keys.

**Q and dropping items.** While you are combat ready (empty hands) Q dodges. With an item in your hand
it drops the item as usual.

### Left click: light combos

Clicks walk through these chains in order, and each chain flows into the next:

1. Left Punch → Right Punch → Uppercut
2. Left Punch → Right Punch → Front Kick
3. Quick Punch → Hook → Roundhouse Kick
4. Front Kick → Left Punch → Side Kick
5. Double Punch → Double Kick → Punch Combo

Pause for about 1.5 s and the next click starts the following chain. In mid-air the clicks give Jump
Kick → Left Punch → Right Punch. A move that is cooling down is skipped.

### Left Alt: heavy attacks

| Situation | Heavy attack |
|---|---|
| In the air, or the opponent is | Sky Slam |
| Sneaking | Heavy Kick |
| Opponent aimed at but out of reach | Teleport Behind (sprinting: Flying Kick) |
| Sprinting | Flying Kick |
| Otherwise | Heavy Punch → Heavy Kick → Sky Uppercut → Spinning Kick → Rapid Punch, in turn |

If the best choice is cooling down or cannot happen, the next one is used. A tap or short press is a
heavy attack; holding for more than 0.3 s starts charging. Letting go before the charge reaches its
minimum (about 0.6 s of holding in total) still gives a normal heavy attack.

### Space: jumping

| Press | Result |
|---|---|
| On the ground, outside a fight | Vanilla jump only |
| On the ground, within 3 s of attacking or being hit | Combat Jump |
| Again in mid-air, sprinting forward at an opponent | Flying Kick |
| Again in mid-air | One extra jump |
| Again, after the extra jump, with an opponent in range | Sky Slam |

Space keeps its vanilla meaning while flying, swimming or climbing. The mid-air presses are also off
whenever you are allowed to fly (**Creative**) or wear an elytra, so test air moves in Survival.

### Q: random dodge

Dodges forward, back, left or right with a moment of protection from attacks. It does not repeat the previous
direction unless that is the only safe one, avoids walls, drops, water and lava, and if no direction is safe you evade on
the spot. In mid-air it is an air dash, once per jump. It has a 1.5 s cooldown and does not cut off an
attack that has only just begun.

### Left Alt + Right click: grab from behind

Aim at an opponent within 12 blocks. If there is a safe spot behind it, you teleport there, grab, lift
and throw it where you look. This also starts the Teleport Behind cooldown. With no safe spot, or
while that cooldown runs, it is a normal close-range grab.

### Abilities

- **Grab and Throw:** large creatures (and the Wither, Warden, Ender Dragon and Shulkers) cannot be
  grabbed.
- **Teleport Behind:** refuses if there is no safe, visible spot (walls, fluids, drops, unloaded
  chunks, world border).
- **Sky Uppercut:** launches the opponent and carries you up. Airborne opponents can be juggled with up
  to six follow-up hits.
- **Sky Slam:** leap at a target and drive it into the ground, with a small shockwave.
- **Flying Kick:** fly forward foot first and bounce off whatever you hit.
- **Charged Punch:** full after 2 s of charging, release to strike. Full charge hits up to three
  targets. Dodging or grabbing cancels the charge.
- **Rage Mode:** 12 s of extra damage and knockback with an aura; 60 s cooldown after it ends.

All movement uses normal player physics, so none of it passes through blocks.

### Combos

Combos count **landed** moves. Missing, taking a heavy hit, or pausing for more than 1.5 s resets the
chain.

| Name | Sequence | How with the simple controls | Bonus on the last hit |
|---|---|---|---|
| Rising Fang | Left Punch → Right Punch → Uppercut | Three clicks (chain 1) | ×1.35 damage, extra launch |
| Breaker | Punch → Punch → Front Kick | Three clicks (chain 2) | ×1.20 damage, ×1.50 knockback |
| Meteor Rush | Flying Kick → Punch → Heavy Punch | Sprint + Alt, click, Alt | ×1.40 damage, ×1.25 knockback |
| Aftershock | Grab → Throw → any follow-up on the same target (3 s window) | Alt + Right click, then attack | ×1.35 damage, ×1.20 knockback |

After a Flying Kick or a throw you need to close the distance again.

## Configuration

Both files are created in `config/` on first start. Invalid values are clamped. A file with a syntax
error is reported in the log and left untouched, and defaults are used until you fix it.

### `config/pixyhandcombat.json` — gameplay (server or world host)

Reload in game with `/pixycombat reload` (operators).

| Key | Default | Meaning |
|---|---|---|
| `damageMultiplier`, `knockbackMultiplier`, `cooldownMultiplier`, `rangeMultiplier` | 1.0 | Global scaling |
| `comboWindowTicks` | 30 | Time allowed between moves in a chain or combo (20 ticks = 1 s) |
| `interruptDamage` | 4.0 | Hits at least this strong interrupt the victim |
| `protectAerialFallDamage` | true | No extra fall damage from this mod's aerial moves and launches |
| `slamShockwaveDamage`, `throwLandingDamage` | 2.0 | Landing damage |
| `targeting.players` / `hostileMobs` / `passiveMobs` | true | What can be hit |
| `targeting.armorStands` / `ownPets` / `teammates` | false | " (left click stays vanilla on armor stands) |
| `targeting.blacklist`, `targeting.grabBlacklist` | list of ids | Never attack / never grab |
| `targeting.grabMaxWidth`, `grabMaxHeight` | 1.6, 3.0 | Size limit for grabbing |
| `charge.minTicks`, `charge.maxTicks` | 6, 40 | Charged Punch timing |
| `rage.enabled`, `durationTicks`, `cooldownTicks` | true, 240, 1200 | Rage Mode (duration is capped at 1200) |
| `rage.damageMultiplier`, `knockbackMultiplier` | 1.25, 1.15 | Rage strength |
| `movement.dash`, `dodge`, `airDash`, `combatJump` | true | Enable each movement (Q uses `dodge` and `airDash`; `dash` is the optional direct key) |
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

The environment this was written in cannot download Minecraft, Fabric's Maven artifacts or Gradle, so
real builds happen on GitHub Actions.

**Checked**

- Version 1.0.0 built successfully on GitHub Actions (Gradle build including its unit tests).
- Version 1.1.0 sources type-check with JDK 21 `javac` against hand-written stand-ins (signature stubs)
  for the Minecraft, Fabric, Mixin and Brigadier APIs. Common code compiles without any client classes.
- Minecraft method and field names and descriptors in those stubs were matched against Yarn
  `1.21.11+build.6` mappings.
- 55 JUnit tests of the game-independent logic (including combo order, heavy choice and dodge
  selection) and assets pass, run with plain JUnit.

**Not checked**

- A real Gradle build of 1.1.0, until its GitHub Actions run succeeds.
- **Anything in Minecraft:** mixins applying, the new key handling (Alt tap and hold, Q, Space), the
  look of animations (first-person hands especially), particles, sounds, HUD layout, game feel,
  balance and multiplayer.

If the build fails, the Gradle error output (or the Actions log) shows the file and line to fix.

### Suggested first in-game test

1. Use a **Survival** world; check the log for `Loaded ... combat animations` and no mixin errors.
2. Empty your hands. On a zombie try: repeated left clicks, Alt tap, Alt hold, Alt + right click, Q,
   Space twice. Check first and third person.
3. Check that Q still drops a held item, right click still opens chests and trades, and Alt-Tab does
   not attack.
4. Join with a second player: animations, grabs and throws should look the same on both screens.
5. Grab someone, then disconnect, die or change dimension on either side; nobody should stay stuck.
6. Teleport and dodge next to walls and ledges.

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
- Left Alt is used by some window managers; rebind Heavy Attack if needed.

## Credits

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
