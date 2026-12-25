package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class FurkanPrimeArrival {
    private static final String DATA_NAME = "evilrobots_furkanprime_story";
    private static final String STORY_PLAYER_NAME = "furkan1359";

    private FurkanPrimeArrival() {}

    public static boolean hasSpawned(MinecraftServer server) {
        return getStoryData(server).arrived;
    }

    public static void markSpawned(MinecraftServer server) {
        StoryData data = getStoryData(server);
        data.arrived = true;
        data.setDirty();
    }

    private static StoryData getStoryData(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(StoryData::load, StoryData::new, DATA_NAME);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        StoryData story = getStoryData(server);
        if (story.arrived) return;

        if (story.waitTicks <= 0) {
            story.waitTicks = 3600 + server.overworld().random.nextInt(3601);
            story.setDirty();
        }

        // The story timer advances only while Furkan1359 is online and able to play.
        ServerPlayer chosen = server.getPlayerList().getPlayers().stream()
                .filter(player -> player.getGameProfile().getName().equalsIgnoreCase(STORY_PLAYER_NAME))
                .filter(player -> player.isAlive() && !player.isSpectator())
                .findFirst().orElse(null);
        if (chosen == null) return;

        story.onlineTicks++;
        if (story.onlineTicks % 20 == 0) story.setDirty();
        if (story.onlineTicks < story.waitTicks) return;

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
            story.arrived = true;
            story.setDirty();
        }
    }

    private static final class StoryData extends SavedData {
        private int onlineTicks;
        private int waitTicks;
        private boolean arrived;

        private static StoryData load(CompoundTag tag) {
            StoryData data = new StoryData();
            data.onlineTicks = Math.max(0, tag.getInt("OnlineTicks"));
            data.waitTicks = Math.max(0, tag.getInt("WaitTicks"));
            data.arrived = tag.getBoolean("Arrived");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putInt("OnlineTicks", onlineTicks);
            tag.putInt("WaitTicks", waitTicks);
            tag.putBoolean("Arrived", arrived);
            return tag;
        }
    }
}
