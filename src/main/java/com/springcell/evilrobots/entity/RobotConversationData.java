package com.springcell.evilrobots.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.ChatFormatting;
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
    private int itsseloReconnectCount;
    private boolean itsseloWaitingToRejoin;
    private long itsseloRejoinGameTime;
    private long itsseloSecondEventGameTime;
    private long lastItsseloRollGameTime = Long.MIN_VALUE;
    private boolean furkanRandomReplyPending;
    private long furkanRandomReplyGameTime;

    public static RobotConversationData load(CompoundTag tag) {
        RobotConversationData data = new RobotConversationData();
        data.started = tag.getBoolean("Started");
        data.finished = tag.getBoolean("Finished");
        data.nextLine = tag.getInt("NextLine");
        data.nextLineGameTime = tag.getLong("NextLineGameTime");
        data.lastRollGameTime = tag.getLong("LastRollGameTime");
        data.lastLineGameTime = tag.getLong("LastLineGameTime");
        data.itsseloReconnectCount = tag.getInt("ItsseloReconnectCount");
        data.itsseloWaitingToRejoin = tag.getBoolean("ItsseloWaitingToRejoin");
        data.itsseloRejoinGameTime = tag.getLong("ItsseloRejoinGameTime");
        data.itsseloSecondEventGameTime = tag.getLong("ItsseloSecondEventGameTime");
        data.lastItsseloRollGameTime = tag.getLong("LastItsseloRollGameTime");
        data.furkanRandomReplyPending = tag.getBoolean("FurkanRandomReplyPending");
        data.furkanRandomReplyGameTime = tag.getLong("FurkanRandomReplyGameTime");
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
        tag.putInt("ItsseloReconnectCount", itsseloReconnectCount);
        tag.putBoolean("ItsseloWaitingToRejoin", itsseloWaitingToRejoin);
        tag.putLong("ItsseloRejoinGameTime", itsseloRejoinGameTime);
        tag.putLong("ItsseloSecondEventGameTime", itsseloSecondEventGameTime);
        tag.putLong("LastItsseloRollGameTime", lastItsseloRollGameTime);
        tag.putBoolean("FurkanRandomReplyPending", furkanRandomReplyPending);
        tag.putLong("FurkanRandomReplyGameTime", furkanRandomReplyGameTime);
        return tag;
    }

    public boolean tick(ServerLevel overworld) {
        long gameTime = overworld.getGameTime();
        tickFurkanRandomReply(overworld, gameTime);
        tickItsseloReconnect(overworld, gameTime);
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
                net.minecraft.network.chat.Component.literal("<" + SPEAKERS[nextLine] + "> " + LINES[nextLine])
                        .withStyle(ChatFormatting.RED),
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

    public void scheduleFurkanRandomReply(ServerLevel level) {
        furkanRandomReplyPending = true;
        furkanRandomReplyGameTime = level.getServer().overworld().getGameTime() + 1L;
        setDirty();
    }

    private void tickFurkanRandomReply(ServerLevel overworld, long gameTime) {
        if (!furkanRandomReplyPending || gameTime < furkanRandomReplyGameTime) return;
        overworld.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.literal(
                        "<Furkan2460> ne gülüyon koreli tahtani sikerim")
                        .withStyle(ChatFormatting.RED),
                false);
        furkanRandomReplyPending = false;
        setDirty();
    }

    private void tickItsseloReconnect(ServerLevel overworld, long gameTime) {
        var players = overworld.getServer().getPlayerList();

        if (itsseloWaitingToRejoin) {
            if (gameTime >= itsseloRejoinGameTime) {
                players.broadcastSystemMessage(
                        net.minecraft.network.chat.Component.translatable(
                                "multiplayer.player.joined",
                                net.minecraft.network.chat.Component.literal("itsselo2"))
                                .withStyle(net.minecraft.ChatFormatting.YELLOW),
                        false);
                players.broadcastSystemMessage(
                        net.minecraft.network.chat.Component.literal(
                                "<itsselo2> internet gitti beyler geldim")
                                .withStyle(ChatFormatting.RED),
                        false);
                itsseloWaitingToRejoin = false;
                itsseloReconnectCount++;
                if (itsseloReconnectCount == 1 && overworld.getRandom().nextInt(12) == 0) {
                    // A second fake disconnect is possible, but deliberately uncommon.
                    itsseloSecondEventGameTime = gameTime + 12000L
                            + overworld.getRandom().nextInt(24000);
                }
                setDirty();
            }
            return;
        }

        if (lastItsseloRollGameTime == gameTime) return;
        lastItsseloRollGameTime = gameTime;

        boolean firstEvent = itsseloReconnectCount == 0;
        boolean rareSecondEvent = itsseloReconnectCount == 1
                && itsseloSecondEventGameTime > 0
                && gameTime >= itsseloSecondEventGameTime;
        if ((firstEvent && overworld.getRandom().nextInt(36000) == 0) || rareSecondEvent) {
            players.broadcastSystemMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "multiplayer.player.left",
                            net.minecraft.network.chat.Component.literal("itsselo2"))
                            .withStyle(net.minecraft.ChatFormatting.YELLOW),
                    false);
            itsseloWaitingToRejoin = true;
            itsseloRejoinGameTime = gameTime + 40L;
            itsseloSecondEventGameTime = 0L;
            setDirty();
        }
    }

    public static RobotConversationData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                RobotConversationData::load,
                RobotConversationData::new,
                DATA_NAME);
    }
}
