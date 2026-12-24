package com.springcell.evilrobots.item;

import com.springcell.evilrobots.portal.PortalManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class PortalGunItem extends Item {
    public PortalGunItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.PASS;
        PortalManager.setFromGun((net.minecraft.server.level.ServerLevel) context.getLevel(),
                context.getClickedPos().relative(context.getClickedFace()), player);
        return InteractionResult.CONSUME;
    }
}
