package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, value = Dist.CLIENT)
public final class RobotTabOverlay {
    private RobotTabOverlay() {}

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_LIST.id())) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || !minecraft.options.keyPlayerList.isDown()) return;

        List<String> robots = new ArrayList<>();
        String bossLine = null;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof EvilRobotEntity robot) {
                String name = switch (robot.getRobotVariant()) {
                    case "springcell4216" -> "Springcell4216";
                    case "furkanprime" -> "Furkanprime";
                    case "furkan2460" -> "furkan2460";
                    case "itsselo2" -> "itsselo2";
                    case "buyukpopeyes" -> "Büyükkfc";
                    default -> "Bilinmeyen Robot";
                };
                robots.add(name + "  " + (int) robot.getHealth() + "/" + (int) robot.getMaxHealth() + " HP");
            } else if (entity instanceof FurkanPrimeEntity boss) {
                bossLine = "Furkan Prime  " + (int) boss.getHealth() + "/" + (int) boss.getMaxHealth() + " HP";
            }
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int x = event.getWindow().getGuiScaledWidth() / 2 + 130;
        int y = 10;
        graphics.drawString(minecraft.font, "§bROBOTLAR", x, y, 0xFFFFFF, true);
        y += 12;
        if (robots.isEmpty()) {
            graphics.drawString(minecraft.font, "§7Dünyada robot yok", x, y, 0xFFFFFF, true);
            y += 12;
        } else {
            for (String robot : robots) {
                graphics.drawString(minecraft.font, "§f" + robot, x, y, 0xFFFFFF, true);
                y += 11;
            }
        }
        if (bossLine != null) {
            y += 5;
            graphics.drawString(minecraft.font, "§2BOSS", x, y, 0xFFFFFF, true);
            graphics.drawString(minecraft.font, "§a" + bossLine, x, y + 12, 0xFFFFFF, true);
        }
    }
}
