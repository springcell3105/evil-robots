package com.springcell.evilrobots.client;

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
        if (mc.player == null || mc.level == null) return;

        // Robot abilities are applied to the player's real entity; no camera/body remote control.
        if (mc.player.getPersistentData().getBoolean("evilrobots_possessed")
                && mc.player.getTeam() != null
                && mc.player.getTeam().getName().equals("er_springcell4216")
                && mc.options.keyAttack.consumeClick()) {
            RobotControlNetwork.sendLaser();
        }
    }
}
