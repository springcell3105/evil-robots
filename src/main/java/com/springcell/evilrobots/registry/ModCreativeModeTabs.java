package com.springcell.evilrobots.registry;

import com.springcell.evilrobots.EvilRobots;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, EvilRobots.MOD_ID);

    public static final RegistryObject<CreativeModeTab> EVIL_ROBOT_ITEMS =
            TABS.register("evil_robot_items", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.evilrobots.evil_robot_items"))
                    .icon(() -> new ItemStack(ModItems.ENERGY_BLASTER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.STATUS_TABLET.get());
                        output.accept(ModItems.ENERGY_BLASTER.get());
                        output.accept(ModItems.SHOCK_BLADE.get());
                        output.accept(ModItems.HEAVY_HAMMER.get());
                        output.accept(ModItems.ENERGY_SHIELD.get());
                        output.accept(ModItems.GRAPPLING_HOOK.get());
                        output.accept(ModItems.NANO_HEALER.get());
                        output.accept(ModItems.PORTAL_GUN.get());
                        output.accept(ModItems.POWER_GAUNTLET.get());
                        output.accept(ModItems.SIGNAL_JAMMER.get());
                        output.accept(ModItems.EMP_BOMB.get());
                        output.accept(ModItems.COOKIE_GUARD.get());
                        output.accept(ModItems.COOKIE_EXPLOSIVE.get());
                        output.accept(ModItems.BLINDFOLD.get());
                        output.accept(ModItems.NADAKHAN_MASK.get());
                        output.accept(ModItems.PRIME_PORTAL_KEY.get());
                        output.accept(ModItems.PRIME_RETURN_BEACON.get());
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> EVIL_ROBOT_ROBOTS =
            TABS.register("evil_robot_robots", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.evilrobots.evil_robot_robots"))
                    .icon(() -> new ItemStack(ModItems.ROBOT_CORE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ROBOT_CORE.get());
                        output.accept(ModItems.GREEN_CORE.get());
                        output.accept(ModItems.COOKIE_GUARD.get());
                        output.accept(ModItems.ROBOT_PARTS.get());
                        output.accept(ModItems.SPRINGCELL_ROBOT.get());
                        output.accept(ModItems.FURKANPRIME_ROBOT.get());
                        output.accept(ModItems.ITSSELO2_ROBOT.get());
                        output.accept(ModItems.BUYUKKFC_ROBOT.get());
                        output.accept(ModItems.SPRINGCELL_HEAD.get());
                        output.accept(ModItems.FURKAN2460_HEAD.get());
                        output.accept(ModItems.ITSSELO2_HEAD.get());
                        output.accept(ModItems.BUYUKKFC_HEAD.get());
                    })
                    .build());
}
