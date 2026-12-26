package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FurkanPrimeRenderer extends HumanoidMobRenderer<FurkanPrimeEntity, PlayerModel<FurkanPrimeEntity>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(EvilRobots.MOD_ID, "furkan_prime"), "main");

    public FurkanPrimeRenderer(EntityRendererProvider.Context context) {
        super(context, new PrimeModel(context.bakeLayer(LAYER)), 0.5F);
    }


    public static class PrimeModel extends PlayerModel<FurkanPrimeEntity> {
        public PrimeModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(FurkanPrimeEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            float phase = ageInTicks * 0.075F;
            float hover = Mth.sin(phase) * 0.045F;
            int bossPhase = entity.getBossPhase();
            float charge = entity.getAttackCharge() > 0
                    ? 1.0F - (entity.getAttackCharge() / 28.0F) : 0.0F;

            // Keep the normal grounded stance, but never overwrite Minecraft's
            // built-in melee swing: the previous pose override hid every punch.
            rightLeg.xRot = Mth.sin(limbSwing) * 0.35F * limbSwingAmount;
            leftLeg.xRot = Mth.sin(limbSwing + (float)Math.PI) * 0.35F * limbSwingAmount;
            body.xRot = 0.0F;

            if (attackTime <= 0.0F) {
                rightArm.xRot = -0.12F + Mth.sin(phase + 0.7F) * 0.04F;
                leftArm.xRot = -0.12F + Mth.sin(phase) * 0.04F;
                rightArm.zRot = -0.04F;
                leftArm.zRot = 0.04F;

                // More aggressive stance in later phases; raise both arms while charging.
                if (bossPhase >= 2) {
                    rightArm.xRot -= 0.12F;
                    leftArm.xRot -= 0.12F;
                }
                if (bossPhase == 3) {
                    rightArm.zRot -= 0.08F;
                    leftArm.zRot += 0.08F;
                }
                rightArm.xRot += charge * 0.95F;
                leftArm.xRot += charge * 0.95F;
            }
            head.xRot += Mth.sin(phase * 0.5F) * 0.025F;

            // PlayerModel copies its outer layers during super.setupAnim(),
            // before the boss-specific pose above. Sync them after all pose edits.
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
    public ResourceLocation getTextureLocation(FurkanPrimeEntity entity) {
        return new ResourceLocation(EvilRobots.MOD_ID, "textures/entity/robots/furkanprime.png");
    }
}
