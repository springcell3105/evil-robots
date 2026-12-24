package com.springcell.evilrobots;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public class RobotCommands {
    private static final String DEATH_SPECTATOR_TAG = "evilrobots_death_spectator";
    private static final String SAFE_MODE_TAG = "evilrobots_safe_mode";
    private static final String ROBOT_DEATH_PENDING = "evilrobots_robot_death_pending";
    private static final Map<UUID, UUID> ROBOT_CONTROLLERS = new HashMap<>();
    private static final Map<UUID, UUID> PLAYER_CONTROLLERS = new HashMap<>();

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("robotvariant")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("variant", StringArgumentType.word())
                        .executes(context -> {
                            String variant = StringArgumentType.getString(context, "variant").toLowerCase();
                            if (!java.util.Set.of("springcell4216", "furkanprime", "itsselo2", "buyukpopeyes").contains(variant)) {
                                context.getSource().sendFailure(Component.literal("Geçersiz robot. Seçenekler: springcell4216, furkanprime, itsselo2, buyukpopeyes"));
                                return 0;
                            }
                            var source = context.getSource();
                            var level = source.getLevel();
                            var pos = source.getPosition();
                            var box = new net.minecraft.world.phys.AABB(pos.x - 8, pos.y - 8, pos.z - 8, pos.x + 8, pos.y + 8, pos.z + 8);
                            EvilRobotEntity robot = level.getEntitiesOfClass(EvilRobotEntity.class, box)
                                    .stream().min((a, b) -> Double.compare(source.getPosition().distanceToSqr(a.position()),
                                            source.getPosition().distanceToSqr(b.position()))).orElse(null);
                            if (robot == null) {
                                source.sendFailure(Component.literal("Yakınında 8 blok içinde robot yok."));
                                return 0;
                            }
                            robot.setRobotVariant(variant);
                            source.sendSuccess(() -> Component.literal("§aRobot kimliği ayarlandı: " + variant), true);
                            return 1;
                        })));

        event.getDispatcher().register(Commands.literal("summonrobots")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    var center = source.getPosition();
                    String[] variants = {
                            "buyukpopeyes", "itsselo2", "furkanprime", "springcell4216"
                    };
                    double[][] offsets = {
                            {2.5D, 0.0D}, {0.0D, 2.5D}, {-2.5D, 0.0D}, {0.0D, -2.5D}
                    };
                    int spawned = 0;
                    for (int i = 0; i < variants.length; i++) {
                        EvilRobotEntity robot = ModEntities.EVIL_ROBOT.get().create(level);
                        if (robot == null) continue;
                        robot.setRobotVariant(variants[i]);
                        robot.moveTo(center.x + offsets[i][0], center.y, center.z + offsets[i][1], 0.0F, 0.0F);
                        if (level.addFreshEntity(robot)) spawned++;
                    }
                    if (spawned == variants.length) {
                        source.sendSuccess(() -> Component.literal("§aDört robot da çağrıldı: Büyükkfc, itsselo2, Furkanprime ve Springcell4216!"), true);
                        return spawned;
                    }
                    source.sendFailure(Component.literal("§cDört robottan yalnızca " + spawned + " tanesi çağrılabildi."));
                    return spawned;
                }));

        event.getDispatcher().register(Commands.literal("start")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var server = context.getSource().getServer();
                    Set<String> requiredVariants = Set.of(
                            "springcell4216", "furkanprime", "itsselo2", "buyukpopeyes");
                    Set<String> preparedVariants = new HashSet<>();
                    java.util.List<EvilRobotEntity> allRobots = new java.util.ArrayList<>();

                    // Yalnızca yüklenmiş entity'leri dolaş; dünya boyutunda dev AABB sorgusu yapma.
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
                            String variant = robot.getRobotVariant();
                            if (!requiredVariants.contains(variant)) {
                                context.getSource().sendFailure(Component.literal(
                                        "§cBaşlatılamadı! Bir robotun varyantı ayarlanmamış. /robotvariant ile dört varyantı tamamla."));
                                return 0;
                            }
                            preparedVariants.add(variant);
                        }
                    }

                    if (allRobots.isEmpty()) {
                        context.getSource().sendFailure(Component.literal(
                                "§cBaşlatılamadı! Önce dört robot varyantını da oluşturup hazırlamalısın."));
                        return 0;
                    }

                    Set<String> missingVariants = new HashSet<>(requiredVariants);
                    missingVariants.removeAll(preparedVariants);
                    if (!missingVariants.isEmpty()) {
                        context.getSource().sendFailure(Component.literal(
                                "§cBaşlatılamadı! Dört robot varyantının tamamı hazır değil. Eksik varyant sayısı: "
                                        + missingVariants.size() + "."));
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
                    ROBOT_CONTROLLERS.clear();
                    PLAYER_CONTROLLERS.clear();
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        if (player.getCamera() != player) player.setCamera(player);
                        TraitorSystem.clearTraitorState(player);
                        if (player.getPersistentData().getBoolean(DEATH_SPECTATOR_TAG)) {
                            player.getPersistentData().remove(DEATH_SPECTATOR_TAG);
                            player.setGameMode(GameType.SURVIVAL);
                        }
                    }
                    context.getSource().sendSuccess(() -> Component.literal("§aRobotlar durduruldu; ele geçirilen oyuncular serbest!"), true);
                    return count;
                }));

        event.getDispatcher().register(Commands.literal("unpossess")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (player.getCamera() == player) {
                        context.getSource().sendFailure(Component.literal("Şu anda başka bir varlığı kontrol etmiyorsun."));
                        return 0;
                    }
                    releaseControl(player);
                    context.getSource().sendSuccess(() -> Component.literal("§aUzaktan kontrolü bıraktın."), false);
                    return 1;
                }));

        event.getDispatcher().register(Commands.literal("possess")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!player.isSpectator()) {
                        context.getSource().sendFailure(Component.literal("Önce /gamemode spectator ile Spectator moduna geçmelisin. Böylece ölmeden de deneyebilirsin."));
                        return 0;
                    }
                    EvilRobotEntity robot = player.serverLevel().getEntitiesOfClass(EvilRobotEntity.class,
                                    player.getBoundingBox().inflate(64))
                            .stream().filter(EvilRobotEntity::hasMalfunctioned)
                            .min((a, b) -> Double.compare(player.distanceToSqr(a), player.distanceToSqr(b)))
                            .orElse(null);
                    if (robot == null) {
                        context.getSource().sendFailure(Component.literal("64 blok içinde bozulmuş robot bulunamadı. Hedefleri görmek için /possess yazıp boşluk bırak."));
                        return 0;
                    }
                    return possessRobot(player, robot, context.getSource());
                })
                .then(Commands.argument("target", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            ServerPlayer player = context.getSource().getPlayer();
                            if (player == null || !player.isSpectator()) return builder.buildFuture();
                            String remaining = builder.getRemainingLowerCase();
                            for (EvilRobotEntity robot : player.serverLevel().getEntitiesOfClass(EvilRobotEntity.class,
                                    player.getBoundingBox().inflate(128))) {
                                if (robot.hasMalfunctioned()) {
                                    String option = "robot_" + robot.getId();
                                    if (option.toLowerCase().startsWith(remaining)) {
                                        builder.suggest(option, Component.literal("Evil Robot: " + robot.getName().getString()));
                                    }
                                }
                            }
                            // Oyuncu bedenini ele geçirme önerileri; çalıştırma davranışı ayrı olarak tamamlanacak.
                            for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
                                if (online == player) continue;
                                String name = online.getGameProfile().getName();
                                if (name.toLowerCase(java.util.Locale.ROOT).startsWith(remaining)) {
                                    builder.suggest(name, Component.literal("Oyuncu bedeni: " + name));
                                }
                            }
                            return builder.buildFuture();
                        })
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            if (!player.isSpectator()) {
                                context.getSource().sendFailure(Component.literal("Önce /gamemode spectator ile Spectator moduna geçmelisin."));
                                return 0;
                            }
                            String target = StringArgumentType.getString(context, "target");
                            if (target.startsWith("robot_")) {
                                try {
                                    int entityId = Integer.parseInt(target.substring("robot_".length()));
                                    var entity = player.serverLevel().getEntity(entityId);
                                    if (entity instanceof EvilRobotEntity robot && robot.hasMalfunctioned()) {
                                        return possessRobot(player, robot, context.getSource());
                                    }
                                } catch (NumberFormatException ignored) {
                                    // Invalid robot target; report below.
                                }
                                context.getSource().sendFailure(Component.literal("Bu Evil Robot artık mevcut değil veya ele geçirilemez."));
                                return 0;
                            }
                            ServerPlayer targetPlayer = player.getServer().getPlayerList().getPlayerByName(target);
                            if (targetPlayer != null && targetPlayer != player) {
                                return possessPlayer(player, targetPlayer, context.getSource());
                            }
                            context.getSource().sendFailure(Component.literal("Hedef bulunamadı, çevrimdışı veya kontrol edilemiyor."));
                            return 0;
                        })));
    }

    private static int possessRobot(ServerPlayer player, EvilRobotEntity robot,
                                    net.minecraft.commands.CommandSourceStack source) {
        if (robot.level() != player.level()) {
            source.sendFailure(Component.literal("Bu robot başka bir boyutta."));
            return 0;
        }
        if (!acquireControl(player, robot)) {
            source.sendFailure(Component.literal("Bu robot şu anda başka bir oyuncu tarafından kontrol ediliyor."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("§a" + robot.getName().getString()
                + " kontrolüne geçtin. WASD: hareket, Space: yüksel, Shift: alçal, sol tık: saldırı. Kamera robotun gözünden."), false);
        return 1;
    }


    private static int possessPlayer(ServerPlayer controller, ServerPlayer target,
                                     net.minecraft.commands.CommandSourceStack source) {
        if (controller == target || target.isSpectator() || target.isRemoved()
                || target.level() != controller.level()) {
            source.sendFailure(Component.literal("Bu oyuncunun bedeni şu anda kontrol edilemiyor."));
            return 0;
        }
        UUID targetId = target.getUUID();
        UUID currentControllerId = PLAYER_CONTROLLERS.get(targetId);
        if (currentControllerId != null && !currentControllerId.equals(controller.getUUID())) {
            ServerPlayer current = controller.getServer().getPlayerList().getPlayer(currentControllerId);
            if (current != null && current.isSpectator() && current.getCamera() == target) {
                source.sendFailure(Component.literal("Bu oyuncu zaten başka biri tarafından kontrol ediliyor."));
                return 0;
            }
            PLAYER_CONTROLLERS.remove(targetId);
        }
        releaseControl(controller);
        controller.stopRiding();
        controller.setCamera(target);
        PLAYER_CONTROLLERS.put(targetId, controller.getUUID());
        source.sendSuccess(() -> Component.literal("§a" + target.getGameProfile().getName()
                + " oyuncusunun kontrolünü aldın. WASD: hareket, Space: zıpla, Shift: eğil, sol tık: saldırı. /unpossess ile çık."), false);
        return 1;
    }

    private static boolean acquireControl(ServerPlayer player, EvilRobotEntity robot) {
        UUID robotId = robot.getUUID();
        UUID playerId = player.getUUID();
        UUID currentControllerId = ROBOT_CONTROLLERS.get(robotId);
        if (currentControllerId != null && !currentControllerId.equals(playerId)) {
            ServerPlayer currentController = player.getServer().getPlayerList().getPlayer(currentControllerId);
            if (currentController != null && currentController.isSpectator()
                    && currentController.getCamera() == robot) {
                return false;
            }
            ROBOT_CONTROLLERS.remove(robotId);
        }

        releaseControl(player);
        player.stopRiding();
        player.setCamera(robot);
        ROBOT_CONTROLLERS.put(robotId, playerId);
        return true;
    }

    private static void releaseControl(ServerPlayer player) {
        UUID playerId = player.getUUID();
        ROBOT_CONTROLLERS.entrySet().removeIf(entry -> entry.getValue().equals(playerId));
        PLAYER_CONTROLLERS.entrySet().removeIf(entry -> entry.getValue().equals(playerId));
        if (player.getCamera() != player) player.setCamera(player);
    }

    @SubscribeEvent
    public static void onSpectatorRightClickRobot(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSpectator()) return;
        if (!(event.getTarget() instanceof EvilRobotEntity robot) || !robot.hasMalfunctioned()) return;
        if (!acquireControl(player, robot)) {
            player.sendSystemMessage(Component.literal("§cBu robot şu anda başka bir oyuncu tarafından kontrol ediliyor."));
        } else {
            player.sendSystemMessage(Component.literal("§a" + robot.getName().getString()
                    + " kontrolüne geçtin. WASD: hareket, Space: yüksel, Shift: alçal, sol tık: saldırı."));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UUID playerId = player.getUUID();
            ROBOT_CONTROLLERS.entrySet().removeIf(entry -> entry.getValue().equals(playerId));
            PLAYER_CONTROLLERS.entrySet().removeIf(entry -> entry.getValue().equals(playerId));
            UUID controllerId = PLAYER_CONTROLLERS.remove(playerId);
            if (controllerId != null && player.getServer() != null) {
                ServerPlayer controller = player.getServer().getPlayerList().getPlayer(controllerId);
                if (controller != null && controller.getCamera() == player) controller.setCamera(controller);
            }
        }
    }

    @SubscribeEvent
    public static void onDragonDeath(LivingDeathEvent event) {
        if (event.getEntity().getType() != EntityType.ENDER_DRAGON) return;
        net.minecraft.world.entity.Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer)) killer = event.getSource().getDirectEntity();
        if (killer instanceof ServerPlayer player) {
            player.getPersistentData().putBoolean(SAFE_MODE_TAG, true);
            player.sendSystemMessage(Component.literal("§aEnder Dragon'u yendin! Evil Robots artık seni hedef almayacak."));
        }
    }

    @SubscribeEvent
    public static void onRobotDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) return;
        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof EvilRobotEntity)) killer = event.getSource().getDirectEntity();
        if (killer instanceof EvilRobotEntity) {
            victim.getPersistentData().putBoolean(ROBOT_DEATH_PENDING, true);
            releaseControl(victim);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (event.getOriginal().getPersistentData().getBoolean(ROBOT_DEATH_PENDING)) {
            event.getEntity().getPersistentData().putBoolean(ROBOT_DEATH_PENDING, true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        releaseControl(player);
        if (!player.getPersistentData().getBoolean(ROBOT_DEATH_PENDING)) return;
        player.getPersistentData().remove(ROBOT_DEATH_PENDING);
        player.getPersistentData().putBoolean(DEATH_SPECTATOR_TAG, true);
        player.setGameMode(GameType.SPECTATOR);
        player.sendSystemMessage(Component.literal("§7Bir robot tarafından öldürüldün! Spectator modundasın. Robot kontrolü için /possess kullanabilirsin."));
    }
}
