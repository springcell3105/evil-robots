package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RobotHeadDrops {
    private RobotHeadDrops() {}

    @SubscribeEvent
    public static void onRobotDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof EvilRobotEntity robot) || robot.level().isClientSide) return;
        Item head = switch (robot.getRobotVariant()) {
            case "springcell4216" -> ModItems.SPRINGCELL_HEAD.get();
            case "furkanprime", "furkan2460" -> ModItems.FURKAN2460_HEAD.get();
            case "itsselo2" -> ModItems.ITSSELO2_HEAD.get();
            case "buyukpopeyes" -> ModItems.BUYUKKFC_HEAD.get();
            default -> null;
        };
        if (head != null) event.getDrops().add(new ItemEntity(robot.level(), robot.getX(), robot.getY(),
                robot.getZ(), new ItemStack(head)));
    }
}
