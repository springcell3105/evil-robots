package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class EvilRobotEntity extends Monster {
    private boolean activated;
    private int malfunctionTicks = -1;
    private boolean malfunctioned;

    public EvilRobotEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ATTACK_DAMAGE, 35.0D)
                .add(Attributes.ARMOR, 30.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !activated || malfunctioned) return;

        malfunctionTicks++;
        if (malfunctionTicks >= 20 * 60 * 5) {
            malfunctioned = true;
            setCustomName(net.minecraft.network.chat.Component.literal("§c" + getRobotName()));
            Player target = findPreferredTarget();
            if (target != null) setTarget(target);
        }
        if (malfunctioned && (getTarget() == null || !getTarget().isAlive())) {
            Player target = findPreferredTarget();
            if (target != null) setTarget(target);
        }
    }

    private Player findPreferredTarget() {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        Player preferred = serverLevel.getServer().getPlayerList().getPlayerByName(getPreferredPlayer());
        if (preferred != null && preferred.isAlive()) return preferred;
        return level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(64))
                .stream().filter(Player::isAlive)
                .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b)))
                .orElse(null);
    }

    public void activate() {
        activated = true;
        malfunctionTicks = 0;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!activated && player.getItemInHand(hand).is(ModItems.ROBOT_CORE.get())) {
            if (!level().isClientSide) {
                player.getItemInHand(hand).shrink(1);
                activate();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override public boolean fireImmune() { return true; }
    public boolean isActivated() { return activated; }
    public boolean hasMalfunctioned() { return malfunctioned; }
    protected String getRobotName() { return "Rogue Robot"; }
    protected String getPreferredPlayer() { return ""; }
}
