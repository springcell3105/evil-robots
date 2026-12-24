package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Player-skin renderer for a specific robot. Each entity registration supplies
 * its texture explicitly so the robot skin cannot silently fall back to an
 * inferred/default variant.
 */
public class EvilRobotRenderer extends HumanoidMobRenderer<EvilRobotEntity, PlayerModel<EvilRobotEntity>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "evil_robot"), "main");

    private final ResourceLocation texture;

    public EvilRobotRenderer(EntityRendererProvider.Context context, String robotTexture) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
        this.texture = new ResourceLocation(EvilRobots.MOD_ID,
                "textures/entity/robots/" + robotTexture + ".png");
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(EvilRobotEntity entity) {
        return texture;
    }
}
