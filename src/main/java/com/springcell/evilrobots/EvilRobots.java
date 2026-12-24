package com.springcell.evilrobots;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.entity.CookieGuardEntity;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import com.springcell.evilrobots.registry.ModCreativeModeTabs;
import com.springcell.evilrobots.registry.ModEntities;
import com.springcell.evilrobots.registry.ModItems;
import com.springcell.evilrobots.network.RobotControlNetwork;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(EvilRobots.MOD_ID)
public class EvilRobots {
    public static final String MOD_ID = "evilrobots";

    public EvilRobots() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        RobotControlNetwork.register();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModCreativeModeTabs.TABS.register(modBus);
        modBus.addListener(this::registerAttributes);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.EVIL_ROBOT.get(), EvilRobotEntity.createAttributes().build());
        event.put(ModEntities.COOKIE_GUARD.get(), CookieGuardEntity.createAttributes().build());
        event.put(ModEntities.FURKAN_PRIME.get(), FurkanPrimeEntity.createAttributes().build());
        event.put(ModEntities.FURKAN_PRIME_NPC.get(), FurkanPrimeNpcEntity.createAttributes().build());
    }
}
