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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.nbt.CompoundTag;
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

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public class RobotCommands {
    private static final String DEATH_SPECTATOR_TAG = "evilrobots_death_spectator";
    private static final String SAFE_MODE_TAG = "evilrobots_safe_mode";
    private static final String ROBOT_DEATH_PENDING = "evilrobots_robot_death_pending";
    private static final String POSSESSED = "evilrobots_possessed";
    private static final String POSSESSION_DATA = "evilrobots_possession_data";
    private static final String HIDDEN_TEAM_PREFIX = "er_";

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
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        if (player.getPersistentData().getBoolean(POSSESSED)) releaseRobot(player);
                        restoreControlledPlayer(player);
                        if (player.getCamera() != player) player.setCamera(player);
                        restorePossessedTarget(player);
                        TraitorSystem.clearTraitorState(player);
                        if (player.getPersistentData().getBoolean(DEATH_SPECTATOR_TAG)) {
                            player.getPersistentData().remove(DEATH_SPECTATOR_TAG);
                            player.setGameMode(GameType.SURVIVAL);
                        }
                    }
                    context.getSource().sendSuccess(() -> Component.literal("§aRobotlar durduruldu; ele geçirilen oyuncular serbest!"), true);
                    return count;
                }));

        event.getDispatcher().register(Commands.literal("possess")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                context.getSource().getServer().getPlayerList().getPlayers().stream()
                                        .map(ServerPlayer::getGameProfile).map(com.mojang.authlib.GameProfile::getName),
                                builder))
                        .executes(context -> {
                            ServerPlayer controller = context.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(context, "player");
                            ServerPlayer target = controller.server.getPlayerList().getPlayerByName(name);
                            if (target == null) {
                                context.getSource().sendFailure(Component.literal("Bu oyuncu çevrimiçi değil."));
                                return 0;
                            }
                            if (!possessPlayer(controller, target)) {
                                context.getSource().sendFailure(Component.literal("Bu oyuncuyu kontrol edemezsin. Spectator olmalı ve başka bir kontrol oturumu açık olmamalı."));
                                return 0;
                            }
                            context.getSource().sendSuccess(() -> Component.literal("§a" + target.getGameProfile().getName()
                                    + " oyuncusunu kontrol ediyorsun. Çıkmak için /unpossess."), false);
                            return 1;
                        })));

        event.getDispatcher().register(Commands.literal("unpossess")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (player.getPersistentData().getBoolean(POSSESSED)) {
                        releaseRobot(player);
                        context.getSource().sendSuccess(() -> Component.literal("§aRobot formundan çıktın."), false);
                        return 1;
                    }
                    String possessedPlayer = player.getPersistentData().getString("evilrobots_possessed_player");
                    if (!possessedPlayer.isEmpty()) {
                        try {
                            ServerPlayer target = player.server.getPlayerList().getPlayer(java.util.UUID.fromString(possessedPlayer));
                            if (target != null) restorePossessedTarget(target);
                        } catch (IllegalArgumentException ignored) {}
                        player.getPersistentData().remove("evilrobots_possessed_player");
                        player.getPersistentData().remove("evilrobots_target_was_creative");
                        player.setCamera(player);
                        context.getSource().sendSuccess(() -> Component.literal("§aOyuncu kontrolünden çıktın."), false);
                        return 1;
                    }
                    if (player.getCamera() != player) {
                        player.setCamera(player);
                        context.getSource().sendSuccess(() -> Component.literal("§aRobot kamerasından çıktın."), false);
                        return 1;
                    }
                    context.getSource().sendFailure(Component.literal("Şu anda bir robotu kontrol etmiyorsun."));
                    return 0;
                }));


    }


    @SubscribeEvent
    public static void onSpectatorRightClickPlayer(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer controller) || !controller.isSpectator()) return;
        if (!(event.getTarget() instanceof ServerPlayer target)) return;
        if (!possessPlayer(controller, target)) return;
        controller.sendSystemMessage(Component.literal("§a" + target.getGameProfile().getName()
                + " oyuncusunu kontrol ediyorsun. Çıkmak için /unpossess."));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static boolean possessPlayer(ServerPlayer controller, ServerPlayer target) {
        if (controller == target || !controller.isSpectator()) return false;
        var controllerData = controller.getPersistentData();
        var targetData = target.getPersistentData();
        if (controllerData.getBoolean(POSSESSED)
                || !controllerData.getString("evilrobots_possessed_player").isEmpty()
                || targetData.getBoolean("evilrobots_possession_spectator")) return false;

        targetData.putInt("evilrobots_original_gamemode", target.gameMode.getGameModeForPlayer().getId());
        targetData.putBoolean("evilrobots_original_creative", target.isCreative());
        targetData.putBoolean("evilrobots_possession_spectator", true);
        target.setGameMode(GameType.SPECTATOR);
        controllerData.putString("evilrobots_possessed_player", target.getUUID().toString());
        controllerData.putBoolean("evilrobots_target_was_creative", target.isCreative());
        controller.setCamera(target);
        return true;
    }

    @SubscribeEvent
    public static void onSpectatorRightClickRobot(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSpectator()) return;
        if (!(event.getTarget() instanceof EvilRobotEntity robot)) return;
        if (player.getPersistentData().getBoolean(POSSESSED)) return;
        if (!robot.isActivated()) {
            player.sendSystemMessage(Component.literal("§cBu robot henüz Robot Core ile etkinleştirilmemiş."));
            return;
        }
        transformIntoRobot(player, robot);
        player.sendSystemMessage(Component.literal("§a" + robot.getName().getString()
                + " robotunu ele geçirdin! Çıkmak için /unpossess."));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }


    private static void transformIntoRobot(ServerPlayer player, EvilRobotEntity robot) {
        var data = player.getPersistentData();
        CompoundTag snapshot = new CompoundTag();
        snapshot.putDouble("maxHealth", base(player, Attributes.MAX_HEALTH));
        snapshot.putDouble("attackDamage", base(player, Attributes.ATTACK_DAMAGE));
        snapshot.putDouble("armor", base(player, Attributes.ARMOR));
        snapshot.putDouble("toughness", base(player, Attributes.ARMOR_TOUGHNESS));
        snapshot.putDouble("speed", base(player, Attributes.MOVEMENT_SPEED));
        snapshot.putDouble("flyingSpeed", base(player, Attributes.FLYING_SPEED));
        snapshot.putDouble("knockbackResistance", base(player, Attributes.KNOCKBACK_RESISTANCE));
        snapshot.putString("originalTeam", player.getTeam() == null ? "" : player.getTeam().getName());
        snapshot.putBoolean("mayfly", player.getAbilities().mayfly);
        snapshot.putBoolean("flying", player.getAbilities().flying);
        snapshot.putBoolean("instabuild", player.getAbilities().instabuild);
        data.put(POSSESSION_DATA, snapshot);
        data.putBoolean(POSSESSED, true);
        data.putString("evilrobots_robot_variant", robot.getRobotVariant());

        var scoreboard = player.serverLevel().getScoreboard();
        String teamName = HIDDEN_TEAM_PREFIX + robot.getRobotVariant();
        PlayerTeam hidden = scoreboard.getPlayerTeam(teamName);
        if (hidden == null) {
            hidden = scoreboard.addPlayerTeam(teamName);
            hidden.setNameTagVisibility(Team.Visibility.NEVER);
            hidden.setDeathMessageVisibility(Team.Visibility.NEVER);
        }
        scoreboard.addPlayerToTeam(player.getScoreboardName(), hidden);

        setBase(player, Attributes.MAX_HEALTH, robot.getMaxHealth());
        setBase(player, Attributes.ATTACK_DAMAGE, robot.getAttribute(Attributes.ATTACK_DAMAGE).getValue());
        setBase(player, Attributes.ARMOR, robot.getAttribute(Attributes.ARMOR).getValue());
        setBase(player, Attributes.ARMOR_TOUGHNESS, robot.getAttribute(Attributes.ARMOR_TOUGHNESS).getValue());
        setBase(player, Attributes.MOVEMENT_SPEED, robot.getAttribute(Attributes.MOVEMENT_SPEED).getValue());
        setBase(player, Attributes.FLYING_SPEED, robot.getAttribute(Attributes.FLYING_SPEED).getValue());
        setBase(player, Attributes.KNOCKBACK_RESISTANCE, robot.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue());
        player.setHealth(player.getMaxHealth());
        player.teleportTo(robot.getX(), robot.getY(), robot.getZ());
        player.setYRot(robot.getYRot());
        player.setXRot(robot.getXRot());
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().instabuild = false;
        player.onUpdateAbilities();
        robot.discard();
    }

    private static double base(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        return instance == null ? 0.0D : instance.getBaseValue();
    }

    private static void setBase(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private static void releaseRobot(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.getBoolean(POSSESSED)) return;
        CompoundTag snapshot = data.getCompound(POSSESSION_DATA);
        setBase(player, Attributes.MAX_HEALTH, snapshot.getDouble("maxHealth"));
        setBase(player, Attributes.ATTACK_DAMAGE, snapshot.getDouble("attackDamage"));
        setBase(player, Attributes.ARMOR, snapshot.getDouble("armor"));
        setBase(player, Attributes.ARMOR_TOUGHNESS, snapshot.getDouble("toughness"));
        setBase(player, Attributes.MOVEMENT_SPEED, snapshot.getDouble("speed"));
        setBase(player, Attributes.FLYING_SPEED, snapshot.getDouble("flyingSpeed"));
        setBase(player, Attributes.KNOCKBACK_RESISTANCE, snapshot.getDouble("knockbackResistance"));
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        player.getAbilities().mayfly = snapshot.getBoolean("mayfly");
        player.getAbilities().flying = snapshot.getBoolean("flying") && snapshot.getBoolean("mayfly");
        player.getAbilities().instabuild = snapshot.getBoolean("instabuild");
        player.onUpdateAbilities();
        var scoreboard = player.serverLevel().getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(HIDDEN_TEAM_PREFIX + data.getString("evilrobots_robot_variant"));
        if (team != null) scoreboard.removePlayerFromTeam(player.getScoreboardName(), team);
        String originalTeam = snapshot.getString("originalTeam");
        PlayerTeam previousTeam = originalTeam.isEmpty() ? null : scoreboard.getPlayerTeam(originalTeam);
        if (previousTeam != null) scoreboard.addPlayerToTeam(player.getScoreboardName(), previousTeam);
        data.remove(POSSESSED);
        data.remove(POSSESSION_DATA);
        data.remove("evilrobots_robot_variant");
        player.setGameMode(GameType.SPECTATOR);
    }


    @SubscribeEvent
    public static void restorePossessedPlayerOnControllerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer controller)) return;
        String targetId = controller.getPersistentData().getString("evilrobots_possessed_player");
        if (targetId.isEmpty()) return;
        try {
            ServerPlayer target = controller.server.getPlayerList().getPlayer(java.util.UUID.fromString(targetId));
            if (target != null && target.getPersistentData().getBoolean("evilrobots_possession_spectator")) {
                target.setGameMode(target.getPersistentData().getBoolean("evilrobots_original_creative")
                        ? GameType.CREATIVE : GameType.SURVIVAL);
                target.getPersistentData().remove("evilrobots_possession_spectator");
                target.getPersistentData().remove("evilrobots_original_creative");
            }
        } catch (IllegalArgumentException ignored) {}
    }

    @SubscribeEvent
    public static void restoreAfterTargetLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)) return;
        restorePossessedTarget(target);
    }

    private static void restoreControlledPlayer(ServerPlayer controller) {
        String targetId = controller.getPersistentData().getString("evilrobots_possessed_player");
        if (targetId.isEmpty()) return;
        try {
            ServerPlayer target = controller.server.getPlayerList().getPlayer(java.util.UUID.fromString(targetId));
            if (target != null) restorePossessedTarget(target);
        } catch (IllegalArgumentException ignored) {
            // Clear stale controller references without interrupting server shutdown or restart.
        }
        controller.getPersistentData().remove("evilrobots_possessed_player");
        controller.getPersistentData().remove("evilrobots_target_was_creative");
    }

    private static void restorePossessedTarget(ServerPlayer target) {
        var data = target.getPersistentData();
        if (!data.getBoolean("evilrobots_possession_spectator")) return;
        int gameModeId = data.contains("evilrobots_original_gamemode")
                ? data.getInt("evilrobots_original_gamemode")
                : (data.getBoolean("evilrobots_original_creative") ? GameType.CREATIVE.getId() : GameType.SURVIVAL.getId());
        GameType originalMode = GameType.byId(gameModeId);
        target.setGameMode(originalMode == null ? GameType.SURVIVAL : originalMode);
        data.remove("evilrobots_possession_spectator");
        data.remove("evilrobots_original_creative");
        data.remove("evilrobots_original_gamemode");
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
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.getPersistentData().getBoolean(ROBOT_DEATH_PENDING)) return;
        player.getPersistentData().remove(ROBOT_DEATH_PENDING);
        player.getPersistentData().putBoolean(DEATH_SPECTATOR_TAG, true);
        player.setGameMode(GameType.SPECTATOR);
        player.sendSystemMessage(Component.literal("§7Bir robot tarafından öldürüldün! Spectator modundasın. Robot kontrolü için Spectator modunda robota sağ tıkla."));
    }
}
