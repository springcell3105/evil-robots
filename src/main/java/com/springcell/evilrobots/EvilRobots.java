package com.springcell.evilrobots;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.entity.CookieGuardEntity;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import com.springcell.evilrobots.registry.ModCreativeModeTabs;
import com.springcell.evilrobots.registry.ModEntities;
import com.springcell.evilrobots.registry.ModItems;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(EvilRobots.MOD_ID)
public class EvilRobots {
    public static final String MOD_ID = "evilrobots";

    public EvilRobots() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITY_TYPES.register(modBus);
        ModCreativeModeTabs.TABS.register(modBus);
        modBus.addListener(this::registerAttributes);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SPRINGCELL4216_ROBOT.get(), EvilRobotEntity.createAttributes().build());
        event.put(ModEntities.FURKAN2460_ROBOT.get(), EvilRobotEntity.createAttributes().build());
        event.put(ModEntities.ITSSELO2_ROBOT.get(), EvilRobotEntity.createAttributes().build());
        event.put(ModEntities.BUYUKKFC_ROBOT.get(), EvilRobotEntity.createAttributes().build());
        event.put(ModEntities.COOKIE_GUARD.get(), CookieGuardEntity.createAttributes().build());
        event.put(ModEntities.FURKAN_PRIME.get(), FurkanPrimeEntity.createAttributes().build());
        event.put(ModEntities.FURKAN_PRIME_NPC.get(), FurkanPrimeNpcEntity.createAttributes().build());
    }
}
