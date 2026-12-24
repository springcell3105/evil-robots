package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class StatusTabletItem extends Item {
    public StatusTabletItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer viewer) {
            viewer.sendSystemMessage(Component.literal("§8§m------------------------------"));
            viewer.sendSystemMessage(Component.literal("§b§lEVIL ROBOTS  §7|  §fDURUM KONTROLÜ"));
            viewer.sendSystemMessage(Component.literal("§8§m------------------------------"));

            int playerCount = 0;
            for (ServerPlayer online : viewer.server.getPlayerList().getPlayers()) {
                playerCount++;
                String state = online.isAlive() ? "§aHayatta" : "§cÖlü";
                viewer.sendSystemMessage(Component.literal("§f" + online.getGameProfile().getName()
                        + " §8- " + state + " §7| §c" + (int) online.getHealth()
                        + "§7/§c" + (int) online.getMaxHealth() + " HP"));
            }
            if (playerCount == 0) {
                viewer.sendSystemMessage(Component.literal("§7Çevrimiçi oyuncu yok."));
            }

            int robotCount = 0;
            for (var serverLevel : viewer.server.getAllLevels()) {
                for (Entity entity : serverLevel.getEntities().getAll()) {
                    if (!(entity instanceof EvilRobotEntity robot)) continue;
                    robotCount++;
                    String robotName = switch (robot.getRobotVariant()) {
                        case "springcell4216" -> "Springcell4216";
                        case "furkanprime" -> "Furkanprime";
                        case "itsselo2" -> "itsselo2";
                        case "buyukpopeyes" -> "Büyükkfc";
                        default -> "Tanımsız Robot";
                    };
                    String activity = robot.hasMalfunctioned() ? "§cAV MODU" :
                            robot.isActivated() ? "§eETKİN" : "§7BEKLEMEDE";
                    String tracking = robot.getTarget() instanceof Player ? "§eHedef takip ediyor" : "§7Hedef yok";
                    viewer.sendSystemMessage(Component.literal("§b" + robotName + " §8- " + activity
                            + " §7| §c" + (int) robot.getHealth() + "§7/§c"
                            + (int) robot.getMaxHealth() + " HP §8| " + tracking));
                }
            }
            if (robotCount == 0) {
                viewer.sendSystemMessage(Component.literal("§7Henüz dünyada robot yok."));
            }
            viewer.sendSystemMessage(Component.literal("§8§m------------------------------"));
            viewer.sendSystemMessage(Component.literal("§7Gizli roller güvenlik nedeniyle bu ekranda gösterilmez."));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
