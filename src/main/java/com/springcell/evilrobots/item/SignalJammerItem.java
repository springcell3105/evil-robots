package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SignalJammerItem extends Item {
    public SignalJammerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            int jammed = 0;
            for (EvilRobotEntity robot : serverLevel.getEntitiesOfClass(EvilRobotEntity.class,
                    player.getBoundingBox().inflate(64.0D))) {
                if (robot.isTracking(player)) {
                    robot.jamSignalFor(160);
                    jammed++;
                }
            }
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(jammed > 0
                    ? "§bSinyal kesici etkin! " + jammed + " robotun sinyali 8 saniyeliğine kesildi."
                    : "§7Yakınında seni takip eden bir robot sinyali bulunamadı."));
            player.getCooldowns().addCooldown(this, 600);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}