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

            // The player's bounding box is already in the destination dimension here;
            // scan loaded source entities by UUID instead of querying with destination coordinates.
            for (Entity entity : source.getEntities().getAll()) {
                if (!(entity instanceof EvilRobotEntity robot) || !robot.isAlive()
                        || !robot.isActivated() || !robot.hasMalfunctioned()
                        || !robot.getPersistentData().hasUUID("evilrobots_tracked_target")
                        || !player.getUUID().equals(robot.getPersistentData().getUUID("evilrobots_tracked_target"))) {
                    continue;
                }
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
                {3.5D, 1.5D}, {-3.5D, 1.5D}, {1.5D, 3.5D}, {1.5D, -3.5D}
        };

        for (double[] offset : offsets) {
            robot.moveTo(player.getX() + offset[0], player.getY(), player.getZ() + offset[1],
                    player.getYRot(), player.getXRot());
            if (destination.noCollision(robot)
                    && destination.getWorldBorder().isWithinBounds(robot.getBoundingBox())) {
                robot.setDeltaMovement(Vec3.ZERO);
                robot.setTarget(player);
                return;
            }
        }

        // Last-resort fallback: stay close enough to reacquire the player next AI scan.
        robot.moveTo(player.getX() + 4.0D, player.getY(), player.getZ() + 4.0D,
                player.getYRot(), player.getXRot());
        robot.setDeltaMovement(Vec3.ZERO);
        robot.setTarget(player);
    }
}
