package com.springcell.evilrobots.registry;

import com.springcell.evilrobots.EvilRobots;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EvilRobots.MOD_ID);
    public static final RegistryObject<Item> ROBOT_CORE = ITEMS.register("robot_core",
            () -> new Item(new Item.Properties().stacksTo(16)));
}
