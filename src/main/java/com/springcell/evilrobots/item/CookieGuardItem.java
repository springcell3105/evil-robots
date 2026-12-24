package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.CookieGuardEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class CookieGuardItem extends Item {
    public CookieGuardItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        CookieGuardEntity guard = ModEntities.COOKIE_GUARD.get().create(level);
        if (guard == null) return InteractionResult.FAIL;
        guard.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot(), 0.0F);
        if (context.getPlayer() != null) guard.setOwner(context.getPlayer());
        if (!level.addFreshEntity(guard)) return InteractionResult.FAIL;
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild)
            context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
