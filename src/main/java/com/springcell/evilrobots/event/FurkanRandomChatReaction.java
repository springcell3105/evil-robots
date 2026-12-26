package com.springcell.evilrobots.event;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.regex.Pattern;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FurkanRandomChatReaction {
    private static final Pattern RANDOM_LETTERS_ONLY = Pattern.compile("(?iu)\\p{L}{8,}");

    private FurkanRandomChatReaction() {}

    @SubscribeEvent
    public static void onPlayerChat(ServerChatEvent event) {
        String message = event.getMessage().getString();
        if (!RANDOM_LETTERS_ONLY.matcher(message).matches()) return;

        for (ServerLevel level : event.getPlayer().getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (!(entity instanceof EvilRobotEntity robot)
                        || !"furkan2460".equals(robot.getRobotId())
                        || !robot.isActivated()
                        || !robot.hasMalfunctioned()) {
                    continue;
                }

                level.getServer().getPlayerList().broadcastSystemMessage(
                        net.minecraft.network.chat.Component.literal(
                                "<" + robot.getRobotNameForDialogue() + "> ne gülüyon koreli tahtani sikerim"),
                        false);
                return;
            }
        }
    }
}
