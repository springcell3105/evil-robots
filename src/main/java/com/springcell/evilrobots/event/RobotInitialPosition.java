package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RobotInitialPosition {
    private RobotInitialPosition() {}

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof EvilRobotEntity robot)) return;
        if (robot.getPersistentData().getBoolean("evilrobots_initial_position_initialized")) return;

        robot.getPersistentData().putDouble("InitialX", robot.getX());
        robot.getPersistentData().putDouble("InitialY", robot.getY());
        robot.getPersistentData().putDouble("InitialZ", robot.getZ());
        robot.getPersistentData().putFloat("InitialYaw", robot.getYRot());
        robot.getPersistentData().putFloat("InitialPitch", robot.getXRot());
        robot.getPersistentData().putString("InitialDimension", event.getLevel().dimension().location().toString());
        robot.getPersistentData().putBoolean("evilrobots_initial_position_initialized", true);
    }
}
