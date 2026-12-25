package com.springcell.evilrobots.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class CookieExplosiveItem extends Item {
    public CookieExplosiveItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().scale(32.0D));
            var hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            Vec3 target = hit.getType() == HitResult.Type.MISS
                    ? player.position().add(player.getLookAngle().scale(8.0D))
                    : hit.getLocation();
            detonate(level, player, BlockPos.containing(target));
            if (!player.getAbilities().instabuild) stack.shrink(1);
            player.getCooldowns().addCooldown(this, 60);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();

        detonate(level, player, pos);
        if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        if (player != null) player.getCooldowns().addCooldown(this, 60);
        return InteractionResult.CONSUME;
    }

    private static void detonate(Level level, Player player, BlockPos pos) {
        // Trigger primed TNT in a 25-block radius, then create the cookie blast.
        for (PrimedTnt tnt : level.getEntitiesOfClass(PrimedTnt.class,
                new net.minecraft.world.phys.AABB(pos).inflate(25.0D))) {
            if (tnt.isAlive()) tnt.setFuse(0);
        }
        level.explode(player, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                2.5F, Level.ExplosionInteraction.TNT);
    }
}
