package com.springcell.evilrobots.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.springcell.evilrobots.EvilRobots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, value = Dist.CLIENT)
public final class PossessedPlayerRenderer {
    private static final Set<String> VARIANTS =
            Set.of("springcell4216", "furkanprime", "itsselo2", "buyukpopeyes");

    private PossessedPlayerRenderer() {}

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        if (player.getTeam() == null) return;

        String teamName = player.getTeam().getName();
        if (!teamName.startsWith("er_")) return;

        String variant = teamName.substring(3);
        if (!VARIANTS.contains(variant)) return;

        ResourceLocation texture = new ResourceLocation(EvilRobots.MOD_ID,
                "textures/entity/robots/" + variant + ".png");
        // The skin is packaged in assets/evilrobots/textures/entity/robots/<variant>.png.
        // Do not leave the normal player skin visible because of a transient resource lookup.
        event.setCanceled(true);
        PlayerRenderer renderer = event.getRenderer();
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.setupAnim(player, 0.0F, 0.0F, player.tickCount + event.getPartialTick(),
                player.getYRot() - player.yHeadRot, player.getXRot());

        PoseStack poseStack = event.getPoseStack();
        var vertex = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(texture));
        model.renderToBuffer(poseStack, vertex, event.getPackedLight(),
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
