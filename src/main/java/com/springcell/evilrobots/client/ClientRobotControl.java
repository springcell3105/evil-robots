package com.springcell.evilrobots.client;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.network.RobotControlNetwork;
import net.minecraft.client.Minecraft;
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
        if (mc.getCameraEntity() instanceof EvilRobotEntity robot) {
            float forward = (mc.options.keyUp.isDown() ? 1.0F : 0.0F)
                    - (mc.options.keyDown.isDown() ? 1.0F : 0.0F);
            float strafe = (mc.options.keyRight.isDown() ? 1.0F : 0.0F)
                    - (mc.options.keyLeft.isDown() ? 1.0F : 0.0F);
            RobotControlNetwork.send(robot.getYRot(), robot.getXRot(), forward, strafe,
                    mc.options.keyJump.isDown(), mc.options.keyShift.isDown(), mc.options.keyAttack.consumeClick());
            return;
        }
        if (mc.getCameraEntity() instanceof net.minecraft.world.entity.player.Player target && target != mc.player
                && mc.player.getPersistentData().contains("evilrobots_possessed_player")) {
            float forward = (mc.options.keyUp.isDown() ? 1.0F : 0.0F)
                    - (mc.options.keyDown.isDown() ? 1.0F : 0.0F);
            float strafe = (mc.options.keyRight.isDown() ? 1.0F : 0.0F)
                    - (mc.options.keyLeft.isDown() ? 1.0F : 0.0F);
            RobotControlNetwork.send(target.getYRot(), target.getXRot(), forward, strafe,
                    mc.options.keyJump.isDown(), mc.options.keyShift.isDown(), mc.options.keyAttack.consumeClick());
            return;
        }
        if (mc.player.getTeam() != null
                && mc.player.getTeam().getName().equals("er_springcell4216")
                && mc.options.keyAttack.consumeClick()) {
            RobotControlNetwork.sendLaser();
        }
    }
}