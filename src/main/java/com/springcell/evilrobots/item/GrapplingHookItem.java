package com.springcell.evilrobots.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class GrapplingHookItem extends Item {
    public GrapplingHookItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().scale(32.0D));
            BlockHitResult hit = level.clip(new ClipContext(start, end,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 destination = hit.getType() == HitResult.Type.MISS
                    ? end : hit.getLocation();
            Vec3 pull = destination.subtract(player.position()).normalize().scale(1.55D);
            player.setDeltaMovement(pull.x, Math.max(0.35D, pull.y), pull.z);
            player.hurtMarked = true;
            player.fallDistance = 0.0F;
            player.getCooldowns().addCooldown(this, 35);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
