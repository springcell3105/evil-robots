package com.springcell.evilrobots.item;

import com.springcell.evilrobots.entity.EvilRobotEntity;
import com.springcell.evilrobots.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class RobotAssemblyItem extends Item {
    private final String robotId;

    public RobotAssemblyItem(String robotId, Properties properties) {
        super(properties.stacksTo(1));
        this.robotId = robotId;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        EntityType<? extends EvilRobotEntity> type = switch (robotId) {
            case "springcell4216" -> ModEntities.SPRINGCELL4216_ROBOT.get();
            case "furkan2460" -> ModEntities.FURKAN2460_ROBOT.get();
            case "itsselo2" -> ModEntities.ITSSELO2_ROBOT.get();
            case "buyukpopeyes" -> ModEntities.BUYUKKFC_ROBOT.get();
            default -> null;
        };
        if (type == null) return InteractionResult.FAIL;
        EvilRobotEntity robot = type.create(level);
        if (robot == null) return InteractionResult.FAIL;
        robot.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                context.getPlayer() == null ? 0.0F : context.getPlayer().getYRot(), 0.0F);
        if (!level.addFreshEntity(robot)) return InteractionResult.FAIL;
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }
}
