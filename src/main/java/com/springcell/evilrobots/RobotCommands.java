package com.springcell.evilrobots;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.event.FurkanPrimeArrival;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public class RobotCommands {

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("primenpc")
                .requires(source -> source.hasPermission(2) && source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    var source = context.getSource();
                    ServerPlayer commandPlayer = source.getPlayerOrException();
                    var server = commandPlayer.server;
                    var onlinePlayers = new java.util.ArrayList<>(server.getPlayerList().getPlayers());
                    if (onlinePlayers.isEmpty()) {
                        source.sendFailure(Component.literal("Çevrimiçi oyuncu bulunamadı."));
                        return 0;
                    }
                    var candidates = new java.util.ArrayList<>(onlinePlayers);
                    if (candidates.size() > 1) candidates.remove(commandPlayer);
                    ServerPlayer player = candidates.get(server.overworld().getRandom().nextInt(candidates.size()));
                    var level = (net.minecraft.server.level.ServerLevel) player.serverLevel();
                    if (FurkanPrimeArrival.hasSpawned(server)) {
                        source.sendFailure(Component.literal("Furkan Prime NPC hikâyesi bu dünyada zaten bir kez başladı."));
                        return 0;
                    }
                    double yawRadians = Math.toRadians(player.getYRot());
                    double spawnX = player.getX() - Math.sin(yawRadians) * 2.0D;
                    double spawnZ = player.getZ() + Math.cos(yawRadians) * 2.0D;
                    var npc = ModEntities.FURKAN_PRIME_NPC.get().create(level);
                    if (npc == null) {
                        source.sendFailure(Component.literal("Furkan Prime NPC oluşturulamadı."));
                        return 0;
                    }
                    npc.moveTo(spawnX, player.getY(), spawnZ, player.getYRot() + 180.0F, 0.0F);
                    npc.setCustomName(Component.literal("§2Furkan Prime"));
                    npc.setCustomNameVisible(true);
                    npc.setStoryPlayer(player.getUUID());
                    npc.setPortalPosition(player.blockPosition());
                    if (!level.addFreshEntity(npc)) {
                        source.sendFailure(Component.literal("Furkan Prime NPC dünyaya eklenemedi."));
                        return 0;
                    }
                    FurkanPrimeArrival.markSpawned(player.server);
                    source.sendSuccess(() -> Component.literal("§aFurkan Prime NPC, " + player.getGameProfile().getName() + " adlı oyuncunun yanına çağrıldı! Hikâye başladı."), true);
                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("furkanprime")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    var pos = source.getPosition();
                    double bossX = pos.x;
                    double bossZ = pos.z;
                    if (source.getEntity() instanceof ServerPlayer player) {
                        double yaw = Math.toRadians(player.getYRot());
                        boolean inPrimeArena = player.level().dimension().location().equals(
                                new net.minecraft.resources.ResourceLocation(EvilRobots.MOD_ID, "prime_arena"));
                        double spawnDistance = inPrimeArena ? 8.0D : 24.0D;
                        bossX = player.getX() - Math.sin(yaw) * spawnDistance;
                        bossZ = player.getZ() + Math.cos(yaw) * spawnDistance;
                    }
                    var boss = ModEntities.FURKAN_PRIME.get().create(level);
                    if (boss == null) {
                        source.sendFailure(Component.literal("Furkan Prime oluşturulamadı."));
                        return 0;
                    }
                    boss.moveTo(bossX, pos.y, bossZ, source.getRotation().y, 0.0F);
                    boss.setCustomName(Component.literal("§5Furkan Prime"));
                    boss.setCustomNameVisible(true);
                    if (!level.addFreshEntity(boss)) {
                        source.sendFailure(Component.literal("Furkan Prime dünyaya eklenemedi."));
                        return 0;
                    }
                    source.sendSuccess(() -> Component.literal("§5Furkan Prime çağrıldı!"), true);
                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("primearena")
                .requires(source -> source.hasPermission(2) && source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    var dimensionKey = net.minecraft.resources.ResourceKey.create(
                            net.minecraft.core.registries.Registries.DIMENSION,
                            new net.minecraft.resources.ResourceLocation(EvilRobots.MOD_ID, "prime_arena"));
                    var arena = player.server.getLevel(dimensionKey);
                    if (arena == null) {
                        context.getSource().sendFailure(Component.literal("§cBoss arenası yüklenemedi. Sunucuyu yeniden başlatıp tekrar dene."));
                        return 0;
                    }
                    buildPrimeArena(arena);
                    player.teleportTo(arena, 0.5D, 66.0D, 0.5D, Set.of(), player.getYRot(), 0.0F);
                    context.getSource().sendSuccess(() -> Component.literal("§5Furkan Prime arenasına ışınlandın! Boss'u başlatmak için /furkanprime yaz."), true);
                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("primeexit")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    var overworld = player.server.overworld();
                    var spawn = overworld.getSharedSpawnPos();
                    player.teleportTo(overworld, spawn.getX() + 0.5D, spawn.getY() + 1.0D,
                            spawn.getZ() + 0.5D, Set.of(), player.getYRot(), 0.0F);
                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("summonrobots")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    var center = source.getPosition();
                    EvilRobotEntity[] robots = {
                            ModEntities.BUYUKKFC_ROBOT.get().create(level),
                            ModEntities.ITSSELO2_ROBOT.get().create(level),
                            ModEntities.FURKAN2460_ROBOT.get().create(level),
                            ModEntities.SPRINGCELL4216_ROBOT.get().create(level)
                    };
                    double[][] offsets = {
                            {2.5D, 0.0D}, {0.0D, 2.5D}, {-2.5D, 0.0D}, {0.0D, -2.5D}
                    };
                    int spawned = 0;
                    for (int i = 0; i < robots.length; i++) {
                        EvilRobotEntity robot = robots[i];
                        if (robot == null) continue;
                        robot.moveTo(center.x + offsets[i][0], center.y, center.z + offsets[i][1], 0.0F, 0.0F);
                        if (level.addFreshEntity(robot)) spawned++;
                    }
                    if (spawned == robots.length) {
                        source.sendSuccess(() -> Component.literal("§aDört robot da çağrıldı: Büyükkfc, itsselo2, Furkan2460 ve Springcell4216!"), true);
                        return spawned;
                    }
                    source.sendFailure(Component.literal("§cDört robottan yalnızca " + spawned + " tanesi çağrılabildi."));
                    return spawned;
                }));

        event.getDispatcher().register(Commands.literal("start")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var server = context.getSource().getServer();
                    Set<String> preparedRobots = new java.util.HashSet<>();
                    java.util.List<EvilRobotEntity> allRobots = new java.util.ArrayList<>();

                    for (var level : server.getAllLevels()) {
                        for (Entity entity : level.getEntities().getAll()) {
                            if (!(entity instanceof EvilRobotEntity robot)) continue;
                            allRobots.add(robot);
                            if (!robot.isActivated()) {
                                context.getSource().sendFailure(Component.literal(
                                        "§cBaşlatılamadı! " + robot.getName().getString()
                                                + " henüz Robot Core almamış. Önce her robota bir Robot Core tak."));
                                return 0;
                            }
                            preparedRobots.add(robot.getRobotId());
                        }
                    }

                    if (allRobots.isEmpty()) {
                        context.getSource().sendFailure(Component.literal(
                                "§cBaşlatılamadı! Önce dört robotu da oluşturup hazırlamalısın."));
                        return 0;
                    }

                    Set<String> requiredRobots = Set.of(
                            "springcell4216", "furkan2460", "itsselo2", "buyukpopeyes");
                    if (!preparedRobots.containsAll(requiredRobots)) {
                        context.getSource().sendFailure(Component.literal(
                                "§cBaşlatılamadı! Dört farklı robot türünün tamamı hazır değil."));
                        return 0;
                    }

                    EvilRobotEntity.startHunt();
                    allRobots.forEach(EvilRobotEntity::beginHunt);
                    int count = allRobots.size();
                    context.getSource().sendSuccess(() -> Component.literal("§cEvil Robots saldırısı başladı!"), true);
                    return count;
                }));
        event.getDispatcher().register(Commands.literal("restart")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var server = context.getSource().getServer();
                    EvilRobotEntity.stopHunt();
                    int count = 0;
                    for (var level : server.getAllLevels()) {
                        for (Entity entity : level.getEntities().getAll()) {
                            if (entity instanceof EvilRobotEntity robot) {
                                robot.resetRobot();
                                count++;
                            }
                        }
                    }
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        TraitorSystem.clearTraitorState(player);
                    }
                    context.getSource().sendSuccess(() -> Component.literal("§aRobotlar durduruldu!"), true);
                    return count;
                }));




    }


    public static void buildPrimeArena(net.minecraft.server.level.ServerLevel level) {
        final int floorY = 63;
        final var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();

        // Main circular platform: a dark, layered arena floor.
        for (int x = -28; x <= 28; x++) {
            for (int z = -28; z <= 28; z++) {
                double radius = Math.sqrt(x * x + z * z);
                if (radius > 27.5D) continue;

                net.minecraft.core.BlockPos floor = new net.minecraft.core.BlockPos(x, floorY, z);
                var floorState = radius > 23.0D ? net.minecraft.world.level.block.Blocks.RED_NETHER_BRICKS.defaultBlockState()
                        : radius > 17.0D ? net.minecraft.world.level.block.Blocks.POLISHED_BASALT.defaultBlockState()
                        : radius > 8.0D ? net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES.defaultBlockState();
                if (radius > 20.0D && (Math.abs(x + z) % 7 == 0)) {
                    floorState = net.minecraft.world.level.block.Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                }
                level.setBlock(floor, floorState, 3);
                for (int y = 1; y <= 13; y++) level.setBlock(floor.above(y), air, 3);

                // Leave a five-block-wide opening for the entrance bridge.
                boolean gateOpening = z <= -24 && z >= -28 && Math.abs(x) <= 3;
                if (radius >= 25.0D && !gateOpening) {
                    for (int y = 1; y <= 10; y++) {
                        var wall = (y == 10 || y == 1)
                                ? net.minecraft.world.level.block.Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                        level.setBlock(floor.above(y), wall, 3);
                    }
                    if (yIsLanternSlot(x, z)) {
                        level.setBlock(floor.above(8), net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
                    }
                }
            }
        }

        // Entrance bridge extending out of the gate into the void.
        for (int z = -48; z <= -26; z++) {
            for (int x = -4; x <= 4; x++) {
                net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(x, floorY, z);
                level.setBlock(p, Math.abs(x) == 4
                        ? net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                level.setBlock(p.above(), air, 3);
                level.setBlock(p.above(2), air, 3);
            }
            if (z % 5 == 0) {
                for (int side : new int[]{-1, 1}) {
                    net.minecraft.core.BlockPos post = new net.minecraft.core.BlockPos(side * 4, floorY + 1, z);
                    level.setBlock(post, net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
                    level.setBlock(post.above(), net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
                }
            }
        }

        // Monumental gate arch, with red-black pillars and a glowing crown.
        for (int side : new int[]{-1, 1}) {
            for (int y = 1; y <= 12; y++) {
                for (int dx = 0; dx <= 1; dx++) {
                    level.setBlock(new net.minecraft.core.BlockPos(side * (4 + dx), floorY + y, -26),
                            y % 3 == 0 ? net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                    : net.minecraft.world.level.block.Blocks.RED_NETHER_BRICKS.defaultBlockState(), 3);
                }
            }
        }
        for (int x = -5; x <= 5; x++) {
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 12, -26),
                    net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 13, -26),
                    net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
        }
        for (int x = -2; x <= 2; x++) {
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 6, -26),
                    net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), 3);
        }

        // Four fortified corner towers, each with a beacon-like light at its crown.
        for (int cx : new int[]{-17, 17}) {
            for (int cz : new int[]{-17, 17}) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                        for (int y = 1; y <= 12; y++) {
                            net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(cx + dx, floorY + y, cz + dz);
                            if (edge) {
                                level.setBlock(p, y % 4 == 0 ? net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                        : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                            } else if (y <= 2) {
                                level.setBlock(p, net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
                            } else {
                                level.setBlock(p, air, 3);
                            }
                        }
                    }
                }
                level.setBlock(new net.minecraft.core.BlockPos(cx, floorY + 13, cz),
                        net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
                level.setBlock(new net.minecraft.core.BlockPos(cx, floorY + 14, cz),
                        net.minecraft.world.level.block.Blocks.END_ROD.defaultBlockState(), 3);
            }
        }

        // Central raised dais and concentric rings for the boss encounter.
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double radius = Math.sqrt(x * x + z * z);
                if (radius <= 8.5D) {
                    level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 1, z),
                            radius > 6.5D ? net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState()
                                    : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                    if (radius <= 5.5D) {
                        level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 2, z), air, 3);
                    }
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x * x + z * z <= 9) {
                    level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 2, z),
                            net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
                }
            }
        }
        level.setBlock(new net.minecraft.core.BlockPos(0, floorY + 2, 0),
                net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR.defaultBlockState(), 3);

        // Four ritual pylons around the dais.
        for (int[] pos : new int[][]{{-11, -11}, {-11, 11}, {11, -11}, {11, 11}}) {
            int px = pos[0], pz = pos[1];
            for (int y = 1; y <= 7; y++) {
                level.setBlock(new net.minecraft.core.BlockPos(px, floorY + y, pz),
                        y % 2 == 0 ? net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 3);
            }
            level.setBlock(new net.minecraft.core.BlockPos(px, floorY + 8, pz),
                    net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
        }

        // Clear the spawn/arena centre so players and the boss never appear inside net.minecraft.world.level.block.Blocks.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 3, z), air, 3);
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 4, z), air, 3);
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 5, z), air, 3);
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 6, z), air, 3);
            }
        }

        // New Prime Citadel: an ancient fortress and throne shrine beyond the arena's eastern gate.
        buildPrimeCitadel(level, floorY, air);
    }

    private static void buildPrimeCitadel(net.minecraft.server.level.ServerLevel level, int floorY,
                                          net.minecraft.world.level.block.state.BlockState air) {
        final int centerZ = 39;
        var bricks = net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        var dark = net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        var accent = net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN.defaultBlockState();
        var trim = net.minecraft.world.level.block.Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();

        // Open a five-block-wide passage through the arena's eastern wall and connect it to the citadel.
        for (int z = 24; z <= 32; z++) {
            for (int x = -3; x <= 3; x++) {
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY, z), bricks, 3);
                for (int y = 1; y <= 10; y++) level.setBlock(new net.minecraft.core.BlockPos(x, floorY + y, z), air, 3);
                if (Math.abs(x) == 3) {
                    level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 1, z), dark, 3);
                    level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 2, z), accent, 3);
                }
            }
        }

        // Broad 19x19 foundation, outer rim and fortified walls.
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                int worldZ = centerZ + z;
                level.setBlock(new net.minecraft.core.BlockPos(x, floorY, worldZ),
                        Math.max(Math.abs(x), Math.abs(z)) >= 8 ? accent : bricks, 3);
                boolean wall = Math.abs(x) == 9 || Math.abs(z) == 9;
                for (int y = 1; y <= 8; y++) {
                    var pos = new net.minecraft.core.BlockPos(x, floorY + y, worldZ);
                    if (wall) {
                        boolean pillar = (Math.abs(x) == 9 && z % 4 == 0)
                                || (Math.abs(z) == 9 && x % 4 == 0);
                        level.setBlock(pos, pillar && y % 3 == 0 ? accent : bricks, 3);
                    } else {
                        level.setBlock(pos, air, 3);
                    }
                }
            }
        }

        // Front entrance arch.
        for (int side : new int[]{-1, 1}) {
            for (int y = 1; y <= 10; y++) {
                for (int dx = 0; dx <= 1; dx++) {
                    level.setBlock(new net.minecraft.core.BlockPos(side * (3 + dx), floorY + y, centerZ - 9),
                            y % 3 == 0 ? accent : dark, 3);
                }
            }
        }
        for (int x = -4; x <= 4; x++) {
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 10, centerZ - 9), trim, 3);
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 11, centerZ - 9),
                    net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
        }

        // Four corner watchtowers with glowing crowns.
        for (int cx : new int[]{-7, 7}) {
            for (int cz : new int[]{centerZ - 7, centerZ + 7}) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                        for (int y = 1; y <= 13; y++) {
                            var pos = new net.minecraft.core.BlockPos(cx + dx, floorY + y, cz + dz);
                            level.setBlock(pos, edge ? (y % 4 == 0 ? accent : dark) : air, 3);
                        }
                    }
                }
                level.setBlock(new net.minecraft.core.BlockPos(cx, floorY + 14, cz),
                        net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), 3);
                level.setBlock(new net.minecraft.core.BlockPos(cx, floorY + 15, cz),
                        net.minecraft.world.level.block.Blocks.END_ROD.defaultBlockState(), 3);
            }
        }

        // Central throne platform and a tall, hollow-backed monument.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                if (x * x + z * z <= 25) {
                    level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 1, centerZ + z),
                            x * x + z * z > 16 ? dark : accent, 3);
                }
            }
        }
        for (int y = 1; y <= 18; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                    var pos = new net.minecraft.core.BlockPos(x, floorY + y, centerZ + z);
                    level.setBlock(pos, edge ? (y % 4 == 0 ? accent : bricks) : air, 3);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 19, centerZ), trim, 3);
            level.setBlock(new net.minecraft.core.BlockPos(x, floorY + 20, centerZ),
                    net.minecraft.world.level.block.Blocks.END_ROD.defaultBlockState(), 3);
        }
        level.setBlock(new net.minecraft.core.BlockPos(0, floorY + 2, centerZ),
                net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR.defaultBlockState(), 3);
        level.setBlock(new net.minecraft.core.BlockPos(0, floorY + 3, centerZ),
                net.minecraft.world.level.block.Blocks.SOUL_LANTERN.defaultBlockState(), 3);
    }

    private static boolean yIsLanternSlot(int x, int z) {
        return (Math.abs(x * 3 + z) % 11) == 0;
    }

}
