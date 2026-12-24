package com.springcell.evilrobots.client;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.network.RobotControlNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "evilrobots", value = Dist.CLIENT)
public class ClientRobotControl {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.getCameraEntity() instanceof EvilRobotEntity)
                && (!(mc.getCameraEntity() instanceof Player target) || target == mc.player)) return;
        float forward = (mc.options.keyUp.isDown() ? 1.0F : 0.0F)
                - (mc.options.keyDown.isDown() ? 1.0F : 0.0F);
        float strafe = (mc.options.keyRight.isDown() ? 1.0F : 0.0F)
                - (mc.options.keyLeft.isDown() ? 1.0F : 0.0F);
        RobotControlNetwork.send(mc.getCameraEntity().getYRot(), mc.getCameraEntity().getXRot(), forward, strafe,
                mc.options.keyJump.isDown(), mc.options.keyShift.isDown(), mc.options.keyAttack.consumeClick());
    }
}