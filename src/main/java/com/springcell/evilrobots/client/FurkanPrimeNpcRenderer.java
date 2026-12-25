package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FurkanPrimeNpcRenderer extends HumanoidMobRenderer<FurkanPrimeNpcEntity, FurkanPrimeNpcRenderer.NpcModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "furkan_prime_npc"), "main");

    public FurkanPrimeNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new NpcModel(context.bakeLayer(LAYER)), 0.5F);
    }

    public static class NpcModel extends PlayerModel<FurkanPrimeNpcEntity> {
        public NpcModel(ModelPart root) {
            super(root, false);
            // Keep the base torso and every vanilla skin overlay visible.
            head.visible = hat.visible = true;
            body.visible = bodyWear.visible = true;
            rightArm.visible = rightSleeve.visible = true;
            leftArm.visible = leftSleeve.visible = true;
            rightLeg.visible = rightPants.visible = true;
            leftLeg.visible = leftPants.visible = true;
        }

        @Override
        public void setupAnim(FurkanPrimeNpcEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

            // The story NPC uses the same floating pose as the Furkan Prime boss.
            float phase = ageInTicks * 0.075F;
            float hover = (float) Math.sin(phase) * 0.045F;
            rightArm.xRot = -0.72F + (float) Math.sin(phase + 0.7F) * 0.08F;
            leftArm.xRot = -0.72F + (float) Math.sin(phase) * 0.08F;
            rightArm.zRot = -0.12F + (float) Math.sin(phase) * 0.06F;
            leftArm.zRot = 0.12F - (float) Math.sin(phase) * 0.06F;
            rightLeg.xRot = 0.18F + hover;
            leftLeg.xRot = 0.18F - hover;
            body.xRot = 0.04F + hover;

            // Explicitly synchronize the second skin layer with the posed base parts.
            hat.copyFrom(head);
            bodyWear.copyFrom(body);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(FurkanPrimeNpcEntity entity) {
        return new ResourceLocation(EvilRobots.MOD_ID, "textures/entity/robots/furkanprime.png");
    }
}
