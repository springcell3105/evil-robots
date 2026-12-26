package com.springcell.evilrobots.registry;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.item.RobotAssemblyItem;
import com.springcell.evilrobots.item.StatusTabletItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, EvilRobots.MOD_ID);
    public static final RegistryObject<Item> SPRINGCELL_ROBOT = ITEMS.register("springcell_robot", () -> new RobotAssemblyItem("springcell4216", new Item.Properties()));
    public static final RegistryObject<Item> FURKANPRIME_ROBOT = ITEMS.register("furkanprime_robot", () -> new RobotAssemblyItem("furkan2460", new Item.Properties()));
    public static final RegistryObject<Item> ITSSELO2_ROBOT = ITEMS.register("itsselo2_robot", () -> new RobotAssemblyItem("itsselo2", new Item.Properties()));
    public static final RegistryObject<Item> BUYUKKFC_ROBOT = ITEMS.register("buyukkfc_robot", () -> new RobotAssemblyItem("buyukpopeyes", new Item.Properties()));
    public static final RegistryObject<Item> PRIME_PORTAL_KEY = ITEMS.register("prime_portal_key",
            () -> new com.springcell.evilrobots.item.PrimePortalItem(new Item.Properties()));
    public static final RegistryObject<Item> PRIME_RETURN_BEACON = ITEMS.register("prime_return_beacon",
            () -> new com.springcell.evilrobots.item.PrimeReturnBeaconItem(new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_TAB_ICON = ITEMS.register("robot_tab_icon",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STATUS_TABLET = ITEMS.register("status_tablet",
            () -> new StatusTabletItem(new Item.Properties()));
    public static final RegistryObject<Item> BLINDFOLD = ITEMS.register("blindfold", () -> new com.springcell.evilrobots.item.BlindfoldItem(new Item.Properties()));
    public static final RegistryObject<Item> NADAKHAN_MASK = ITEMS.register("nadakhan_mask",
            () -> new com.springcell.evilrobots.item.NadakhanMaskItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ROBOT_PARTS = ITEMS.register("robot_parts",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ROBOT_CORE = ITEMS.register("robot_core",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> GREEN_CORE = ITEMS.register("green_core",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ENERGY_BLASTER = ITEMS.register("energy_blaster",
            () -> new com.springcell.evilrobots.item.EnergyBlasterItem(new Item.Properties()));
    public static final RegistryObject<Item> SHOCK_BLADE = ITEMS.register("shock_blade",
            () -> new com.springcell.evilrobots.item.ShockBladeItem(net.minecraft.world.item.Tiers.DIAMOND, 6, -2.2F, new Item.Properties()));
    public static final RegistryObject<Item> HEAVY_HAMMER = ITEMS.register("heavy_hammer",
            () -> new com.springcell.evilrobots.item.HeavyHammerItem(net.minecraft.world.item.Tiers.NETHERITE, 11, -3.3F, new Item.Properties()));
    public static final RegistryObject<Item> SIGNAL_JAMMER = ITEMS.register("signal_jammer",
            () -> new com.springcell.evilrobots.item.SignalJammerItem(new Item.Properties()));
    public static final RegistryObject<Item> EMP_BOMB = ITEMS.register("emp_bomb",
            () -> new com.springcell.evilrobots.item.EMPBombItem(new Item.Properties()));
    public static final RegistryObject<Item> SPRINGCELL_HEAD = ITEMS.register("springcell_head", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FURKAN2460_HEAD = ITEMS.register("furkan2460_head", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ITSSELO2_HEAD = ITEMS.register("itsselo2_head", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BUYUKKFC_HEAD = ITEMS.register("buyukkfc_head", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> COOKIE_EXPLOSIVE = ITEMS.register("cookie_explosive", () -> new com.springcell.evilrobots.item.CookieExplosiveItem(new Item.Properties()));
    public static final RegistryObject<Item> COOKIE_GUARD = ITEMS.register("cookie_guard",
            () -> new com.springcell.evilrobots.item.CookieGuardItem(new Item.Properties()));
    public static final RegistryObject<Item> ENERGY_SHIELD = ITEMS.register("energy_shield",
            () -> new com.springcell.evilrobots.item.EnergyShieldItem(new Item.Properties()));
    public static final RegistryObject<Item> GRAPPLING_HOOK = ITEMS.register("grappling_hook",
            () -> new com.springcell.evilrobots.item.GrapplingHookItem(new Item.Properties()));
    public static final RegistryObject<Item> NANO_HEALER = ITEMS.register("nano_healer",
            () -> new com.springcell.evilrobots.item.NanoHealerItem(new Item.Properties()));
    public static final RegistryObject<Item> PORTAL_GUN = ITEMS.register("portal_gun",
            () -> new com.springcell.evilrobots.item.PortalGunItem(new Item.Properties()));
    public static final RegistryObject<Item> POWER_GAUNTLET = ITEMS.register("power_gauntlet",
            () -> new com.springcell.evilrobots.item.PowerGauntletItem(new Item.Properties()));
}
