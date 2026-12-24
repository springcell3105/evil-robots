package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * Shows the powers available to the player's current possessed body.
 * Flight uses Minecraft's native double-tap jump control; melee uses normal attack.
 */
@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, value = Dist.CLIENT)
public final class PossessionPowersOverlay {
    private static final Set<String> ROBOT_VARIANTS =
            Set.of("springcell4216", "furkanprime", "itsselo2", "buyukpopeyes");

    private PossessionPowersOverlay() {}

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        PlayerTeam team = minecraft.player.getTeam();
        if (team == null) return;

        String teamName = team.getName();
        boolean playerForm = "er_playerform".equals(teamName);
        if (!playerForm && !teamName.startsWith("er_")) return;

        String variant = playerForm ? "" : teamName.substring(3);
        if (!playerForm && !ROBOT_VARIANTS.contains(variant)) return;

        var player = minecraft.player;
        boolean canFly = player.getAbilities().mayfly;
        double attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE) == null
                ? 1.0D : player.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        double maxHealth = player.getMaxHealth();
        double armor = player.getArmorValue();

        java.util.List<String> powers = new java.util.ArrayList<>();
        if (canFly) powers.add("Ucus  -  Cift Space");
        if (attackDamage > 1.0D) powers.add("Guclu saldiri  -  Sol tik");
        else powers.add("Yakin dovus  -  Sol tik");
        if (maxHealth > 20.0D || armor > 0.0D) powers.add("Dayaniklilik  -  Pasif");

        GuiGraphics graphics = event.getGuiGraphics();
        int x = 8;
        int y = 8;
        int width = 154;
        int lineHeight = 11;
        int height = 18 + powers.size() * lineHeight + 12;

        graphics.fill(x, y, x + width, y + height, 0xB8101724);
        graphics.fill(x, y, x + width, y + 2, 0xFF36C5E8);
        graphics.drawString(minecraft.font,
                playerForm ? "OYUNCU KONTROLU" : "ROBOT KONTROLU",
                x + 6, y + 6, 0xFF70DDF5, false);

        int lineY = y + 19;
        for (String power : powers) {
            graphics.drawString(minecraft.font, power, x + 7, lineY, 0xFFE5EDF5, false);
            lineY += lineHeight;
        }
        graphics.drawString(minecraft.font, "/unpossess: cikis", x + 7, lineY + 1,
                0xFF9AA8B8, false);
    }
}
