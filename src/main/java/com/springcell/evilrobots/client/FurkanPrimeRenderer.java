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

            // Sürekli havada süzülme: kolları hafifçe açık tutar, bacakları geriye alır.
            rightArm.xRot = -0.72F + Mth.sin(phase + 0.7F) * 0.08F;
            leftArm.xRot = -0.72F + Mth.sin(phase) * 0.08F;
            rightArm.zRot = -0.12F + Mth.sin(phase) * 0.06F;
            leftArm.zRot = 0.12F - Mth.sin(phase) * 0.06F;
            rightLeg.xRot = 0.18F + hover;
            leftLeg.xRot = 0.18F - hover;
            body.xRot = 0.04F + hover;

            // Hasar aldıkça daha saldırgan bir duruş; özel saldırı öncesi kollarını toplar.
            if (bossPhase >= 2) {
                rightArm.xRot -= 0.18F;
                leftArm.xRot -= 0.18F;
            }
            if (bossPhase == 3) {
                rightArm.zRot -= 0.12F;
                leftArm.zRot += 0.12F;
            }
            rightArm.xRot += charge * 0.95F;
            leftArm.xRot += charge * 0.95F;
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
