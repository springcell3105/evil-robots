package com.springcell.evilrobots.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public class PowerGauntletItem extends SwordItem {
    public PowerGauntletItem(Properties properties) {
        super(Tiers.DIAMOND, 7, -2.2F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker instanceof Player player) {
            target.knockback(1.6F, player.getX() - target.getX(), player.getZ() - target.getZ());
            var nearby = player.level().getEntitiesOfClass(LivingEntity.class,
                    target.getBoundingBox().inflate(2.5D),
                    entity -> entity != player && entity != target && entity.isAlive());
            for (LivingEntity entity : nearby) {
                entity.hurt(player.damageSources().playerAttack(player), 4.0F);
                entity.knockback(0.8F, player.getX() - entity.getX(), player.getZ() - entity.getZ());
            }
        }
        return result;
    }
}
