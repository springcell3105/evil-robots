package com.springcell.evilrobots;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.event.FurkanPrimeArrival;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.world.level.GameType;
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
        event.getDispatcher().register(Commands.literal("primenpc")
                .requires(source -> source.hasPermission(2) && source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    var source = context.getSource();
                    ServerPlayer player = source.getPlayerOrException();
                    var level = source.getLevel();
                    if (FurkanPrimeArrival.hasSpawned(player.server)) {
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
                    source.sendSuccess(() -> Component.literal("§aFurkan Prime NPC çağrıldı! Hikâye başladı."), true);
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
                        if (player.getPersistentData().getBoolean("evilrobots_player_form")) releasePlayerPossession(player);
                        else if (player.getPersistentData().getBoolean(POSSESSED)) releaseRobot(player);
                        restoreControlledPlayer(player);
                        restorePossessedTarget(player);
                        TraitorSystem.clearTraitorState(player);
                        if (player.getPersistentData().getBoolean(DEATH_SPECTATOR_TAG)) {
                            player.getPersistentData().remove(DEATH_SPECTATOR_TAG);
                            player.setGameMode(GameType.SURVIVAL);
                        }
                    }
                    context.getSource().sendSuccess(() -> Component.literal("§aRobotlar durduruldu; dönüşümdeki oyuncular serbest!"), true);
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
                                context.getSource().sendFailure(Component.literal("Bu oyuncuya dönüşemezsin. Sen Spectator olmalısın ve hedef başka bir dönüşüm oturumunda olmamalı."));
                                return 0;
                            }
                            context.getSource().sendSuccess(() -> Component.literal("§a" + target.getGameProfile().getName()
                                    + " görünümünü, özelliklerini ve envanterini aldın. Çıkmak için /unpossess."), false);
                            return 1;
                        })));

        event.getDispatcher().register(Commands.literal("unpossess")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (player.getPersistentData().getBoolean("evilrobots_player_form")) {
                        releasePlayerPossession(player);
                        context.getSource().sendSuccess(() -> Component.literal("§aOyuncu formundan çıktın; envanterler ve özellikler geri yüklendi."), false);
                        return 1;
                    }
                    if (player.getPersistentData().getBoolean(POSSESSED)) {
                        releaseRobot(player);
                        context.getSource().sendSuccess(() -> Component.literal("§aRobot formundan çıktın."), false);
                        return 1;
                    }
                    context.getSource().sendFailure(Component.literal("Şu anda bir dönüşüm formunda değilsin."));
                    return 0;
                }));


    }


    @SubscribeEvent
    public static void onSpectatorRightClickPlayer(PlayerInteractEvent.EntityInteract event) {
        // EntityInteract is fired for both hands and on both logical sides.
        // Handle only the server-side main-hand interaction to prevent duplicate attempts.
        if (event.getLevel().isClientSide || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer controller) || !controller.isSpectator()) return;
        if (!(event.getTarget() instanceof ServerPlayer target)) return;
        if (controller.getPersistentData().getBoolean(POSSESSED)
                || controller.getPersistentData().getBoolean("evilrobots_player_form")) return;

        if (!possessPlayer(controller, target)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        controller.sendSystemMessage(Component.literal("§a" + target.getGameProfile().getName()
                + " görünümünü, özelliklerini ve envanterini aldın. Çıkmak için /unpossess."));
    }

    private static boolean possessPlayer(ServerPlayer controller, ServerPlayer target) {
        if (controller == target || !controller.isSpectator() || !target.isAlive()) return false;
        var controllerData = controller.getPersistentData();
        var targetData = target.getPersistentData();
        if (controllerData.getBoolean(POSSESSED)
                || !controllerData.getString("evilrobots_possessed_player").isEmpty()
                || targetData.getBoolean(POSSESSED)
                || targetData.getBoolean("evilrobots_player_form")
                || targetData.getBoolean("evilrobots_possession_spectator")
                || !targetData.getString("evilrobots_controlled_by").isEmpty()) return false;

        CompoundTag snapshot = capturePlayerState(controller);
        snapshot.putString("targetId", target.getUUID().toString());
        controllerData.put(POSSESSION_DATA, snapshot);
        controllerData.putString("evilrobots_possessed_player", target.getUUID().toString());

        CompoundTag targetSnapshot = capturePlayerState(target);
        targetSnapshot.putInt("originalGameMode", target.gameMode.getGameModeForPlayer().getId());
        targetData.put("evilrobots_possession_target_snapshot", targetSnapshot);
        targetData.putBoolean("evilrobots_possession_spectator", true);
        targetData.putString("evilrobots_controlled_by", controller.getUUID().toString());

        // Controller receives the target's inventory and combat/movement attributes.
        copyInventory(target, controller);
        copyAttributes(target, controller);
        controller.setHealth(Math.min(target.getHealth(), controller.getMaxHealth()));
        controller.getAbilities().mayfly = target.getAbilities().mayfly;
        controller.getAbilities().flying = target.getAbilities().flying;
        controller.getAbilities().instabuild = target.getAbilities().instabuild;
        controller.onUpdateAbilities();

        // Use the target's skin texture properties for the controller's player profile.
        controller.getGameProfile().getProperties().removeAll("textures");
        for (var property : target.getGameProfile().getProperties().get("textures")) {
            controller.getGameProfile().getProperties().put("textures", property);
        }
        controller.server.getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(java.util.List.of(controller.getUUID())));
        controller.server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER, controller));

        // Mark the controller's own player body as a possessed-player form for the HUD.
        var scoreboard = controller.serverLevel().getScoreboard();
        PlayerTeam formTeam = scoreboard.getPlayerTeam("er_playerform");
        if (formTeam == null) {
            formTeam = scoreboard.addPlayerTeam("er_playerform");
            formTeam.setNameTagVisibility(Team.Visibility.NEVER);
            formTeam.setDeathMessageVisibility(Team.Visibility.NEVER);
        }
        scoreboard.addPlayerToTeam(controller.getScoreboardName(), formTeam);

        target.getInventory().clearContent();
        target.setGameMode(GameType.SPECTATOR);
        target.sendSystemMessage(Component.literal("§7Görünümün ve envanterin geçici olarak başka oyuncuya aktarıldı; Spectator modundasın."));
        // Move the controller's actual player body to the target's exact position and dimension.
        controller.teleportTo(target.serverLevel(), target.getX(), target.getY(), target.getZ(),
                Set.of(), target.getYRot(), target.getXRot());
        controller.setGameMode(GameType.SURVIVAL);
        controllerData.putBoolean(POSSESSED, true);
        controllerData.putBoolean("evilrobots_player_form", true);
        return true;
    }

    private static CompoundTag capturePlayerState(ServerPlayer player) {
        CompoundTag snapshot = new CompoundTag();
        snapshot.putDouble("maxHealth", base(player, Attributes.MAX_HEALTH));
        snapshot.putDouble("health", player.getHealth());
        snapshot.putDouble("attackDamage", base(player, Attributes.ATTACK_DAMAGE));
        snapshot.putDouble("armor", base(player, Attributes.ARMOR));
        snapshot.putDouble("toughness", base(player, Attributes.ARMOR_TOUGHNESS));
        snapshot.putDouble("speed", base(player, Attributes.MOVEMENT_SPEED));
        snapshot.putDouble("flyingSpeed", base(player, Attributes.FLYING_SPEED));
        snapshot.putDouble("knockbackResistance", base(player, Attributes.KNOCKBACK_RESISTANCE));
        snapshot.putBoolean("mayfly", player.getAbilities().mayfly);
        snapshot.putBoolean("flying", player.getAbilities().flying);
        snapshot.putBoolean("instabuild", player.getAbilities().instabuild);
        snapshot.putString("team", player.getTeam() == null ? "" : player.getTeam().getName());
        snapshot.putInt("originalGameMode", player.gameMode.getGameModeForPlayer().getId());
        snapshot.putString("originalDimension", player.serverLevel().dimension().location().toString());
        snapshot.putDouble("originalX", player.getX());
        snapshot.putDouble("originalY", player.getY());
        snapshot.putDouble("originalZ", player.getZ());
        snapshot.putFloat("originalYaw", player.getYRot());
        snapshot.putFloat("originalPitch", player.getXRot());
        snapshot.put("inventory", player.getInventory().save(new ListTag()));
        snapshot.putInt("selectedSlot", player.getInventory().selected);
        ListTag skinTextures = new ListTag();
        for (var property : player.getGameProfile().getProperties().get("textures")) {
            CompoundTag texture = new CompoundTag();
            texture.putString("value", property.getValue());
            texture.putBoolean("signed", property.hasSignature());
            if (property.hasSignature()) texture.putString("signature", property.getSignature());
            skinTextures.add(texture);
        }
        snapshot.put("skinTextures", skinTextures);
        return snapshot;
    }

    private static void copyInventory(ServerPlayer from, ServerPlayer to) {
        to.getInventory().clearContent();
        ListTag items = from.getInventory().save(new ListTag());
        to.getInventory().load(items);
        to.getInventory().selected = from.getInventory().selected;
        to.getInventory().setChanged();
    }

    private static void restoreInventory(ServerPlayer player, CompoundTag snapshot) {
        player.getInventory().clearContent();
        if (snapshot.contains("inventory", 9)) {
            player.getInventory().load(snapshot.getList("inventory", 10));
        }
        if (snapshot.contains("selectedSlot")) {
            player.getInventory().selected = net.minecraft.util.Mth.clamp(snapshot.getInt("selectedSlot"), 0, 8);
        }
        player.getInventory().setChanged();
    }

    private static void copyAttributes(ServerPlayer from, ServerPlayer to) {
        setBase(to, Attributes.MAX_HEALTH, base(from, Attributes.MAX_HEALTH));
        setBase(to, Attributes.ATTACK_DAMAGE, base(from, Attributes.ATTACK_DAMAGE));
        setBase(to, Attributes.ARMOR, base(from, Attributes.ARMOR));
        setBase(to, Attributes.ARMOR_TOUGHNESS, base(from, Attributes.ARMOR_TOUGHNESS));
        setBase(to, Attributes.MOVEMENT_SPEED, base(from, Attributes.MOVEMENT_SPEED));
        setBase(to, Attributes.FLYING_SPEED, base(from, Attributes.FLYING_SPEED));
        setBase(to, Attributes.KNOCKBACK_RESISTANCE, base(from, Attributes.KNOCKBACK_RESISTANCE));
    }

    private static void restorePlayerAttributes(ServerPlayer player, CompoundTag snapshot) {
        setBase(player, Attributes.MAX_HEALTH, snapshot.getDouble("maxHealth"));
        setBase(player, Attributes.ATTACK_DAMAGE, snapshot.getDouble("attackDamage"));
        setBase(player, Attributes.ARMOR, snapshot.getDouble("armor"));
        setBase(player, Attributes.ARMOR_TOUGHNESS, snapshot.getDouble("toughness"));
        setBase(player, Attributes.MOVEMENT_SPEED, snapshot.getDouble("speed"));
        setBase(player, Attributes.FLYING_SPEED, snapshot.getDouble("flyingSpeed"));
        setBase(player, Attributes.KNOCKBACK_RESISTANCE, snapshot.getDouble("knockbackResistance"));
    }

    private static void releasePlayerPossession(ServerPlayer controller) {
        var data = controller.getPersistentData();
        String targetId = data.getString("evilrobots_possessed_player");
        if (targetId.isEmpty()) return;
        CompoundTag snapshot = data.getCompound(POSSESSION_DATA);
        restorePlayerAttributes(controller, snapshot);
        controller.setHealth(Math.max(1.0F, Math.min((float) snapshot.getDouble("health"), controller.getMaxHealth())));
        restoreInventory(controller, snapshot);
        controller.getAbilities().mayfly = snapshot.getBoolean("mayfly");
        controller.getAbilities().flying = snapshot.getBoolean("flying") && snapshot.getBoolean("mayfly");
        controller.getAbilities().instabuild = snapshot.getBoolean("instabuild");
        controller.onUpdateAbilities();
        restorePlayerPosition(controller, snapshot);
        controller.getGameProfile().getProperties().removeAll("textures");
        ListTag originalTextures = snapshot.getList("skinTextures", 10);
        for (int i = 0; i < originalTextures.size(); i++) {
            CompoundTag texture = originalTextures.getCompound(i);
            var property = texture.getBoolean("signed")
                    ? new com.mojang.authlib.properties.Property("textures", texture.getString("value"), texture.getString("signature"))
                    : new com.mojang.authlib.properties.Property("textures", texture.getString("value"));
            controller.getGameProfile().getProperties().put("textures", property);
        }
        controller.server.getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(java.util.List.of(controller.getUUID())));
        controller.server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER, controller));

        var scoreboard = controller.serverLevel().getScoreboard();
        PlayerTeam formTeam = scoreboard.getPlayerTeam("er_playerform");
        if (formTeam != null) scoreboard.removePlayerFromTeam(controller.getScoreboardName(), formTeam);
        String originalTeam = snapshot.getString("team");
        PlayerTeam previousTeam = originalTeam.isEmpty() ? null : scoreboard.getPlayerTeam(originalTeam);
        if (previousTeam != null) scoreboard.addPlayerToTeam(controller.getScoreboardName(), previousTeam);

        try {
            ServerPlayer target = controller.server.getPlayerList().getPlayer(java.util.UUID.fromString(targetId));
            if (target != null) restorePossessedTarget(target);
        } catch (IllegalArgumentException ignored) {
            // A malformed or stale target UUID must not prevent the controller from being released.
        }

        data.remove(POSSESSED);
        data.remove(POSSESSION_DATA);
        data.remove("evilrobots_possessed_player");
        data.remove("evilrobots_player_form");
        GameType originalMode = GameType.byId(snapshot.getInt("originalGameMode"));
        controller.setGameMode(originalMode == null ? GameType.SPECTATOR : originalMode);
    }

    @SubscribeEvent
    public static void onSpectatorRightClickRobot(PlayerInteractEvent.EntityInteract event) {
        // Ignore client-side and off-hand callbacks; otherwise the same click can be processed twice.
        if (event.getLevel().isClientSide || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSpectator()) return;
        if (!(event.getTarget() instanceof EvilRobotEntity robot)) return;
        if (player.getPersistentData().getBoolean(POSSESSED)
                || player.getPersistentData().getBoolean("evilrobots_player_form")) return;
        // Spectator dönüşümü robot etkinleştirilmemiş olsa da çalışır.
        // Consume the interaction before removing the target entity.
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        String robotName = robot.getName().getString();
        transformIntoRobot(player, robot);
        player.sendSystemMessage(Component.literal("§a" + robotName
                + " robot formuna dönüştün! Survival modundasın. Çıkmak için /unpossess."));
    }


    @SubscribeEvent
    public static void onSpectatorRightClickRobotSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getLevel().isClientSide || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSpectator()) return;
        if (!(event.getTarget() instanceof EvilRobotEntity robot)) return;
        if (player.getPersistentData().getBoolean(POSSESSED)
                || player.getPersistentData().getBoolean("evilrobots_player_form")) return;

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        String robotName = robot.getName().getString();
        transformIntoRobot(player, robot);
        player.sendSystemMessage(Component.literal("§a" + robotName
                + " robot formuna dönüştün! Survival modundasın. Çıkmak için /unpossess."));
    }

    public static void transformIntoRobot(ServerPlayer player, EvilRobotEntity robot) {
        var data = player.getPersistentData();
        CompoundTag snapshot = new CompoundTag();
        snapshot.putDouble("maxHealth", base(player, Attributes.MAX_HEALTH));
        snapshot.putDouble("attackDamage", base(player, Attributes.ATTACK_DAMAGE));
        snapshot.putDouble("armor", base(player, Attributes.ARMOR));
        snapshot.putDouble("toughness", base(player, Attributes.ARMOR_TOUGHNESS));
        snapshot.putDouble("speed", base(player, Attributes.MOVEMENT_SPEED));
        snapshot.putDouble("flyingSpeed", base(player, Attributes.FLYING_SPEED));
        snapshot.putDouble("knockbackResistance", base(player, Attributes.KNOCKBACK_RESISTANCE));
        snapshot.putFloat("health", player.getHealth());
        snapshot.putString("originalTeam", player.getTeam() == null ? "" : player.getTeam().getName());
        snapshot.putInt("originalGameMode", player.gameMode.getGameModeForPlayer().getId());
        snapshot.putString("originalDimension", player.serverLevel().dimension().location().toString());
        snapshot.putDouble("originalX", player.getX());
        snapshot.putDouble("originalY", player.getY());
        snapshot.putDouble("originalZ", player.getZ());
        snapshot.putFloat("originalYaw", player.getYRot());
        snapshot.putFloat("originalPitch", player.getXRot());
        // Preserve the player's real inventory if the robot form ends through death/respawn.
        snapshot.put("inventory", player.getInventory().save(new ListTag()));
        snapshot.putInt("selectedSlot", player.getInventory().selected);
        snapshot.putBoolean("mayfly", player.getAbilities().mayfly);
        snapshot.putBoolean("flying", player.getAbilities().flying);
        snapshot.putBoolean("instabuild", player.getAbilities().instabuild);
        data.put(POSSESSION_DATA, snapshot);
        data.putBoolean(POSSESSED, true);
        data.putString("evilrobots_robot_variant", robot.getRobotId());

        var scoreboard = player.serverLevel().getScoreboard();
        String teamName = HIDDEN_TEAM_PREFIX + robot.getRobotId();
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

        // Teleport the player's own body to the robot's exact position/dimension.
        // This is not a mount or camera switch: the robot entity is discarded below.
        player.teleportTo((net.minecraft.server.level.ServerLevel) robot.level(), robot.getX(), robot.getY(), robot.getZ(),
                Set.of(), robot.getYRot(), robot.getXRot());
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.getAbilities().instabuild = false;
        player.onUpdateAbilities();
        // Hide the real username from the tab list while the player is in robot form.
        player.server.getPlayerList().broadcastAll(
                new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(java.util.List.of(player.getUUID())));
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
        player.setHealth(Math.min(snapshot.getFloat("health"), player.getMaxHealth()));
        restoreInventory(player, snapshot);
        player.getAbilities().mayfly = snapshot.getBoolean("mayfly");
        player.getAbilities().flying = snapshot.getBoolean("flying") && snapshot.getBoolean("mayfly");
        player.getAbilities().instabuild = snapshot.getBoolean("instabuild");
        player.onUpdateAbilities();
        restorePlayerPosition(player, snapshot);
        var scoreboard = player.serverLevel().getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(HIDDEN_TEAM_PREFIX + data.getString("evilrobots_robot_variant"));
        if (team != null) scoreboard.removePlayerFromTeam(player.getScoreboardName(), team);
        // Restore the real player entry after leaving robot form.
        player.server.getPlayerList().broadcastAll(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(
                net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER, player));
        String originalTeam = snapshot.getString("originalTeam");
        PlayerTeam previousTeam = originalTeam.isEmpty() ? null : scoreboard.getPlayerTeam(originalTeam);
        if (previousTeam != null) scoreboard.addPlayerToTeam(player.getScoreboardName(), previousTeam);
        data.remove(POSSESSED);
        data.remove(POSSESSION_DATA);
        data.remove("evilrobots_robot_variant");
        GameType originalMode = GameType.byId(snapshot.getInt("originalGameMode"));
        player.setGameMode(originalMode == null ? GameType.SPECTATOR : originalMode);
    }

    private static void restorePlayerPosition(ServerPlayer player, CompoundTag snapshot) {
        if (!snapshot.contains("originalDimension", net.minecraft.nbt.Tag.TAG_STRING)) return;
        net.minecraft.resources.ResourceLocation dimension =
                net.minecraft.resources.ResourceLocation.tryParse(snapshot.getString("originalDimension"));
        if (dimension == null) return;
        var key = net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.DIMENSION, dimension);
        net.minecraft.server.level.ServerLevel destination = player.server.getLevel(key);
        if (destination == null) return;
        player.teleportTo(destination,
                snapshot.getDouble("originalX"), snapshot.getDouble("originalY"), snapshot.getDouble("originalZ"),
                Set.of(), snapshot.getFloat("originalYaw"), snapshot.getFloat("originalPitch"));
    }


    @SubscribeEvent
    public static void preservePossessionOnControllerClone(PlayerEvent.Clone event) {
        if (!(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer replacement)) return;
        var oldData = original.getPersistentData();
        var newData = replacement.getPersistentData();
        if (oldData.getBoolean(SAFE_MODE_TAG)) {
            newData.putBoolean(SAFE_MODE_TAG, true);
        }
        if (!oldData.getBoolean("evilrobots_player_form") && !oldData.getBoolean(POSSESSED)) return;

        newData.putBoolean(POSSESSED, oldData.getBoolean(POSSESSED));
        newData.putBoolean("evilrobots_player_form", oldData.getBoolean("evilrobots_player_form"));
        newData.putString("evilrobots_possessed_player", oldData.getString("evilrobots_possessed_player"));
        newData.putString("evilrobots_robot_variant", oldData.getString("evilrobots_robot_variant"));
        if (oldData.contains(POSSESSION_DATA, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            newData.put(POSSESSION_DATA, oldData.getCompound(POSSESSION_DATA).copy());
        }

        // If the controller dies, never leave the borrowed player trapped in Spectator.
        if (oldData.getBoolean("evilrobots_player_form")) {
            String targetId = oldData.getString("evilrobots_possessed_player");
            try {
                ServerPlayer target = original.server.getPlayerList().getPlayer(java.util.UUID.fromString(targetId));
                if (target != null) restorePossessedTarget(target);
            } catch (IllegalArgumentException ignored) {
                // The target may be offline; its saved snapshot is restored on its next login.
            }
        }
    }

    @SubscribeEvent
    public static void restorePossessedPlayerOnControllerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer controller)) return;
        if (controller.getPersistentData().getBoolean("evilrobots_player_form")) {
            releasePlayerPossession(controller);
            return;
        }
        if (controller.getPersistentData().getBoolean(POSSESSED)) {
            releaseRobot(controller);
            return;
        }
        String targetId = controller.getPersistentData().getString("evilrobots_possessed_player");
        if (targetId.isEmpty()) return;
        try {
            ServerPlayer target = controller.server.getPlayerList().getPlayer(java.util.UUID.fromString(targetId));
            if (target != null) restorePossessedTarget(target);
        } catch (IllegalArgumentException ignored) {}
    }

    @SubscribeEvent
    public static void restoreAfterTargetLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer target)) return;
        var data = target.getPersistentData();
        if (!data.getBoolean("evilrobots_possession_spectator")) return;

        // Keep the target in Spectator while the controlling player is still online.
        try {
            java.util.UUID controllerId = java.util.UUID.fromString(data.getString("evilrobots_controlled_by"));
            ServerPlayer controller = target.server.getPlayerList().getPlayer(controllerId);
            if (controller != null
                    && target.getUUID().toString().equals(controller.getPersistentData().getString("evilrobots_possessed_player"))) {
                target.setGameMode(GameType.SPECTATOR);
                return;
            }
        } catch (IllegalArgumentException ignored) {
            // Invalid controller data is stale; restore the target below.
        }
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
        if (!controller.getPersistentData().getString("evilrobots_possessed_player").isEmpty()) {
            releasePlayerPossession(controller);
        }
        controller.getPersistentData().remove("evilrobots_possessed_player");
        controller.getPersistentData().remove("evilrobots_target_was_creative");
    }

    private static void restorePossessedTarget(ServerPlayer target) {
        var data = target.getPersistentData();
        if (!data.getBoolean("evilrobots_possession_spectator")) return;
        CompoundTag snapshot = data.getCompound("evilrobots_possession_target_snapshot");
        if (!snapshot.isEmpty()) {
            restorePlayerAttributes(target, snapshot);
            target.setHealth(Math.max(1.0F, Math.min((float) snapshot.getDouble("health"), target.getMaxHealth())));
            restoreInventory(target, snapshot);
            target.getAbilities().mayfly = snapshot.getBoolean("mayfly");
            target.getAbilities().flying = snapshot.getBoolean("flying") && snapshot.getBoolean("mayfly");
            target.getAbilities().instabuild = snapshot.getBoolean("instabuild");
            target.onUpdateAbilities();
            restorePlayerPosition(target, snapshot);
        }
        int gameModeId = snapshot.contains("originalGameMode") ? snapshot.getInt("originalGameMode")
                : (data.contains("evilrobots_original_gamemode") ? data.getInt("evilrobots_original_gamemode")
                : (data.getBoolean("evilrobots_original_creative") ? GameType.CREATIVE.getId() : GameType.SURVIVAL.getId()));
        GameType originalMode = GameType.byId(gameModeId);
        target.setGameMode(originalMode == null ? GameType.SURVIVAL : originalMode);
        data.remove("evilrobots_possession_spectator");
        data.remove("evilrobots_original_creative");
        data.remove("evilrobots_original_gamemode");
        data.remove("evilrobots_controlled_by");
        data.remove("evilrobots_possession_target_snapshot");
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

        if (player.getPersistentData().getBoolean("evilrobots_player_form")) {
            releasePlayerPossession(player);
            player.sendSystemMessage(Component.literal("§7Dönüşüm ölüm nedeniyle sona erdi; önceki envanterin ve özelliklerin geri yüklendi."));
        } else if (player.getPersistentData().getBoolean(POSSESSED)) {
            releaseRobot(player);
            player.sendSystemMessage(Component.literal("§7Robot formu ölüm nedeniyle sona erdi."));
        }

        if (!player.getPersistentData().getBoolean(ROBOT_DEATH_PENDING)) return;
        player.getPersistentData().remove(ROBOT_DEATH_PENDING);
        player.getPersistentData().putBoolean(DEATH_SPECTATOR_TAG, true);
        player.setGameMode(GameType.SPECTATOR);
        player.sendSystemMessage(Component.literal("§7Bir robot tarafından öldürüldün! Spectator modundasın. Robot formuna dönüşmek için Spectator modunda robota sağ tıkla."));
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
