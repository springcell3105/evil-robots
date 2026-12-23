package com.springcell.evilrobots.registry;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, EvilRobots.MOD_ID);
    public static final RegistryObject<EntityType<EvilRobotEntity>> EVIL_ROBOT = ENTITY_TYPES.register("evil_robot",
            () -> EntityType.Builder.of(EvilRobotEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("evil_robot"));
}
