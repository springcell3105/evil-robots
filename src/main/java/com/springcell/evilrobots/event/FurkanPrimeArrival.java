package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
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
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class FurkanPrimeArrival {
    private static final Map<MinecraftServer, Integer> TIMERS = new WeakHashMap<>();
    private static final Map<MinecraftServer, Integer> WAIT_DURATIONS = new WeakHashMap<>();
    private static final java.util.Set<MinecraftServer> ARRIVED =
            java.util.Collections.newSetFromMap(new WeakHashMap<>());

    private FurkanPrimeArrival() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (ARRIVED.contains(server)) return;

        ServerPlayer chosen = null;
        for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
            if (candidate.getGameProfile().getName().equalsIgnoreCase("Furkan1359")) {
                chosen = candidate;
                break;
            }
        }
        if (chosen == null) return;

        int ticks = TIMERS.getOrDefault(server, 0) + 1;
        TIMERS.put(server, ticks);
        int wait = WAIT_DURATIONS.computeIfAbsent(server,
                ignored -> 3600 + server.overworld().random.nextInt(3601));
        if (ticks < wait) return;

        ServerLevel level = chosen.serverLevel();
        double angle = level.random.nextDouble() * Math.PI * 2.0D;
        double distance = 5.0D + level.random.nextDouble() * 4.0D;
        double x = chosen.getX() + Math.cos(angle) * distance;
        double z = chosen.getZ() + Math.sin(angle) * distance;
        double y = chosen.getY() + 2.0D;

        level.sendParticles(ParticleTypes.WARPED_SPORE, x, y + 1.0D, z, 120,
                1.1D, 1.5D, 1.1D, 0.18D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 1.0D, z, 45,
                0.8D, 1.0D, 0.8D, 0.08D);
        FurkanPrimeNpcEntity npc = ModEntities.FURKAN_PRIME_NPC.get().create(level);
        if (npc == null) return;
        npc.moveTo(x, y, z, chosen.getYRot(), 0.0F);
        npc.setStoryPlayer(chosen.getUUID());
        npc.setPortalPosition(BlockPos.containing(x, y, z));
        npc.setCustomName(net.minecraft.network.chat.Component.literal("§2Furkan Prime"));
        npc.setCustomNameVisible(true);
        if (level.addFreshEntity(npc)) {
            level.playSound(null, BlockPos.containing(x, y, z),
                    net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                    net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.55F);
            ARRIVED.add(server);
        }
    }
}
