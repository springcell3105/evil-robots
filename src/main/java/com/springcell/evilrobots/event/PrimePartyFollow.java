package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;

/**
 * Makes the first player entering Prime Arena the party leader.
 * All online players follow that player into and out of the dimension.
 */
@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class PrimePartyFollow {
    private static final ResourceKey<Level> PRIME_ARENA = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(EvilRobots.MOD_ID, "prime_arena"));

    private static UUID leaderId;
    private static boolean transferring;

    private PrimePartyFollow() {}

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (transferring || !(event.getEntity() instanceof ServerPlayer leader)) return;

        // A player entered Prime Arena: that player becomes the leader for this trip.
        if (!event.getFrom().equals(PRIME_ARENA) && event.getTo().equals(PRIME_ARENA)) {
            if (leaderId != null) return;
            leaderId = leader.getUUID();
            ServerLevel arena = leader.serverLevel();
            transferPartyIntoArena(leader, arena);
            return;
        }

        // Only the player who led the group into the arena can bring everyone back.
        if (event.getFrom().equals(PRIME_ARENA) && !event.getTo().equals(PRIME_ARENA)
                && leader.getUUID().equals(leaderId)) {
            ServerLevel destination = leader.serverLevel();
            transferPartyOutOfArena(leader, destination);
            leaderId = null;
        }
    }

    private static void transferPartyIntoArena(ServerPlayer leader, ServerLevel arena) {
        var server = leader.getServer();
        if (server == null) return;
        transferring = true;
        try {
            int index = 0;
            for (ServerPlayer member : server.getPlayerList().getPlayers()) {
                if (member == leader || member.serverLevel() == arena) continue;
                double[] offset = offset(index++);
                member.teleportTo(arena, leader.getX() + offset[0], leader.getY(),
                        leader.getZ() + offset[1], Set.of(), member.getYRot(), member.getXRot());
                member.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§5Bir oyuncu Prime boyutuna girdiği için sen de onunla ışınlandın."));
            }
        } finally {
            transferring = false;
        }
    }

    private static void transferPartyOutOfArena(ServerPlayer leader, ServerLevel destination) {
        var server = leader.getServer();
        if (server == null) return;
        transferring = true;
        try {
            int index = 0;
            for (ServerPlayer member : server.getPlayerList().getPlayers()) {
                if (member == leader || member.serverLevel().dimension().equals(PRIME_ARENA) == false) continue;
                double[] offset = offset(index++);
                member.teleportTo(destination, leader.getX() + offset[0], leader.getY(),
                        leader.getZ() + offset[1], Set.of(), member.getYRot(), member.getXRot());
                member.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§aPrime boyutundan çıkan oyuncuyu takip ederek geri döndün."));
            }
        } finally {
            transferring = false;
        }
    }

    private static double[] offset(int index) {
        double[][] offsets = {
                {3.0D, 0.0D}, {-3.0D, 0.0D}, {0.0D, 3.0D}, {0.0D, -3.0D},
                {3.0D, 3.0D}, {-3.0D, 3.0D}, {3.0D, -3.0D}, {-3.0D, -3.0D},
                {5.0D, 0.0D}, {-5.0D, 0.0D}, {0.0D, 5.0D}, {0.0D, -5.0D}
        };
        return offsets[index % offsets.length];
    }
}
