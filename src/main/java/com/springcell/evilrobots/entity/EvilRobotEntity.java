package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;

public class EvilRobotEntity extends Monster {
    private static boolean huntEnabled;
    private boolean activated;
    private boolean malfunctioned;
    private boolean helping;
    private String robotVariant = "unassigned";
    private int signalJammedTicks;
    private int proximitySignalLossTicks;

    public EvilRobotEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ATTACK_DAMAGE, 35.0D)
                .add(Attributes.ARMOR, 30.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.FOLLOW_RANGE, 256.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, false));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !huntEnabled || !malfunctioned) return;
        if (getControllingPassenger() instanceof Player) return;

        if (signalJammedTicks > 0) {
            signalJammedTicks--;
            setTarget(null);
            getNavigation().stop();
            return;
        }
        if (proximitySignalLossTicks > 0) {
            proximitySignalLossTicks--;
            setTarget(null);
            getNavigation().stop();
            return;
        }

        if (helping) {
            Player ally = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(48))
                    .stream().filter(p -> p.isAlive() && !p.isSpectator()
                        && !p.getPersistentData().getBoolean("evilrobots_safe_mode") && !hasPassenger(p))
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            if (ally != null && distanceToSqr(ally) > 9) getNavigation().moveTo(ally, 1.15D);
            Monster threat = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(24))
                    .stream().filter(m -> m != this && !(m instanceof EvilRobotEntity) && m.isAlive())
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            setTarget(threat);
        } else {
            Player rejectedTraitor = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(256))
                    .stream().filter(p -> isEligibleTarget(p)
                            && p.getPersistentData().getBoolean("evilrobots_traitor_declined"))
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            if (rejectedTraitor != null && getTarget() != rejectedTraitor) {
                setTarget(rejectedTraitor);
            }
            if (getTarget() instanceof Player current && isEligibleTarget(current)
                    && distanceToSqr(current) <= 25.0D) {
                proximitySignalLossTicks = 40;
                setTarget(null);
                getNavigation().stop();
                return;
            }
            if (getTarget() == null || !getTarget().isAlive()
                    || !(getTarget() instanceof Player p) || !isEligibleTarget(p)) {
                Player target = findTarget();
                if (target != null) setTarget(target);
            }
        }
    }

    private boolean hasPassenger(Player player) {
        return getPassengers().contains(player);
    }

    private Player findTarget() {
        if (!(level() instanceof ServerLevel serverLevel)) return null;
        Player traitorTarget = serverLevel.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.level() == serverLevel && isEligibleTarget(p)
                        && p.getPersistentData().getBoolean("evilrobots_traitor_declined"))
                .min((x, y) -> Double.compare(distanceToSqr(x), distanceToSqr(y))).orElse(null);
        if (traitorTarget != null) return traitorTarget;
        String preferredName = getPreferredPlayer();
        if (!preferredName.isBlank()) {
            Player preferred = serverLevel.getServer().getPlayerList().getPlayerByName(preferredName);
            if (preferred != null && preferred.level() == serverLevel && isEligibleTarget(preferred) && distanceToSqr(preferred) > 25.0D
                   ) return preferred;
        }
        return serverLevel.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.level() == serverLevel && isEligibleTarget(p) && distanceToSqr(p) > 25.0D)
                .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
    }

    private boolean isEligibleTarget(Player player) {
        return player.isAlive() && !player.isSpectator()
                && !player.getPersistentData().getBoolean("evilrobots_safe_mode")
                && !player.getPersistentData().getBoolean("evilrobots_traitor_accepted")
                && !(player.getPersistentData().getBoolean("evilrobots_traitor_active")
                     && player.getPersistentData().getBoolean("evilrobots_traitor_robot_override"))
                && !(player.getVehicle() instanceof EvilRobotEntity);
    }

    public void jamSignalFor(int ticks) {
        signalJammedTicks = Math.max(signalJammedTicks, ticks);
        setTarget(null);
        getNavigation().stop();
    }

    public boolean isTracking(Player player) {
        return getTarget() == player;
    }

    public static void startHunt() { huntEnabled = true; }
    public static void stopHunt() { huntEnabled = false; }

    public void setRobotVariant(String variant) {
        this.robotVariant = variant;
        if (activated || malfunctioned) {
            setCustomName(net.minecraft.network.chat.Component.literal("§c" + getRobotName()));
            setCustomNameVisible(true);
        }
    }

    public String getRobotVariant() { return robotVariant; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("RobotVariant", robotVariant);
        tag.putBoolean("RobotActivated", activated);
        tag.putBoolean("RobotMalfunctioned", malfunctioned);
        tag.putBoolean("RobotHelping", helping);
        tag.putInt("SignalJammedTicks", signalJammedTicks);
        tag.putInt("ProximitySignalLossTicks", proximitySignalLossTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        robotVariant = tag.getString("RobotVariant");
        activated = tag.getBoolean("RobotActivated");
        malfunctioned = tag.getBoolean("RobotMalfunctioned");
        helping = tag.getBoolean("RobotHelping");
        signalJammedTicks = tag.getInt("SignalJammedTicks");
        proximitySignalLossTicks = tag.getInt("ProximitySignalLossTicks");
    }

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
        signalJammedTicks = 0;
        proximitySignalLossTicks = 0;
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

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        Entity attacker = source.getEntity();
        Entity directAttacker = source.getDirectEntity();
        return super.isInvulnerableTo(source)
                || source.is(DamageTypeTags.IS_FIRE)
                || attacker instanceof EvilRobotEntity
                || directAttacker instanceof EvilRobotEntity;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    protected String getRobotName() {
        return switch (robotVariant) {
            case "springcell4216" -> "Springcell4216";
            case "furkanprime" -> "Furkanprime";
            case "itsselo2" -> "itsselo2";
            case "buyukpopeyes" -> "Büyükkfc";
            default -> "Rogue Robot";
        };
    }

    protected String getPreferredPlayer() {
        return switch (robotVariant) {
            case "springcell4216" -> "springcell3105";
            case "furkanprime" -> "furkan1359";
            case "itsselo2" -> "itsselo1";
            case "buyukpopeyes" -> "minikkfc";
            default -> "";
        };
    }
}
