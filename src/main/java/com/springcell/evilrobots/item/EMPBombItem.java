package com.springcell.evilrobots.item;

import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EMPBombItem extends Item {
    public EMPBombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            var bomb = ModEntities.EMP_BOMB.get().create(level);
            if (bomb != null) {
                bomb.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                bomb.setOwner(player);
                bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.15F, 0.6F);
                if (level.addFreshEntity(bomb)) {
                    level.playSound(null, player.blockPosition(),
                            net.minecraft.sounds.SoundEvents.SNOWBALL_THROW,
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 0.65F);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    player.getCooldowns().addCooldown(this, 20);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
