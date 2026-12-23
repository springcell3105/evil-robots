package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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
import net.minecraft.world.phys.Vec3;

public class EvilRobotEntity extends Monster {
    private static boolean huntEnabled;
    private boolean activated;
    private boolean malfunctioned;
    private String robotVariant = "unassigned";
    private int signalJammedTicks;
    private int proximitySignalLossTicks;
    private int remoteControlTicks;
    private int remoteAttackCooldown;

    public EvilRobotEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ATTACK_DAMAGE, 35.0D)
                .add(Attributes.ARMOR, 30.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.FLYING_SPEED, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 256.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5D, false));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10,
                true, false, entity -> huntEnabled && malfunctioned
                        && entity instanceof Player target && isEligibleTarget(target)));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (remoteAttackCooldown > 0) remoteAttackCooldown--;
        if (remoteControlTicks > 0) {
            remoteControlTicks--;
            setAggressive(false);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        // Hunt kapalıyken hedef seçilmesini veya yarım kalmış saldırıların sürmesini engelle.
        if (!huntEnabled || !malfunctioned) {
            setAggressive(false);
            if (getTarget() != null) setTarget(null);
            if (!getNavigation().isDone()) getNavigation().stop();
            return;
        }

        if (signalJammedTicks > 0) {
            signalJammedTicks--;
            setAggressive(false);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        // Hedef taramasını her tick yerine yarım saniyede bir yap; büyük AABB taramasından kaçın.
        if (tickCount % 10 != 0) return;
        if (!(level() instanceof ServerLevel serverLevel)) return;
        Player rejectedTraitor = serverLevel.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.level() == serverLevel && isEligibleTarget(p)
                        && p.getPersistentData().getBoolean("evilrobots_traitor_declined"))
                .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
        if (rejectedTraitor != null && getTarget() != rejectedTraitor) {
            setTarget(rejectedTraitor);
        }
        Player priorityTarget = findTarget();
        if (priorityTarget != null && getTarget() != priorityTarget) {
            setTarget(priorityTarget);
        } else if (getTarget() == null || !getTarget().isAlive()
                || !(getTarget() instanceof Player p) || !isEligibleTarget(p)) {
            setTarget(null);
        }
        setAggressive(getTarget() != null);
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
    }

    public void remoteControl(ServerPlayer controller, float yaw, float pitch, float forward,
                              float strafe, boolean jump, boolean sneak, boolean attack) {
        if (!controller.isSpectator() || controller.getCamera() != this) return;
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)
                || !Float.isFinite(forward) || !Float.isFinite(strafe)) return;
        yaw = yaw % 360.0F;
        pitch = Math.max(-90.0F, Math.min(90.0F, pitch));
        forward = Math.max(-1.0F, Math.min(1.0F, forward));
        strafe = Math.max(-1.0F, Math.min(1.0F, strafe));
        remoteControlTicks = 3;
        setYRot(yaw);
        setXRot(pitch);
        yRotO = yaw;
        xRotO = pitch;
        Vec3 look = getLookAngle();
        Vec3 flatForward = new Vec3(-Math.sin(Math.toRadians(yaw)), 0.0D,
                Math.cos(Math.toRadians(yaw))).normalize();
        Vec3 right = new Vec3(flatForward.z, 0.0D, -flatForward.x);
        // W/S follows the camera pitch, allowing the robot to fly where it aims.
        Vec3 motion = look.scale(forward).add(right.scale(strafe));
        if (motion.lengthSqr() > 1.0D) motion = motion.normalize();
        double vertical = (jump ? 0.65D : 0.0D) - (sneak ? 0.65D : 0.0D);
        move(MoverType.SELF, new Vec3(motion.x * 0.75D, vertical, motion.z * 0.75D));
        setDeltaMovement(Vec3.ZERO);
        if (attack && remoteAttackCooldown == 0) {
            Vec3 eye = getEyePosition();
            Vec3 end = eye.add(look.scale(3.5D));
            var box = getBoundingBox().expandTowards(look.scale(3.5D)).inflate(0.8D);
            var target = level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box,
                    e -> e != this && e.isAlive() && !(e instanceof EvilRobotEntity))
                    .stream().filter(e -> e.getBoundingBox().clip(eye, end).isPresent())
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            if (target != null) {
                doHurtTarget(target);
                remoteAttackCooldown = 10;
            }
        }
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
            if (preferred != null && preferred.level() == serverLevel && isEligibleTarget(preferred)
                     ) return preferred;
        }
        return serverLevel.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.level() == serverLevel && isEligibleTarget(p))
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
        tag.putInt("SignalJammedTicks", signalJammedTicks);
        tag.putInt("ProximitySignalLossTicks", proximitySignalLossTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        robotVariant = tag.getString("RobotVariant");
        activated = tag.getBoolean("RobotActivated");
        malfunctioned = tag.getBoolean("RobotMalfunctioned");
        signalJammedTicks = tag.getInt("SignalJammedTicks");
        proximitySignalLossTicks = tag.getInt("ProximitySignalLossTicks");
    }

    public void beginHunt() {
        activated = true;
        malfunctioned = true;
        Player initialTarget = findTarget();
        if (initialTarget != null) setTarget(initialTarget);
        setAggressive(initialTarget != null);
        setCustomName(net.minecraft.network.chat.Component.literal("§c" + getRobotName()));
        setCustomNameVisible(true);
    }

    public void resetRobot() {
        activated = false;
        malfunctioned = false;
        signalJammedTicks = 0;
        proximitySignalLossTicks = 0;
        setTarget(null);
        setAggressive(false);
        getNavigation().stop();
        ejectPassengers();
        remoteControlTicks = 0;
        remoteAttackCooldown = 0;
    }

    public boolean isActivated() { return activated; }
    public boolean hasMalfunctioned() { return malfunctioned; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!activated && player.getItemInHand(hand).is(ModItems.ROBOT_CORE.get())) {
            if (!level().isClientSide) {
                player.getItemInHand(hand).shrink(1);
                activated = true;
                setCustomName(net.minecraft.network.chat.Component.literal("§a" + getRobotName()));
                setCustomNameVisible(true);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aRobot Core etkinleştirildi: " + getRobotName()));
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (activated && getHealth() < getMaxHealth()
                && player.getItemInHand(hand).is(net.minecraft.world.item.Items.IRON_INGOT)) {
            if (!level().isClientSide) {
                player.getItemInHand(hand).shrink(1);
                heal(25.0F);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aRobot 25 HP tamir edildi. §f"
                        + (int) getHealth() + "/" + (int) getMaxHealth() + " HP"));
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