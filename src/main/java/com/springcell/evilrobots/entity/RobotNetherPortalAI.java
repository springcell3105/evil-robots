package com.springcell.evilrobots.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class RobotNetherPortalAI {
    private static final String ACTIVE = "evilrobots_portal_journey";
    private static final String TARGET = "evilrobots_portal_target";
    private static final String OBSIDIAN = "evilrobots_portal_obsidian";
    private static final String FLINT = "evilrobots_portal_flint_steel";

    private RobotNetherPortalAI() {}

    public static boolean requestTravel(EvilRobotEntity robot, ServerPlayer target) {
        if (!isOverworldNetherPair(robot.level().dimension().location().toString(),
                target.serverLevel().dimension().location().toString())) {
            return false;
        }
        var data = robot.getPersistentData();
        data.putBoolean(ACTIVE, true);
        data.putUUID(TARGET, target.getUUID());
        robot.setTarget(target);
        return true;
    }

    public static boolean tick(EvilRobotEntity robot) {
        var data = robot.getPersistentData();
        if (!data.getBoolean(ACTIVE)) return false;
        if (!(robot.level() instanceof ServerLevel level)) return true;

        ServerPlayer target = level.getServer().getPlayerList().getPlayer(data.getUUID(TARGET));
        if (target == null || !target.isAlive()) {
            robot.getNavigation().stop();
            robot.setAggressive(false);
            return true;
        }
        if (target.serverLevel() == level) {
            clearJourney(data);
            robot.setTarget(target);
            return false;
        }
        if (!isOverworldNetherPair(level.dimension().location().toString(),
                target.serverLevel().dimension().location().toString())) {
            clearJourney(data);
            return false;
        }

        // Gathering takes priority over combat while the robot prepares its portal.
        robot.setTarget(null);
        robot.setAggressive(false);

        collectDroppedItems(robot, data);
        int scanCooldown = data.getInt("evilrobots_portal_scan_cooldown");
        if (scanCooldown > 0) {
            data.putInt("evilrobots_portal_scan_cooldown", scanCooldown - 1);
        } else {
            collectFromNearbyContainers(robot, level, data);
            data.putInt("evilrobots_portal_scan_cooldown", 100);
            if (data.getInt(OBSIDIAN) < 10 && !data.getBoolean("evilrobots_portal_mining")) {
                mineNearbyObsidian(robot, level, data);
            }
        }
        // Mining progress advances every tick, not just on the slower chest-scan interval.
        if (data.getInt(OBSIDIAN) < 10 && data.getBoolean("evilrobots_portal_mining")) {
            mineNearbyObsidian(robot, level, data);
        }

        if (data.getInt(OBSIDIAN) >= 10 && data.getBoolean(FLINT)) {
            BlockPos portalBase = findPortalSite(robot, level);
            if (portalBase != null && buildPortal(level, portalBase)) {
                data.putInt(OBSIDIAN, data.getInt(OBSIDIAN) - 10);
                data.putBoolean(FLINT, false);
                ServerLevel destination = target.serverLevel();
                clearJourney(data);
                var transferred = robot.changeDimension(destination);
                if (transferred instanceof EvilRobotEntity moved) {
                    moved.setTarget(target);
                    moved.setAggressive(true);
                }
                return true;
            }
        }
        return true;
    }

    private static void collectDroppedItems(EvilRobotEntity robot, net.minecraft.nbt.CompoundTag data) {
        for (ItemEntity itemEntity : robot.level().getEntitiesOfClass(ItemEntity.class,
                robot.getBoundingBox().inflate(12.0D), entity -> entity.isAlive()
                        && (entity.getItem().is(Items.OBSIDIAN)
                            || entity.getItem().is(Items.FLINT_AND_STEEL)))) {
            ItemStack stack = itemEntity.getItem();
            if (stack.is(Items.OBSIDIAN)) {
                int needed = Math.max(0, 10 - data.getInt(OBSIDIAN));
                int taken = Math.min(needed, stack.getCount());
                if (taken > 0) {
                    data.putInt(OBSIDIAN, data.getInt(OBSIDIAN) + taken);
                    stack.shrink(taken);
                }
            } else if (!data.getBoolean(FLINT)) {
                data.putBoolean(FLINT, true);
                stack.shrink(1);
            }
            if (stack.isEmpty()) itemEntity.discard();
        }
    }

    private static void collectFromNearbyContainers(EvilRobotEntity robot, ServerLevel level,
                                                    net.minecraft.nbt.CompoundTag data) {
        BlockPos center = robot.blockPosition();
        BlockPos min = center.offset(-8, -4, -8);
        BlockPos max = center.offset(8, 4, 8);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (!(blockEntity instanceof Container container)) continue;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (stack.is(Items.OBSIDIAN) && data.getInt(OBSIDIAN) < 10) {
                    int taken = Math.min(10 - data.getInt(OBSIDIAN), stack.getCount());
                    stack.shrink(taken);
                    data.putInt(OBSIDIAN, data.getInt(OBSIDIAN) + taken);
                    container.setChanged();
                } else if (stack.is(Items.FLINT_AND_STEEL) && !data.getBoolean(FLINT)) {
                    stack.shrink(1);
                    data.putBoolean(FLINT, true);
                    container.setChanged();
                }
            }
            if (data.getInt(OBSIDIAN) >= 10 && data.getBoolean(FLINT)) return;
        }
    }

    private static void mineNearbyObsidian(EvilRobotEntity robot, ServerLevel level,
                                           net.minecraft.nbt.CompoundTag data) {
        BlockPos target;
        if (data.getBoolean("evilrobots_portal_mining")) {
            target = BlockPos.of(data.getLong("evilrobots_portal_mine_pos"));
            if (!level.getBlockState(target).is(Blocks.OBSIDIAN)) {
                data.putBoolean("evilrobots_portal_mining", false);
                data.putInt("evilrobots_portal_mine_ticks", 0);
                return;
            }
        } else {
            BlockPos center = robot.blockPosition();
            BlockPos nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -4, -8),
                    center.offset(8, 4, 8))) {
                if (!level.getBlockState(pos).is(Blocks.OBSIDIAN)) continue;
                double distance = robot.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = pos.immutable();
                }
            }
            if (nearest == null) return;
            target = nearest;
            data.putBoolean("evilrobots_portal_mining", true);
            data.putLong("evilrobots_portal_mine_pos", target.asLong());
            data.putInt("evilrobots_portal_mine_ticks", 0);
        }

        double distance = robot.distanceToSqr(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        if (distance > 9.0D) {
            robot.getNavigation().moveTo(target.getX() + 0.5D, target.getY() + 0.5D,
                    target.getZ() + 0.5D, 1.0D);
            return;
        }
        robot.getNavigation().stop();
        int progress = data.getInt("evilrobots_portal_mine_ticks") + 1;
        data.putInt("evilrobots_portal_mine_ticks", progress);
        if (progress >= 200) {
            if (level.getBlockState(target).is(Blocks.OBSIDIAN)) {
                level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
                data.putInt(OBSIDIAN, Math.min(10, data.getInt(OBSIDIAN) + 1));
            }
            data.putBoolean("evilrobots_portal_mining", false);
            data.putInt("evilrobots_portal_mine_ticks", 0);
        }
    }

    private static BlockPos findPortalSite(EvilRobotEntity robot, ServerLevel level) {
        BlockPos center = robot.blockPosition();
        for (int radius = 0; radius <= 5; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos base = center.offset(dx, dy - 1, dz);
                        if (base.getY() < level.getMinBuildHeight() + 1
                                || base.getY() + 4 >= level.getMaxBuildHeight()) continue;
                        if (isValidPortalSite(level, base)) return base;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isValidPortalSite(ServerLevel level, BlockPos base) {
        // The two bottom frame blocks replace the ground; all other frame positions
        // must be clear or replaceable, and the three-block-high portal opening must be empty.
        for (int x = 0; x <= 1; x++) {
            BlockPos floor = base.offset(x, 0, 0);
            if (!level.getBlockState(floor).getFluidState().isEmpty()
                    || level.getBlockEntity(floor) != null) return false;
        }
        for (int y = 1; y <= 3; y++) {
            for (int x = 0; x <= 1; x++) {
                BlockPos interior = base.offset(x, y, 0);
                BlockState state = level.getBlockState(interior);
                if (!state.isAir() && !state.canBeReplaced()) return false;
                if (!state.getFluidState().isEmpty() || level.getBlockEntity(interior) != null) return false;
            }
            for (int x : new int[]{-1, 2}) {
                BlockPos side = base.offset(x, y, 0);
                BlockState state = level.getBlockState(side);
                if (!state.isAir() && !state.canBeReplaced()) return false;
                if (!state.getFluidState().isEmpty() || level.getBlockEntity(side) != null) return false;
            }
        }
        for (int x = 0; x <= 1; x++) {
            BlockPos top = base.offset(x, 4, 0);
            BlockState state = level.getBlockState(top);
            if (!state.isAir() && !state.canBeReplaced()) return false;
            if (!state.getFluidState().isEmpty() || level.getBlockEntity(top) != null) return false;
        }
        return true;
    }

    private static boolean buildPortal(ServerLevel level, BlockPos base) {
        for (int x = 0; x <= 1; x++) {
            level.setBlock(base.offset(x, 0, 0), Blocks.OBSIDIAN.defaultBlockState(), 3);
            level.setBlock(base.offset(x, 4, 0), Blocks.OBSIDIAN.defaultBlockState(), 3);
        }
        for (int y = 1; y <= 3; y++) {
            level.setBlock(base.offset(-1, y, 0), Blocks.OBSIDIAN.defaultBlockState(), 3);
            level.setBlock(base.offset(2, y, 0), Blocks.OBSIDIAN.defaultBlockState(), 3);
        }
        BlockState portal = Blocks.NETHER_PORTAL.defaultBlockState()
                .setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
        for (int x = 0; x <= 1; x++) {
            for (int y = 1; y <= 3; y++) {
                level.setBlock(base.offset(x, y, 0), portal, 18);
            }
        }
        return true;
    }

    private static boolean isOverworldNetherPair(String from, String to) {
        return (from.equals(Level.OVERWORLD.location().toString())
                    && to.equals(Level.NETHER.location().toString()))
                || (from.equals(Level.NETHER.location().toString())
                    && to.equals(Level.OVERWORLD.location().toString()));
    }

    private static void clearJourney(net.minecraft.nbt.CompoundTag data) {
        data.remove(ACTIVE);
        data.remove(TARGET);
        data.remove("evilrobots_portal_scan_cooldown");
        data.remove("evilrobots_portal_mining");
        data.remove("evilrobots_portal_mine_pos");
        data.remove("evilrobots_portal_mine_ticks");
    }
}
