package com.springcell.evilrobots;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public class RobotCommands {
    private static final String DEATH_SPECTATOR_TAG = "evilrobots_death_spectator";
    private static final String SAFE_MODE_TAG = "evilrobots_safe_mode";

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

        event.getDispatcher().register(Commands.literal("start")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var server = context.getSource().getServer();
                    EvilRobotEntity.startHunt();
                    int count = 0;
                    for (var level : server.getAllLevels()) {
                        var robots = level.getEntitiesOfClass(EvilRobotEntity.class,
                                new net.minecraft.world.phys.AABB(-3.0E7, level.getMinBuildHeight(), -3.0E7,
                                        3.0E7, level.getMaxBuildHeight(), 3.0E7));
                        robots.forEach(EvilRobotEntity::beginHunt);
                        count += robots.size();
                    }
                    context.getSource().sendSuccess(() -> Component.literal("§cEvil Robots avı başlattı!"), true);
                    return count;
                }));
        event.getDispatcher().register(Commands.literal("restart")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var server = context.getSource().getServer();
                    EvilRobotEntity.stopHunt();
                    int count = 0;
                    for (var level : server.getAllLevels()) {
                        var robots = level.getEntitiesOfClass(EvilRobotEntity.class,
                                new net.minecraft.world.phys.AABB(-3.0E7, level.getMinBuildHeight(), -3.0E7,
                                        3.0E7, level.getMaxBuildHeight(), 3.0E7));
                        for (EvilRobotEntity robot : robots) {
                            robot.resetRobot();
                            count++;
                        }
                    }
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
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
                            for (ServerPlayer online : player.server.getPlayerList().getPlayers()) {
                                String name = online.getGameProfile().getName();
                                if (online != player && name.toLowerCase().startsWith(remaining)) {
                                    builder.suggest(name, Component.literal("Oyuncu bedeni: " + name));
                                }
                            }
                            for (EvilRobotEntity robot : player.serverLevel().getEntitiesOfClass(EvilRobotEntity.class,
                                    player.getBoundingBox().inflate(128))) {
                                if (robot.hasMalfunctioned()) {
                                    String option = "robot_" + robot.getId();
                                    if (option.toLowerCase().startsWith(remaining)) {
                                        builder.suggest(option, Component.literal("Evil Robot: " + robot.getName().getString()));
                                    }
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
                            ServerPlayer targetPlayer = player.server.getPlayerList().getPlayerByName(target);
                            if (targetPlayer != null) {
                                context.getSource().sendFailure(Component.literal("Oyuncu bedenini ele geçirme seçeneği listede gösteriliyor; bu kontrol türü henüz geliştirme aşamasında."));
                                return 0;
                            }
                            context.getSource().sendFailure(Component.literal("Hedef bulunamadı. /possess yazıp önerilen hedeflerden birini seç."));
                            return 0;
                        })));

        event.getDispatcher().register(Commands.literal("robotmode")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("help").executes(context -> setMode(context.getSource().getPlayerOrException(), true, context.getSource())))
                .then(Commands.literal("hunt").executes(context -> setMode(context.getSource().getPlayerOrException(), false, context.getSource()))));
    }

    private static int possessRobot(ServerPlayer player, EvilRobotEntity robot,
                                    net.minecraft.commands.CommandSourceStack source) {
        if (robot.level() != player.level()) {
            source.sendFailure(Component.literal("Bu robot başka bir boyutta."));
            return 0;
        }
        if (robot.getPassengers().stream().anyMatch(passenger -> passenger instanceof ServerPlayer)) {
            source.sendFailure(Component.literal("Bu robot zaten kontrol ediliyor."));
            return 0;
        }
        player.stopRiding();
        player.startRiding(robot, true);
        robot.setHelping(false);
        source.sendSuccess(() -> Component.literal("§a" + robot.getName().getString()
                + " bedenini ele geçirdin. /robotmode help veya /robotmode hunt"), false);
        return 1;
    }

    private static int setMode(ServerPlayer player, boolean help, net.minecraft.commands.CommandSourceStack source) {
        if (!(player.getVehicle() instanceof EvilRobotEntity robot)) {
            source.sendFailure(Component.literal("Önce /possess ile bir robotun bedenini ele geçir."));
            return 0;
        }
        robot.setHelping(help);
        source.sendSuccess(() -> Component.literal(help
                ? "§aYardım modu: robot diğer oyuncuları koruyacak."
                : "§cAv modu: robot diğer oyuncuları avlayacak."), false);
        return 1;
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
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().putBoolean(DEATH_SPECTATOR_TAG, true);
            player.setGameMode(GameType.SPECTATOR);
            player.sendSystemMessage(Component.literal("§7Öldün! Spectator modundasın. Bir robotu ele geçirmek için /possess yaz."));
        }
    }
}
