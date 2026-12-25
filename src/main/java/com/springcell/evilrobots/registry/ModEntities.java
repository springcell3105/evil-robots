package com.springcell.evilrobots.registry;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.entity.EMPBombEntity;
import com.springcell.evilrobots.entity.CookieGuardEntity;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import com.springcell.evilrobots.entity.PortalPearlEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, EvilRobots.MOD_ID);
    public static final RegistryObject<EntityType<EvilRobotEntity>> SPRINGCELL4216_ROBOT = ENTITY_TYPES.register("springcell4216",
            () -> EntityType.Builder.of(EvilRobotEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("springcell4216"));
    public static final RegistryObject<EntityType<EvilRobotEntity>> FURKAN2460_ROBOT = ENTITY_TYPES.register("furkan2460",
            () -> EntityType.Builder.of(EvilRobotEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("furkan2460"));
    public static final RegistryObject<EntityType<EvilRobotEntity>> ITSSELO2_ROBOT = ENTITY_TYPES.register("itsselo2",
            () -> EntityType.Builder.of(EvilRobotEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("itsselo2"));
    public static final RegistryObject<EntityType<EvilRobotEntity>> BUYUKKFC_ROBOT = ENTITY_TYPES.register("buyukpopeyes",
            () -> EntityType.Builder.of(EvilRobotEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("buyukpopeyes"));
    public static final RegistryObject<EntityType<CookieGuardEntity>> COOKIE_GUARD = ENTITY_TYPES.register("cookie_guard",
            () -> EntityType.Builder.of(CookieGuardEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("cookie_guard"));
    public static final RegistryObject<EntityType<PortalPearlEntity>> PORTAL_PEARL = ENTITY_TYPES.register("portal_pearl",
            () -> EntityType.Builder.<PortalPearlEntity>of(PortalPearlEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("portal_pearl"));
    public static final RegistryObject<EntityType<EMPBombEntity>> EMP_BOMB = ENTITY_TYPES.register("emp_bomb",
            () -> EntityType.Builder.<EMPBombEntity>of(EMPBombEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("emp_bomb"));
    public static final RegistryObject<EntityType<FurkanPrimeEntity>> FURKAN_PRIME = ENTITY_TYPES.register("furkan_prime",
            () -> EntityType.Builder.of(FurkanPrimeEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.2F).clientTrackingRange(12).build("furkan_prime"));
    public static final RegistryObject<EntityType<FurkanPrimeNpcEntity>> FURKAN_PRIME_NPC = ENTITY_TYPES.register("furkan_prime_npc",
            () -> EntityType.Builder.of(FurkanPrimeNpcEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 2.2F).clientTrackingRange(12).build("furkan_prime_npc"));
}
