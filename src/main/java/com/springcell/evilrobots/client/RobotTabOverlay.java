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
import java.util.Comparator;
import java.util.List;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, value = Dist.CLIENT)
public final class RobotTabOverlay {
    private static final int PANEL_WIDTH = 148;
    private static final int MAX_VISIBLE_ROBOTS = 6;

    private RobotTabOverlay() {}

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_LIST.id())) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || !minecraft.options.keyPlayerList.isDown()) return;

        List<RobotEntry> robots = new ArrayList<>();
        FurkanPrimeEntity boss = null;

        // Only scan the client-side entity list while the player-list key is held.
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof EvilRobotEntity robot) {
                String name = switch (robot.getRobotVariant()) {
                    case "springcell4216" -> "Springcell4216";
                    case "furkanprime", "furkan2460" -> "Furkan2460";
                    case "itsselo2" -> "itsselo2";
                    case "buyukpopeyes" -> "Büyükkfc";
                    default -> "Bilinmeyen Robot";
                };
                robots.add(new RobotEntry(name, Math.max(0, (int) robot.getHealth()),
                        Math.max(1, (int) robot.getMaxHealth()),
                        robot.isActivated(), robot.hasMalfunctioned()));
            } else if (entity instanceof FurkanPrimeEntity prime) {
                boss = prime;
            }
        }

        robots.sort(Comparator.comparing(RobotEntry::name));
        int visibleCount = Math.min(robots.size(), MAX_VISIBLE_ROBOTS);
        boolean showBoss = boss != null;
        int extraCount = Math.max(0, robots.size() - visibleCount);
        int rowHeight = 17;
        int panelHeight = 25 + visibleCount * rowHeight
                + (extraCount > 0 ? 13 : 0) + (showBoss ? 31 : 0);

        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int x = Math.max(4, screenWidth - PANEL_WIDTH - 8);
        // Keep the robot panel in the bottom-right corner so it does not cover
        // the vanilla TAB player list, which is rendered from the top-center.
        int y = Math.max(4, screenHeight - panelHeight - 8);

        // Compact dark panel that stays inside the screen at every GUI scale.
        graphics.fill(x, y, x + PANEL_WIDTH, y + panelHeight, 0xB8101724);
        graphics.fill(x, y, x + PANEL_WIDTH, y + 2, 0xFF36C5E8);
        graphics.drawString(minecraft.font, "EVIL ROBOTS", x + 7, y + 7, 0xFF70DDF5, false);
        graphics.drawString(minecraft.font, Integer.toString(robots.size()),
                x + PANEL_WIDTH - 15, y + 7, 0xFFFFFFFF, false);

        int rowY = y + 21;
        if (robots.isEmpty()) {
            graphics.drawString(minecraft.font, "Aktif robot yok", x + 7, rowY + 2, 0xFF9AA8B8, false);
            rowY += rowHeight;
        } else {
            for (int i = 0; i < visibleCount; i++) {
                RobotEntry robot = robots.get(i);
                int nameColor = robot.hunting ? 0xFFFF7777 : robot.activated ? 0xFFFFD166 : 0xFFB8C4D2;
                String state = robot.hunting ? "AV" : robot.activated ? "AKTİF" : "BEKLEME";
                String health = robot.health + "/" + robot.maxHealth;
                graphics.drawString(minecraft.font, robot.name, x + 7, rowY, nameColor, false);
                int healthWidth = minecraft.font.width(health);
                graphics.drawString(minecraft.font, health, x + PANEL_WIDTH - healthWidth - 7,
                        rowY, 0xFFE5EDF5, false);
                graphics.drawString(minecraft.font, state, x + 7, rowY + 8,
                        robot.hunting ? 0xFFFF7777 : robot.activated ? 0xFF79D99A : 0xFF8996A5, false);
                int barX = x + 55;
                int barY = rowY + 11;
                int barWidth = PANEL_WIDTH - 63;
                graphics.fill(barX, barY, barX + barWidth, barY + 3, 0xFF354253);
                int filled = Math.round(barWidth * Math.min(1.0F, robot.health / (float) robot.maxHealth));
                if (filled > 0) graphics.fill(barX, barY, barX + filled, barY + 3,
                        robot.health <= robot.maxHealth / 4 ? 0xFFE45B63 : 0xFF43C98B);
                rowY += rowHeight;
            }
        }

        if (extraCount > 0) {
            graphics.drawString(minecraft.font, "+" + extraCount + " robot daha",
                    x + 7, rowY, 0xFF9AA8B8, false);
            rowY += 13;
        }

        if (showBoss) {
            graphics.fill(x + 6, rowY, x + PANEL_WIDTH - 6, rowY + 1, 0x665B7188);
            rowY += 5;
            graphics.drawString(minecraft.font, "FURKAN PRIME", x + 7, rowY, 0xFFFFA36B, false);
            String health = (int) boss.getHealth() + "/" + (int) boss.getMaxHealth() + " HP";
            int healthWidth = minecraft.font.width(health);
            graphics.drawString(minecraft.font, health, x + PANEL_WIDTH - healthWidth - 7,
                    rowY + 10, 0xFFE5EDF5, false);
            int barWidth = PANEL_WIDTH - 14;
            int filled = Math.round(barWidth * Math.max(0.0F,
                    Math.min(1.0F, boss.getHealth() / boss.getMaxHealth())));
            graphics.fill(x + 7, rowY + 12, x + 7 + barWidth, rowY + 15, 0xFF493B3B);
            if (filled > 0) graphics.fill(x + 7, rowY + 12, x + 7 + filled,
                    rowY + 15, 0xFFE36B52);
        }
    }

    private record RobotEntry(String name, int health, int maxHealth,
                              boolean activated, boolean hunting) {}
}
