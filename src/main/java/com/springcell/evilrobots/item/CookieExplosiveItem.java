package com.springcell.evilrobots.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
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
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();

        // The cookie charge chains every already-primed TNT within its 25-block trigger radius.
        for (PrimedTnt tnt : level.getEntitiesOfClass(PrimedTnt.class,
                new net.minecraft.world.phys.AABB(pos).inflate(25.0D))) {
            if (tnt.isAlive()) tnt.setFuse(0);
        }

        level.explode(player, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                2.5F, Level.ExplosionInteraction.TNT);
        if (player == null || !player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
