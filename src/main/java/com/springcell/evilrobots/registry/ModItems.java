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
    public static final RegistryObject<Item> ENERGY_BLASTER = ITEMS.register("energy_blaster",
            () -> new com.springcell.evilrobots.item.EnergyBlasterItem(new Item.Properties()));
    public static final RegistryObject<Item> SHOCK_BLADE = ITEMS.register("shock_blade",
            () -> new com.springcell.evilrobots.item.ShockBladeItem(net.minecraft.world.item.Tiers.DIAMOND, 6, -2.2F, new Item.Properties()));
    public static final RegistryObject<Item> HEAVY_HAMMER = ITEMS.register("heavy_hammer",
            () -> new com.springcell.evilrobots.item.HeavyHammerItem(net.minecraft.world.item.Tiers.NETHERITE, 11, -3.3F, new Item.Properties()));
    public static final RegistryObject<Item> SIGNAL_JAMMER = ITEMS.register("signal_jammer",
            () -> new com.springcell.evilrobots.item.SignalJammerItem(new Item.Properties()));
}
