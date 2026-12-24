package com.springcell.evilrobots.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public class EvilRobotRenderer extends HumanoidMobRenderer<EvilRobotEntity, PlayerModel<EvilRobotEntity>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "evil_robot"), "main");
    private static final UUID PLACEHOLDER_UUID = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");

    public EvilRobotRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(EvilRobotEntity entity) {
        String variant = entity.getRobotVariant();
        if (java.util.Set.of("springcell4216", "furkanprime", "itsselo2", "buyukpopeyes").contains(variant)) {
            ResourceLocation custom = new ResourceLocation(EvilRobots.MOD_ID,
                    "textures/entity/robots/" + variant + ".png");
            // Resource-pack lookup can report false during early renderer/resource reload
            // phases. The variant texture is packaged at this exact assets path, so do not
            // silently replace a valid robot skin with the vanilla placeholder.
            return custom;
        }
        return DefaultPlayerSkin.getDefaultSkin(PLACEHOLDER_UUID);
    }
}
