package com.springcell.evilrobots;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import com.springcell.evilrobots.entity.FurkanPrimeNpcEntity;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class TraitorSystem {
    private static final String OFFER_ACTIVE = "evilrobots_furkan_offer_active";
    private static final String OFFER_DECLINED = "evilrobots_furkan_offer_declined";

    private TraitorSystem() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        // There is deliberately no /accept command: the only possible answer is rejection.
        event.getDispatcher().register(Commands.literal("decline")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> decline(context.getSource().getPlayerOrException())));
    }

    private static int decline(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.getBoolean(OFFER_ACTIVE)) {
            player.sendSystemMessage(Component.literal("§7Şu anda reddedebileceğin bir Furkan Prime teklifi yok."));
            return 0;
        }
        if (data.getBoolean(OFFER_DECLINED)) {
            player.sendSystemMessage(Component.literal("§7Furkan Prime'ın teklifini zaten reddettin."));
            return 0;
        }
        data.putBoolean(OFFER_DECLINED, true);
        // Reddetme anında NPC'yi kaldır; bundan sonra yeni diyalog satırı gönderilmez.
        for (var level : player.server.getAllLevels()) {
            for (Entity entity : level.getEntities().getAll()) {
                if (entity instanceof FurkanPrimeNpcEntity npc && npc.belongsToStory(player.getUUID())) {
                    npc.discard();
                }
            }
        }
        clearFurkanOffer(player);
        player.sendSystemMessage(Component.literal("§cFurkan Prime'ın teklifini reddettin. NPC ortadan kayboldu."));
        return Command.SINGLE_SUCCESS;
    }

    public static void beginFurkanOffer(ServerPlayer player) {
        var data = player.getPersistentData();
        data.putBoolean(OFFER_ACTIVE, true);
        data.putBoolean(OFFER_DECLINED, false);
        player.sendSystemMessage(Component.literal("§2Furkan Prime sana katılmanı teklif ediyor. Bu teklifi reddetmek için /decline yazmalısın."));
    }

    public static boolean hasDeclinedFurkanOffer(ServerPlayer player) {
        var data = player.getPersistentData();
        return data.getBoolean(OFFER_ACTIVE) && data.getBoolean(OFFER_DECLINED);
    }

    public static void clearFurkanOffer(ServerPlayer player) {
        player.getPersistentData().remove(OFFER_ACTIVE);
        player.getPersistentData().remove(OFFER_DECLINED);
    }

    // Backward-compatible cleanup hook used by /restart.
    public static void clearTraitorState(ServerPlayer player) {
        clearFurkanOffer(player);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        var oldData = event.getOriginal().getPersistentData();
        var newData = event.getEntity().getPersistentData();
        for (String key : new String[]{OFFER_ACTIVE, OFFER_DECLINED}) {
            if (oldData.contains(key)) newData.putBoolean(key, oldData.getBoolean(key));
        }
    }
}
