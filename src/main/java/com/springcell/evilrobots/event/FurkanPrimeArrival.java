package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class FurkanPrimeArrival {
    private static final Map<MinecraftServer, Integer> TIMERS = new WeakHashMap<>();
    private static final Set<MinecraftServer> ARRIVED = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private FurkanPrimeArrival() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (ARRIVED.contains(server)) return;

        int ticks = TIMERS.getOrDefault(server, 0) + 1;
        TIMERS.put(server, ticks);
        int wait = 3600 + Math.floorMod(server.overworld().getSeed(), 3601);
        if (ticks < wait) return;

        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerPlayer chosen = players.get(server.overworld().getRandom().nextInt(players.size()));
        ServerLevel level = chosen.serverLevel();
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double distance = 5.0D + level.random.nextDouble() * 4.0D;
        double x = chosen.getX() + Math.cos(angle) * distance;
        double z = chosen.getZ() + Math.sin(angle) * distance;
        double y = chosen.getY() + 2.0D;

        level.sendParticles(ParticleTypes.PORTAL, x, y + 1.0D, z, 120,
                1.1D, 1.5D, 1.1D, 0.18D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1.0D, z, 45,
                0.8D, 1.0D, 0.8D, 0.08D);
        FurkanPrimeEntity boss = ModEntities.FURKAN_PRIME.get().create(level);
        if (boss == null) return;
        boss.moveTo(x, y, z, chosen.getYRot(), 0.0F);
        boss.setCustomName(net.minecraft.network.chat.Component.literal("§2Furkan Prime"));
        boss.setCustomNameVisible(true);
        if (level.addFreshEntity(boss)) {
            level.playSound(null, BlockPos.containing(x, y, z),
                    net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                    net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.55F);
            ARRIVED.add(server);
        }
    }
}
