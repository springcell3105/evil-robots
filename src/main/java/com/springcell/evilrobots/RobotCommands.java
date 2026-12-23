package com.springcell.evilrobots;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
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
                        context.getSource().sendFailure(Component.literal("Bu komut yalnızca öldükten sonra Spectator olan oyuncular içindir."));
                        return 0;
                    }
                    EvilRobotEntity robot = player.serverLevel().getEntitiesOfClass(EvilRobotEntity.class,
                                    player.getBoundingBox().inflate(64))
                            .stream().filter(EvilRobotEntity::hasMalfunctioned)
                            .min((a, b) -> Double.compare(player.distanceToSqr(a), player.distanceToSqr(b)))
                            .orElse(null);
                    if (robot == null) {
                        context.getSource().sendFailure(Component.literal("64 blok içinde bozulmuş robot bulunamadı."));
                        return 0;
                    }
                    player.stopRiding();
                    player.startRiding(robot, true);
                    robot.setHelping(false);
                    context.getSource().sendSuccess(() -> Component.literal("Robot bedenini ele geçirdin. /robotmode help veya /robotmode hunt"), false);
                    return 1;
                }));
        event.getDispatcher().register(Commands.literal("robotmode")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.literal("help").executes(context -> setMode(context.getSource().getPlayerOrException(), true, context.getSource())))
                .then(Commands.literal("hunt").executes(context -> setMode(context.getSource().getPlayerOrException(), false, context.getSource()))));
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
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getPersistentData().putBoolean(DEATH_SPECTATOR_TAG, true);
            player.setGameMode(GameType.SPECTATOR);
            player.sendSystemMessage(Component.literal("§7Öldün! Spectator modundasın. Bir robotu ele geçirmek için /possess yaz."));
        }
    }
}