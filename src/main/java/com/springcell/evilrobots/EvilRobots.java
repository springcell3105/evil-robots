package com.springcell.evilrobots;

import com.springcell.evilrobots.registry.ModEntities;
import com.springcell.evilrobots.registry.ModItems;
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
    }
}
