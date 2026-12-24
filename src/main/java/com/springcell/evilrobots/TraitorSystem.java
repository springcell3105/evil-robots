package com.springcell.evilrobots;

import com.mojang.brigadier.Command;
import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public class TraitorSystem {
    private static final String PENDING = "evilrobots_traitor_pending";
    private static final String ACTIVE = "evilrobots_traitor_active";
    private static final String ACCEPTED = "evilrobots_traitor_accepted";
    private static final String DECLINED = "evilrobots_traitor_declined";
    private static final String IDLE_TICKS = "evilrobots_traitor_idle_ticks";
    private static final String MESSAGE_TIMER = "evilrobots_traitor_message_timer";
    private static final String ROBOT_OVERRIDE = "evilrobots_traitor_robot_override";
    private static final String LAST_X = "evilrobots_traitor_last_x";
    private static final String LAST_Y = "evilrobots_traitor_last_y";
    private static final String LAST_Z = "evilrobots_traitor_last_z";
    private static final String HAS_POSITION = "evilrobots_traitor_has_position";

    private static final String[] WHISPERS = {
            "Onları öldür.",
            "İhanet et.",
            "Onlara güvenme.",
            "Hepsini ortadan kaldır.",
            "Bize katıl."
    };

    private TraitorSystem() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("accept")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> decide(context.getSource().getPlayerOrException(), true)));

        event.getDispatcher().register(Commands.literal("decline")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(context -> decide(context.getSource().getPlayerOrException(), false)));
    }

    private static int decide(ServerPlayer player, boolean accept) {
        var data = player.getPersistentData();
        if (!data.getBoolean(ACTIVE)) {
            player.sendSystemMessage(Component.literal("§7Şu anda aktif bir Traitor davetin yok."));
            return 0;
        }
        if (data.getBoolean(ACCEPTED) || data.getBoolean(DECLINED)) {
            player.sendSystemMessage(Component.literal("§7Bu davet için kararını zaten verdin."));
            return 0;
        }

        if (accept) {
            data.putBoolean(ACCEPTED, true);
            data.putBoolean(DECLINED, false);
            player.sendSystemMessage(Component.literal("§aRobotlara katıldın. Artık Evil Robotlar sana saldırmayacak."));
            player.sendSystemMessage(Component.literal("§cGörevin devam ediyor: diğer oyuncuları ortadan kaldır."));
        } else {
            data.putBoolean(DECLINED, true);
            data.putBoolean(ACCEPTED, false);
            player.sendSystemMessage(Component.literal("§4Teklifi reddettin. Evil Robotlar artık seni hedef alacak!"));
        }
        return Command.SINGLE_SUCCESS;
    }

    @SubscribeEvent
    public static void onRobotKill(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) return;

        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof EvilRobotEntity)) killer = event.getSource().getDirectEntity();

        if (killer instanceof EvilRobotEntity && victim.getRandom().nextInt(4) == 0) {
            var data = victim.getPersistentData();
            if (!data.getBoolean(ACTIVE) && !data.getBoolean(ACCEPTED)) {
                data.putBoolean(PENDING, true);
            }
        }

        if (event.getSource().getEntity() instanceof ServerPlayer killerPlayer
                && killerPlayer.getPersistentData().getBoolean(ACTIVE)
                && !killerPlayer.getPersistentData().getBoolean(ACCEPTED)
                && event.getEntity() instanceof net.minecraft.world.entity.player.Player
                && killerPlayer != event.getEntity()) {
            var killerData = killerPlayer.getPersistentData();
            killerData.putInt(IDLE_TICKS, 0);
            killerData.putBoolean(ROBOT_OVERRIDE, false);
            killerData.putDouble(LAST_X, killerPlayer.getX());
            killerData.putDouble(LAST_Y, killerPlayer.getY());
            killerData.putDouble(LAST_Z, killerPlayer.getZ());
            killerData.putBoolean(HAS_POSITION, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        var oldData = event.getOriginal().getPersistentData();
        var newData = event.getEntity().getPersistentData();
        String[] keys = {PENDING, ACTIVE, ACCEPTED, DECLINED, IDLE_TICKS, MESSAGE_TIMER, ROBOT_OVERRIDE,
                LAST_X, LAST_Y, LAST_Z, HAS_POSITION};
        for (String key : keys) {
            if (oldData.contains(key)) {
                if (oldData.contains(key, net.minecraft.nbt.Tag.TAG_BYTE)) {
                    newData.putBoolean(key, oldData.getBoolean(key));
                } else {
                    newData.putInt(key, oldData.getInt(key));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();
        if (data.getBoolean(PENDING)) {
            data.remove(PENDING);
            data.putBoolean(ACTIVE, true);
            data.putBoolean(ACCEPTED, false);
            data.putBoolean(DECLINED, false);
            data.putInt(IDLE_TICKS, 0);
            data.putDouble(LAST_X, player.getX());
            data.putDouble(LAST_Y, player.getY());
            data.putDouble(LAST_Z, player.getZ());
            data.putBoolean(HAS_POSITION, true);
            data.putInt(MESSAGE_TIMER, 200);
            data.putBoolean(ROBOT_OVERRIDE, false);
            player.sendSystemMessage(Component.literal("§4GÖREV: HERKESİ ÖLDÜR"));
            player.sendSystemMessage(Component.literal("§7Robotlar zihnine sızdı. Katılmak için /accept, reddetmek için /decline yaz."));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();
        if (!data.getBoolean(ACTIVE) || data.getBoolean(ACCEPTED) || data.getBoolean(DECLINED)) return;

        // Hareket kontrolü her tick yapılır; sayaç yalnızca gerçekten hareketsizken artar.
        if (!data.getBoolean(HAS_POSITION)) {
            data.putDouble(LAST_X, player.getX());
            data.putDouble(LAST_Y, player.getY());
            data.putDouble(LAST_Z, player.getZ());
            data.putBoolean(HAS_POSITION, true);
        } else {
            double dx = player.getX() - data.getDouble(LAST_X);
            double dy = player.getY() - data.getDouble(LAST_Y);
            double dz = player.getZ() - data.getDouble(LAST_Z);
            if (dx * dx + dy * dy + dz * dz > 0.0004D) {
                data.putInt(IDLE_TICKS, 0);
            } else {
                data.putInt(IDLE_TICKS, data.getInt(IDLE_TICKS) + 1);
            }
            data.putDouble(LAST_X, player.getX());
            data.putDouble(LAST_Y, player.getY());
            data.putDouble(LAST_Z, player.getZ());
        }

        if (player.tickCount % 20 != 0) return;
        int timer = data.getInt(MESSAGE_TIMER) - 20;
        if (timer <= 0) {
            String whisper = WHISPERS[player.getRandom().nextInt(WHISPERS.length)];
            player.sendSystemMessage(Component.literal("§4" + whisper));
            timer = 400 + player.getRandom().nextInt(500);
        }
        data.putInt(MESSAGE_TIMER, timer);

        if (data.getInt(IDLE_TICKS) >= 20 * 180 && !data.getBoolean(ROBOT_OVERRIDE)) {
            data.putBoolean(ROBOT_OVERRIDE, true);
            data.putBoolean(ACCEPTED, true);
            data.putBoolean(DECLINED, false);
            player.sendSystemMessage(Component.literal("§4Direnmen işe yaramadı. Robotlar seni zorla kendi taraflarına kattı!"));
            player.sendSystemMessage(Component.literal("§cArtık robotlar seni hedef almayacak. Diğer oyunculara karşı robotların tarafındasın."));
        }
    }

    public static void clearTraitorState(ServerPlayer player) {
        String[] keys = {PENDING, ACTIVE, ACCEPTED, DECLINED, IDLE_TICKS, MESSAGE_TIMER, ROBOT_OVERRIDE,
                LAST_X, LAST_Y, LAST_Z, HAS_POSITION};
        for (String key : keys) player.getPersistentData().remove(key);
    }
}
