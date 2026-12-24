package com.springcell.evilrobots.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class EnergyBlasterItem extends Item {
    public EnergyBlasterItem(Properties properties) { super(properties.durability(500)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().scale(32.0));
            BlockHitResult blockHit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 hitEnd = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();
            EntityHitResult entityHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                    level, player, start, hitEnd, player.getBoundingBox().expandTowards(player.getLookAngle().scale(32.0)).inflate(1.0),
                    entity -> entity instanceof LivingEntity && entity != player);
            if (entityHit != null && entityHit.getEntity() instanceof LivingEntity target) {
                target.hurt(level.damageSources().playerAttack(player), 18.0F);
                target.setSecondsOnFire(2);
            }
            Vec3 particleEnd = entityHit != null ? entityHit.getLocation() : hitEnd;
            if (level instanceof ServerLevel serverLevel) {
                for (int i = 0; i < 12; i++) {
                    Vec3 point = start.lerp(particleEnd, i / 12.0);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
            player.getCooldowns().addCooldown(this, 25);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
