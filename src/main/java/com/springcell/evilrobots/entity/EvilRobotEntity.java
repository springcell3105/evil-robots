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
    private static boolean huntEnabled;
    private boolean activated;
    private boolean malfunctioned;
    private boolean helping;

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
        if (level().isClientSide || !huntEnabled || !malfunctioned) return;
        if (getControllingPassenger() instanceof Player) return;

        if (helping) {
            Player ally = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(48))
                    .stream().filter(p -> p.isAlive() && !p.isSpectator() && !hasPassenger(p))
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            if (ally != null && distanceToSqr(ally) > 9) getNavigation().moveTo(ally, 1.15D);
            Monster threat = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(24))
                    .stream().filter(m -> m != this && !(m instanceof EvilRobotEntity) && m.isAlive())
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            setTarget(threat);
        } else if (getTarget() == null || !getTarget().isAlive()
                || !(getTarget() instanceof Player p) || p.isSpectator()) {
            Player target = findTarget();
            if (target != null) setTarget(target);
        }
    }

    private boolean hasPassenger(Player player) {
        return getPassengers().contains(player);
    }

    private Player findTarget() {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        String preferredName = getPreferredPlayer();
        if (!preferredName.isBlank()) {
            Player preferred = serverLevel.getServer().getPlayerList().getPlayerByName(preferredName);
            if (preferred != null && preferred.isAlive() && !preferred.isSpectator()) return preferred;
        }
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(64))
                .stream().filter(p -> p.isAlive() && !p.isSpectator() && !hasPassenger(p))
                .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
    }

    public static void startHunt() { huntEnabled = true; }
    public static void stopHunt() { huntEnabled = false; }

    public void beginHunt() {
        activated = true;
        malfunctioned = true;
        setCustomName(net.minecraft.network.chat.Component.literal("§c" + getRobotName()));
        setCustomNameVisible(true);
    }

    public void resetRobot() {
        activated = false;
        malfunctioned = false;
        helping = false;
        setTarget(null);
        getNavigation().stop();
        ejectPassengers();
    }

    public void setHelping(boolean value) {
        helping = value;
        setTarget(null);
    }

    public boolean isHelping() { return helping; }
    public boolean isActivated() { return activated; }
    public boolean hasMalfunctioned() { return malfunctioned; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!activated && player.getItemInHand(hand).is(ModItems.ROBOT_CORE.get())) {
            if (!level().isClientSide) {
                player.getItemInHand(hand).shrink(1);
                activated = true;
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override public boolean fireImmune() { return true; }
    @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return super.isInvulnerableTo(source) || source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE);
    }
    protected String getRobotName() { return "Rogue Robot"; }
    protected String getPreferredPlayer() { return ""; }
}