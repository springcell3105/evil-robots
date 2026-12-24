package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.CookieGuardEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class CookieGuardRenderer extends HumanoidMobRenderer<CookieGuardEntity, PlayerModel<CookieGuardEntity>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "cookie_guard"), "main");

    public CookieGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(CookieGuardEntity entity) {
        return new ResourceLocation(EvilRobots.MOD_ID, "textures/entity/robots/cookie_guard.png");
    }
}
