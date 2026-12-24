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

        for (ServerLevel source : server.getAllLevels()) {
            if (!source.dimension().equals(event.getFrom())) continue;

            // Collect first: transferring an entity removes it from the source level's
            // entity collection, so mutate only after the scan is complete.
            List<EvilRobotEntity> followers = new ArrayList<>();
            for (Entity entity : source.getEntities().getAll()) {
                if (entity instanceof EvilRobotEntity robot && robot.isAlive()
                        && robot.isActivated() && robot.hasMalfunctioned()
                        && robot.canFollowTarget(player)) {
                    followers.add(robot);
                }
            }
            for (EvilRobotEntity robot : followers) {
                follow(robot, player);
            }
        }
    }

    public static void follow(EvilRobotEntity robot, ServerPlayer player) {
        if (robot.level() == player.level()) {
            robot.setTarget(player);
            return;
        }
        Entity transferred = robot.changeDimension(player.serverLevel());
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

        // If every nearby spot is blocked, stay just above the player rather than
        // forcing the robot into a wall or outside the world border.
        robot.moveTo(player.getX(), player.getY() + 2.0D, player.getZ(),
                player.getYRot(), player.getXRot());
        robot.setDeltaMovement(Vec3.ZERO);
        robot.setTarget(player);
    }
}
