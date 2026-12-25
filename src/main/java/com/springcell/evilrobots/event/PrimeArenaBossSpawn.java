package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class PrimeArenaBossSpawn {
    private static final ResourceKey<Level> PRIME_ARENA = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(EvilRobots.MOD_ID, "prime_arena"));

    private PrimeArenaBossSpawn() {}

    @SubscribeEvent
    public static void onPlayerEnterPrimeArena(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !PRIME_ARENA.equals(event.getTo())) return;
        ServerLevel level = player.serverLevel();

        // Only one live Furkan Prime boss may exist in the arena at a time.
        for (Entity entity : level.getEntities().getAll()) {
            if (entity instanceof FurkanPrimeEntity boss && boss.isAlive()) return;
        }

        FurkanPrimeEntity boss = ModEntities.FURKAN_PRIME.get().create(level);
        if (boss == null) return;

        double yaw = Math.toRadians(player.getYRot());
        double x = player.getX() - Math.sin(yaw) * 9.0D;
        double z = player.getZ() + Math.cos(yaw) * 9.0D;
        double y = Math.max(level.getMinBuildHeight() + 2.0D,
                Math.min(player.getY() + 1.0D, level.getMaxBuildHeight() - boss.getBbHeight() - 2.0D));
        boss.moveTo(x, y, z, player.getYRot() + 180.0F, 0.0F);
        boss.setCustomName(Component.literal("§5Furkan Prime"));
        boss.setCustomNameVisible(true);

        if (level.addFreshEntity(boss)) {
            player.sendSystemMessage(Component.literal("§5Furkan Prime arenaya girişini fark etti..."));
        }
    }
}
