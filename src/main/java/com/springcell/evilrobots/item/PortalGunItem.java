package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.PortalPearlEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PortalGunItem extends Item {
    public PortalGunItem(Properties properties) {
        super(properties.stacksTo(1).durability(128));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            PortalPearlEntity pearl = new PortalPearlEntity(level, serverPlayer);
            pearl.setItem(stack);
            pearl.shootFromRotation(serverPlayer, serverPlayer.getXRot(), serverPlayer.getYRot(),
                    0.0F, 1.5F, 1.0F);
            level.addFreshEntity(pearl);
            level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 0.5F, 0.8F);
            stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
