package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FurkanPrimeNpcRenderer extends HumanoidMobRenderer<FurkanPrimeNpcEntity, PlayerModel<FurkanPrimeNpcEntity>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "furkan_prime_npc"), "main");

    public FurkanPrimeNpcRenderer(EntityRendererProvider.Context context) {
        // Use the same standard player-skin model layout as the working Furkan Prime boss.
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(FurkanPrimeNpcEntity entity) {
        return new ResourceLocation(EvilRobots.MOD_ID, "textures/entity/robots/furkanprime.png");
    }
}
