package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class RobotDimensionFollow {
    private RobotDimensionFollow() {}

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var server = player.getServer();
        if (server == null) return;

        ServerLevel destination = server.getLevel(event.getTo());
        if (destination == null) return;

        // Search every loaded dimension, not only the dimension the player just left.
        // A robot can already be separated from its target after a portal/load delay.
        // Collect first because changeDimension removes entities from their source level.
        List<EvilRobotEntity> followers = new ArrayList<>();
        for (ServerLevel source : server.getAllLevels()) {
            for (Entity entity : source.getEntities().getAll()) {
                if (entity instanceof EvilRobotEntity robot && robot.isAlive()
                        && robot.isActivated() && robot.hasMalfunctioned()
                        && robot.canFollowTarget(player)) {
                    followers.add(robot);
                }
            }
        }
        for (EvilRobotEntity robot : followers) {
            follow(robot, player);
        }
    }

    public static void follow(EvilRobotEntity robot, ServerPlayer player) {
        if (!EvilRobotEntity.isHuntEnabled()) return;
        if (robot.level() == player.level()) {
            robot.setTarget(player);
            return;
        }
        // Overworld <-> Nether travel must use resources the robot gathered itself.
        // It will mine obsidian, loot containers/pick up dropped materials, then build a portal.
        if (com.springcell.evilrobots.entity.RobotNetherPortalAI.requestTravel(robot, player)) {
            return;
        }

        ServerLevel destination = player.serverLevel();
        Entity transferred = robot.changeDimension(destination, new net.minecraftforge.common.util.ITeleporter() {
            @Override
            public net.minecraft.world.level.portal.PortalInfo getPortalInfo(
                    Entity entity, ServerLevel destinationLevel,
                    java.util.function.Function<ServerLevel, net.minecraft.world.level.portal.PortalInfo> defaultPortalInfo) {
                double safeY = Math.max(destinationLevel.getMinBuildHeight() + 2.0D,
                        Math.min(player.getY(), destinationLevel.getMaxBuildHeight() - entity.getBbHeight() - 2.0D));
                return new net.minecraft.world.level.portal.PortalInfo(
                        new Vec3(player.getX() + 3.0D, safeY, player.getZ() + 3.0D),
                        Vec3.ZERO, player.getYRot(), player.getXRot());
            }
        });
        if (transferred instanceof EvilRobotEntity moved) {
            placeNearPlayer(moved, player, player.serverLevel());
        }
    }

    private static void placeNearPlayer(EvilRobotEntity robot, ServerPlayer player, ServerLevel destination) {
        double[][] offsets = {
                {2.5D, 0.0D}, {-2.5D, 0.0D}, {0.0D, 2.5D}, {0.0D, -2.5D},
                {3.5D, 1.5D}, {-3.5D, 1.5D}, {1.5D, 3.5D}, {1.5D, -3.5D},
                {4.0D, 0.0D}, {-4.0D, 0.0D}, {0.0D, 4.0D}, {0.0D, -4.0D},
                {3.0D, 3.0D}, {-3.0D, 3.0D}, {3.0D, -3.0D}, {-3.0D, -3.0D}
        };
        double[] verticalOffsets = {0.0D, 1.0D, -1.0D, 2.0D};

        for (double yOffset : verticalOffsets) {
            for (double[] offset : offsets) {
                robot.moveTo(player.getX() + offset[0], player.getY() + yOffset,
                        player.getZ() + offset[1], player.getYRot(), player.getXRot());
                if (destination.noCollision(robot)
                        && destination.getWorldBorder().isWithinBounds(robot.getBoundingBox())) {
                    robot.setDeltaMovement(Vec3.ZERO);
                    robot.setTarget(player);
                    return;
                }
            }
        }

        // Try safe vertical fallback positions. Never force the robot inside blocks.
        for (double yOffset : new double[]{3.0D, 4.0D, 6.0D, 8.0D}) {
            robot.moveTo(player.getX(), player.getY() + yOffset, player.getZ(),
                    player.getYRot(), player.getXRot());
            if (destination.noCollision(robot)
                    && destination.getWorldBorder().isWithinBounds(robot.getBoundingBox())) {
                robot.setDeltaMovement(Vec3.ZERO);
                robot.setTarget(player);
                return;
            }
        }

        // If the area is completely obstructed, keep the safe portal-arrival position
        // produced by changeDimension and retain the target so the robot can path toward them.
        robot.setTarget(player);
    }
}
