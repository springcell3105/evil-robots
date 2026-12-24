package com.springcell.evilrobots.client;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SPRINGCELL4216_ROBOT.get(), EvilRobotRenderer::new);
        event.registerEntityRenderer(ModEntities.FURKAN2460_ROBOT.get(), EvilRobotRenderer::new);
        event.registerEntityRenderer(ModEntities.ITSSELO2_ROBOT.get(), EvilRobotRenderer::new);
        event.registerEntityRenderer(ModEntities.BUYUKKFC_ROBOT.get(), EvilRobotRenderer::new);
        event.registerEntityRenderer(ModEntities.COOKIE_GUARD.get(), CookieGuardRenderer::new);
        event.registerEntityRenderer(ModEntities.EMP_BOMB.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.FURKAN_PRIME.get(), FurkanPrimeRenderer::new);
        event.registerEntityRenderer(ModEntities.FURKAN_PRIME_NPC.get(), FurkanPrimeNpcRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(EvilRobotRenderer.LAYER, EvilRobotRenderer::createLayer);
        event.registerLayerDefinition(CookieGuardRenderer.LAYER, CookieGuardRenderer::createLayer);
        event.registerLayerDefinition(FurkanPrimeRenderer.LAYER, FurkanPrimeRenderer::createLayer);
        event.registerLayerDefinition(FurkanPrimeNpcRenderer.LAYER, FurkanPrimeNpcRenderer::createLayer);
    }
}
