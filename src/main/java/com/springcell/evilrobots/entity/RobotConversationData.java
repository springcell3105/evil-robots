package com.springcell.evilrobots.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class RobotConversationData extends SavedData {
    private static final String DATA_NAME = "evilrobots_robot_conversation";

    private static final String[] SPEAKERS = {
            "Büyükkfc", "Furkan2460", "Springcell4216", "itsselo2", "Furkan2460"
    };
    private static final String[] LINES = {
            "beyler faker'ları öldürünce ne yapak?",
            "ben yeni sunucu açayım ona gelin",
            "KAÇINCI LAN BU?!?",
            "gelirim aşko yeterki iste",
            "noluyo lan"
    };

    private boolean started;
    private boolean finished;
    private int nextLine;
    private long nextLineGameTime;
    private long lastRollGameTime = Long.MIN_VALUE;
    private long lastLineGameTime = Long.MIN_VALUE;

    public static RobotConversationData load(CompoundTag tag) {
        RobotConversationData data = new RobotConversationData();
        data.started = tag.getBoolean("Started");
        data.finished = tag.getBoolean("Finished");
        data.nextLine = tag.getInt("NextLine");
        data.nextLineGameTime = tag.getLong("NextLineGameTime");
        data.lastRollGameTime = tag.getLong("LastRollGameTime");
        data.lastLineGameTime = tag.getLong("LastLineGameTime");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Started", started);
        tag.putBoolean("Finished", finished);
        tag.putInt("NextLine", nextLine);
        tag.putLong("NextLineGameTime", nextLineGameTime);
        tag.putLong("LastRollGameTime", lastRollGameTime);
        tag.putLong("LastLineGameTime", lastLineGameTime);
        return tag;
    }

    public boolean tick(ServerLevel overworld) {
        long gameTime = overworld.getGameTime();
        if (finished) return gameTime == lastLineGameTime;

        // Roll once per world tick; roughly one chance every 20 minutes on average.
        if (!started && lastRollGameTime != gameTime) {
            lastRollGameTime = gameTime;
            if (overworld.getRandom().nextInt(24000) == 0) {
                started = true;
                nextLine = 0;
                nextLineGameTime = gameTime;
            }
            setDirty();
        }

        if (!started) return false;
        if (gameTime < nextLineGameTime) return true;

        overworld.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.literal("<" + SPEAKERS[nextLine] + "> " + LINES[nextLine]),
                false);
        nextLine++;
        lastLineGameTime = gameTime;
        if (nextLine >= LINES.length) {
            finished = true;
            started = false;
        } else {
            nextLineGameTime = gameTime + 60L;
        }
        setDirty();
        return !finished;
    }

    public static RobotConversationData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(RobotConversationData::new, RobotConversationData::load),
                DATA_NAME);
    }
}
