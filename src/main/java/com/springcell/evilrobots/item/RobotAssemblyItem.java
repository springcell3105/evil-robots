package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class RobotAssemblyItem extends Item {
    private final String variant;

    public RobotAssemblyItem(String variant, Properties properties) {
        super(properties.stacksTo(1));
        this.variant = variant;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        EvilRobotEntity robot = ModEntities.EVIL_ROBOT.get().create(level);
        if (robot == null) return InteractionResult.FAIL;
        robot.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot(), 0.0F);
        robot.setRobotVariant(variant);
        if (!level.addFreshEntity(robot)) return InteractionResult.FAIL;
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}