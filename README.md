# Evil Robots

Minecraft Java Edition **1.20.1**, **Forge 47.2.0** mod for a private friend-group world.

## Robot variants

The mod contains four separate robot entity types. Each entity type automatically uses its own name, target priority, behavior, and player-skin texture:

- **Springcell4216** — fears the Nadakhan Mask and becomes weaker while its wearer is nearby.
- **furkan2460** — the actual Furkan robot; it is separate from Furkan Prime.
- **itsselo2** — can opportunistically steal another robot's nearly secured kill only when it has no higher-priority target.
- **Büyükkfc** — fears players wearing the craftable Pirate Eye Patch.

Craft a robot assembly item and place it to spawn that robot. Right-click an inactive robot with a **Robot Core** to activate it. After all four robot types are present and activated, an operator can run `/start` to begin the hunt. Robots normally use ground movement and switch to flight to reach distant/high targets or avoid dangerous falls. Their assigned targets outrank opportunistic kills, and active robots can follow their assigned players across dimensions.

## Commands

- `/summonrobots` — spawn one of each robot for setup/testing.
- `/start` — begin the hunt after all four robot types have been activated with Cores.
- `/restart` — stop the hunt and reset robots/control sessions.
- `/possess <player>` — while in Spectator, transform into an online player; the target is placed in Spectator during the session.
- `/unpossess` — restore the original player state.
- `/summon evilrobots:furkan_prime` or `/furkanprime` — summon the separate Furkan Prime boss.
- `/primenpc` — manually summon the Furkan Prime story NPC.
- `/primearena` and `/primeexit` — enter and leave the Prime arena.
- `/portal set <a|b> <x> <y> <z> <width> <height>` — configure a linked portal endpoint.
- `/portal clear` — remove the configured portal pair.

## Furkan Prime story

After **Furkan1359** has been online and playing for a randomly selected **3–6 minutes**, the friendly story NPC arrives nearby through a green portal. He delivers his dialogue and gives one Robot Core plus all four robot heads, even though the offer cannot be accepted. The player can type `/decline` to dismiss him early. He then leaves through the same portal. The story NPC does not start the robot hunt; the operator starts it with `/start` after preparing the four robots.

Furkan Prime's boss form is a separate entity and can be summoned independently.

## Items and creative tabs

The **Evil Robot Items** tab contains the Status Tablet, Energy Blaster, Shock Blade, Heavy Hammer, Energy Shield, Grappling Hook, Nano Healer, Portal Gun, Power Gauntlet, Signal Jammer, EMP Bomb, Cookie Guard, Cookie Explosive, Pirate Eye Patch, Nadakhan Mask, Prime Portal Key, and Prime Return Beacon.

The **Evil Robots** tab contains the Robot Core, Robot Parts, four robot assembly items, and four robot heads. The Robot Core uses the same texture as the Evil Robots creative-tab icon.

- **EMP Bomb:** disables normal robots for 5 seconds and Furkan Prime for 2 seconds; it does not deal damage.
- **Cookie Guard:** defends its owner against hostile robot/boss entities within 25 blocks.
- **Status Tablet:** reports online player health and loaded robot health/activity.
- Robot heads drop from defeated robots and are also given during the Furkan Prime story.

## Build and verification

Requires **JDK 17**. Run:

```sh
gradle build
```

The mod JAR is generated in `build/libs/`. GitHub Actions checks compilation. Gameplay behavior, rendering, portal scenes, AI pathing, and multiplayer transformation still require in-game testing on Forge 1.20.1.
