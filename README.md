# Evil Robots

Minecraft Java Edition **1.20.1**, **Forge** mod for a private friend-group world.

## Robots and hunt flow

The mod has four craftable humanoid robot variants:

- **Springcell4216** — fears the Nadakhan Mask and becomes weaker while its wearer is nearby.
- **furkan2460** — the robot variant; separate from Furkan Prime.
- **itsselo2** — opportunistically tries to steal another robot's nearly secured kill when it has no higher-priority target.
- **Büyükkfc** — fears players wearing the craftable Blindfold.

Place a robot with its assembly item, then right-click it with a **Robot Core** to activate it. After all four variants are present and activated, an operator can run `/start` to begin the hunt. Robots normally use ground movement and switch to flight only to reach distant/high targets or avoid a dangerous fall. They can follow their assigned player across dimensions.

Useful operator commands:

- `/summonrobots` — spawn one of each robot for setup/testing.
- `/robotvariant <springcell4216|furkan2460|itsselo2|buyukpopeyes>` — set the nearest robot's variant.
- `/start` — begin the hunt after all four variants have been activated with Cores.
- `/restart` — stop the hunt and reset robots/control sessions.
- `/possess <player>` — while you are in Spectator, transform into an online player; the target is placed in Spectator during the session.
- `/unpossess` — restore the original player state.
- `/summon evilrobots:furkan_prime` — summon the separate Furkan Prime boss.

When a robot kills a player, that player respawns in Spectator and can right-click an activated robot to transform into its form. The player's own body is used (not a mount or remote camera), so normal movement and combat controls remain available. The robot entity is removed during the transformation. `/unpossess` restores the player's saved attributes and abilities.

Killing the Ender Dragon grants that player Safe Mode: robots will no longer target them, but continue hunting eligible players.

## Furkan Prime story

Furkan Prime has two separate entities: a non-hostile story NPC and a final boss. When **Furkan1359** has been online for a randomly selected 3–6 minutes, the NPC arrives through a green portal, delivers the chat dialogue, gives one Robot Core and the four robot heads despite the rejected offer, then leaves through the same portal. Only after he disappears do the hacked robots malfunction and begin the hunt. The boss is separate and can be summoned with the command above. It hunts players who rejected the offer and retaliates against an otherwise-eligible player who attacks it.

## Items

The mod includes the Status Tablet, EMP Bomb, Cookie Guard, Energy Blaster, Shock Blade, Heavy Hammer, Energy Shield, Grappling Hook, Nano Healer, Signal Jammer, Power Gauntlet, Portal Gun, Blindfold, and Nadakhan Mask.

- EMP Bomb: disables normal robots for 5 seconds and Furkan Prime for 2 seconds; it does not deal damage.
- Cookie Guard: attacks hostile robot/boss entities within 25 blocks and follows its owner.
- Status Tablet: reports online player health and loaded robot health/activity; it does not reveal traitor roles.
- Robot heads drop from defeated robots and are also given during the Furkan Prime story.

## Build

Requires **JDK 17**. Run:

```sh
gradle build
```

The mod JAR is generated in `build/libs/`.

## Verification status

GitHub Actions checks compilation. Gameplay behavior, rendering, portal scenes, AI pathing, and multiplayer transformation still require in-game testing on Forge 1.20.1.
