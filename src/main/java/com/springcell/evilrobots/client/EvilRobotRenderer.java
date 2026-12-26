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
    public static final ModelLayerLocation SLIM_LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "evil_robot_slim"), "main");

    private final ResourceLocation texture;

    public EvilRobotRenderer(EntityRendererProvider.Context context, String robotTexture) {
        super(context, createModel(context, robotTexture), 0.5F);
        // Springcell's entity skin uses the exact same 64x64 player-skin texture as
        // its dropped head item, keeping the face and outer head layer identical.
        String texturePath = "springcell4216".equals(robotTexture)
                ? "textures/item/robot_heads/springcell4216_head.png"
                : "textures/entity/robots/" + robotTexture + ".png";
        this.texture = new ResourceLocation(EvilRobots.MOD_ID, texturePath);
    }

    private static PlayerModel<EvilRobotEntity> createModel(EntityRendererProvider.Context context, String id) {
        // These two robots use the Alex (slim-arm) player model.
        boolean alexModel = "springcell4216".equals(id) || "buyukpopeyes".equals(id);
        return new PlayerModel<>(context.bakeLayer(alexModel ? SLIM_LAYER : LAYER), alexModel);
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    public static LayerDefinition createSlimLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(EvilRobotEntity entity) {
        return texture;
    }
}
