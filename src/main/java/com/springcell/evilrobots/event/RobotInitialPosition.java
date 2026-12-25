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
        robot.storeInitialPosition();
    }
}
