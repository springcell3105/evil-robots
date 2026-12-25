package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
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
        super(context, new PlayerModel<>(context.bakeLayer(LAYER), false), 0.5F);
    }

    public static class NpcModel extends PlayerModel<FurkanPrimeNpcEntity> {
        public NpcModel(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(FurkanPrimeNpcEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            float phase = ageInTicks * 0.075F;
            float hover = Mth.sin(phase) * 0.045F;
            body.y = 12.0F + hover * 16.0F;
            rightArm.xRot = -0.18F + Mth.sin(phase + 0.6F) * 0.06F;
            leftArm.xRot = -0.18F + Mth.sin(phase) * 0.06F;
            rightArm.zRot = -0.08F;
            leftArm.zRot = 0.08F;
            rightLeg.xRot = 0.10F + hover;
            leftLeg.xRot = 0.10F - hover;

            int dialogue = entity.getDialogueTick();
            if (dialogue >= 70 && dialogue < 150) {
                // Greeting gesture.
                rightArm.xRot = -1.15F + Mth.sin(phase * 2.0F) * 0.16F;
                rightArm.zRot = -0.28F;
            } else if (dialogue >= 150 && dialogue < 240) {
                // Presenting the robot technology.
                rightArm.xRot = -0.92F;
                leftArm.xRot = -0.92F;
                rightArm.zRot = -0.18F;
                leftArm.zRot = 0.18F;
            } else if (dialogue >= 240 && dialogue < 320) {
                // Open-handed invitation.
                rightArm.xRot = -0.65F;
                leftArm.xRot = -0.65F;
                rightArm.zRot = -0.52F;
                leftArm.zRot = 0.52F;
            } else if (dialogue >= 390 && dialogue < 500) {
                // Final gift and farewell gestures.
                rightArm.xRot = -0.88F;
                leftArm.xRot = -0.42F;
            }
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
