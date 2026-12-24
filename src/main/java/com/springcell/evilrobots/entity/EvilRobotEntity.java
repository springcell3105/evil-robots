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
    private boolean nadakhanFearActive;
    private int empDisabledTicks;
    private int flightTicks;

    public EvilRobotEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
        setNoGravity(false);
        moveControl = new FlyingMoveControl(this, 20, true);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    public void setTarget(net.minecraft.world.entity.LivingEntity target) {
        super.setTarget(target);
        if (target instanceof Player player) {
            getPersistentData().putUUID("evilrobots_tracked_target", player.getUUID());
        } else {
            getPersistentData().remove("evilrobots_tracked_target");
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FLYING_SPEED, 0.42D)
                .add(Attributes.FOLLOW_RANGE, 96.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, false));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (remoteAttackCooldown > 0) remoteAttackCooldown--;
        tickVisualEffects();
        if (empDisabledTicks > 0) {
            empDisabledTicks--;
            setTarget(null);
            setAggressive(false);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (empDisabledTicks == 0) {
                setNoAi(false);
            }
            return;
        }
        // Evil Springcell, Nadakhan maskesini takan oyuncuyu görünce donar ve zayıflar.
        if ("springcell4216".equals(robotVariant)) {
            boolean seesNadakhanMask = level().players().stream()
                    .anyMatch(player -> player.isAlive() && !player.isSpectator()
                            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                                    .is(ModItems.NADAKHAN_MASK.get())
                            && distanceToSqr(player) <= 24.0D * 24.0D);
            if (seesNadakhanMask) {
                if (!nadakhanFearActive) {
                    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.0D);
                    getAttribute(Attributes.ARMOR).setBaseValue(6.0D);
                    getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(3.0D);
                    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.14D);
                    getAttribute(Attributes.FLYING_SPEED).setBaseValue(0.21D);
                    nadakhanFearActive = true;
                }
                setTarget(null);
                setAggressive(false);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            } else if (nadakhanFearActive) {
                getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(14.0D);
                getAttribute(Attributes.ARMOR).setBaseValue(12.0D);
                getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(6.0D);
                getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.28D);
                getAttribute(Attributes.FLYING_SPEED).setBaseValue(0.42D);
                nadakhanFearActive = false;
            }
        }
        // Büyükkfc, göz bandı takan korsan oyuncuyu görünce korkudan donar.
        if ("buyukpopeyes".equals(robotVariant)) {
            boolean seesPirate = level().players().stream()
                    .anyMatch(player -> player.isAlive() && !player.isSpectator()
                            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                                    .is(com.springcell.evilrobots.registry.ModItems.BLINDFOLD.get())
                            && distanceToSqr(player) <= 24.0D * 24.0D);
            if (seesPirate) {
                setTarget(null);
                setAggressive(false);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            }
        }

        if (remoteControlTicks > 0) {
            remoteControlTicks--;
            setAggressive(false);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        // Hunt kapalıyken hedef seçilmesini veya yarım kalmış saldırıların sürmesini engelle.
        if (!huntEnabled || !malfunctioned) {
            flightTicks = 0;
            setNoGravity(false);
            setAggressive(false);
            if (getTarget() != null) setTarget(null);
            if (!getNavigation().isDone()) getNavigation().stop();
            return;
        }

        if (signalJammedTicks > 0) {
            flightTicks = 0;
            setNoGravity(false);
            signalJammedTicks--;
            setAggressive(false);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        // Hedef taramasını saniyede bir yap; hedef geçerliyse her tick yeniden arama.
        if (tickCount % 20 != 0) {
            updateFlightMode();
            return;
        }
        if (getTarget() instanceof Player current && !isEligibleTarget(current)) {
            setTarget(null);
        }
        Player selectedTarget = findTarget();
        if (selectedTarget != null && getTarget() != selectedTarget) {
            setTarget(selectedTarget);
        }
        if (getTarget() instanceof ServerPlayer crossDimensionTarget
                && crossDimensionTarget.serverLevel() != level()) {
            com.springcell.evilrobots.event.RobotDimensionFollow.follow(this, crossDimensionTarget);
            return;
        }
        setAggressive(getTarget() instanceof Player target && isEligibleTarget(target));
        updateFlightMode();
    }

    // Robotlar yalnızca hedefe hızla yetişirken, yüksekteki hedefe çıkarken
    // veya ölümcül bir düşüşten kurtulmaları gerektiğinde uçar.
    private void updateFlightMode() {
        // Acil düşüş kontrolü her tick çalışır; diğer uçuş kararları 5 tick'te bir alınır.
        boolean fallingDangerously = !onGround()
                && getDeltaMovement().y < -0.35D
                && fallDistance >= 3.0F;
        if (fallingDangerously) {
            flightTicks = Math.max(flightTicks, 40);
            setNoGravity(true);
            return;
        }

        // Uçuş süresini her tick azaltarak karar aralığının uçuşu uzatmasını önle.
        if (tickCount % 5 != 0) {
            if (flightTicks > 0) flightTicks--;
            setNoGravity(flightTicks > 0);
            return;
        }

        Player target = getTarget() instanceof Player player && isEligibleTarget(player) ? player : null;
        boolean needsToReachTarget = target != null
                && (distanceToSqr(target) > 14.0D * 14.0D
                    || target.getY() > getY() + 3.5D);

        if (needsToReachTarget) {
            flightTicks = 20;
        } else if (flightTicks > 0) {
            flightTicks--;
        }

        setNoGravity(flightTicks > 0);
    }

    private void tickVisualEffects() {
        if (!(level() instanceof ServerLevel server) || !malfunctioned || tickCount % 6 != 0) return;
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                getX(), getY() + getBbHeight() * 0.55D, getZ(), 2, 0.32D, 0.42D, 0.32D, 0.015D);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                getX(), getY() + getBbHeight() * 0.5D, getZ(), 1, 0.22D, 0.28D, 0.22D, 0.005D);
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
        // Yalnızca aynı boyuttaki oyuncuları tara; tüm sunucudaki oyuncu listesini dolaşma.
        String preferredName = getPreferredPlayer();
        if (!preferredName.isBlank() && level() instanceof ServerLevel serverLevel) {
            ServerPlayer globalPreferred = serverLevel.getServer().getPlayerList().getPlayerByName(preferredName);
            if (globalPreferred != null && isEligibleTarget(globalPreferred)) {
                return globalPreferred;
            }
        }
        Player preferred = null;
        Player nearest = null;
        Player rejectedTraitor = null;
        double nearestDistance = Double.MAX_VALUE;
        double traitorDistance = Double.MAX_VALUE;

        for (Player candidate : level().players()) {
            if (!isEligibleTarget(candidate)) continue;
            double distance = distanceToSqr(candidate);
            if (candidate.getPersistentData().getBoolean("evilrobots_traitor_declined")) {
                if (distance < traitorDistance) {
                    traitorDistance = distance;
                    rejectedTraitor = candidate;
                }
            }
            if (!preferredName.isBlank() && preferredName.equals(candidate.getGameProfile().getName())) {
                preferred = candidate;
            }
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }
        // The assigned preferred player outranks opportunistic traitor/falling targets.
        if (preferred != null) return preferred;
        if (rejectedTraitor != null) return rejectedTraitor;

        // Öncelikli hedef yoksa, yakında düşerek ölecek oyuncuya son darbeyi vurup kill almaya çalış.
        // itsselo2, kendi öncelikli hedefi yoksa diğer robotların almak üzere olduğu kill'leri çalmaya çalışır.
        if ("itsselo2".equals(robotVariant)) {
            Player stolenKillOpportunity = null;
            double stolenKillDistance = Double.MAX_VALUE;
            var nearbyRobots = level().getEntitiesOfClass(EvilRobotEntity.class,
                    getBoundingBox().inflate(64.0D),
                    otherRobot -> otherRobot != this && otherRobot.isAlive()
                            && otherRobot.isActivated() && otherRobot.hasMalfunctioned());
            for (EvilRobotEntity otherRobot : nearbyRobots) {
                if (!(otherRobot.getTarget() instanceof Player attackedPlayer)
                        || !isEligibleTarget(attackedPlayer)
                        || attackedPlayer.getHealth() > Math.max(6.0F, attackedPlayer.getMaxHealth() * 0.30F)) {
                    continue;
                }
                double distance = distanceToSqr(attackedPlayer);
                if (distance < stolenKillDistance) {
                    stolenKillDistance = distance;
                    stolenKillOpportunity = attackedPlayer;
                }
            }
            if (stolenKillOpportunity != null) return stolenKillOpportunity;
        }

        Player fallingKillOpportunity = null;
        double opportunityDistance = Double.MAX_VALUE;
        for (Player candidate : level().players()) {
            if (!isEligibleTarget(candidate) || candidate.onGround()
                    || candidate.getDeltaMovement().y >= -0.25D
                    || candidate.fallDistance < 4.0F
                    || distanceToSqr(candidate) > 64.0D * 64.0D) {
                continue;
            }
            double predictedFallDamage = Math.max(0.0D, Math.floor(candidate.fallDistance - 3.0F));
            if (predictedFallDamage + 1.0D < candidate.getHealth()) continue;

            double distance = distanceToSqr(candidate);
            if (distance < opportunityDistance) {
                opportunityDistance = distance;
                fallingKillOpportunity = candidate;
            }
        }
        return fallingKillOpportunity != null ? fallingKillOpportunity : nearest;
    }

    private boolean isEligibleTarget(Player player) {
        return player.isAlive() && !player.isSpectator()
                && (!"buyukpopeyes".equals(robotVariant)
                    || !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(ModItems.BLINDFOLD.get()))
                && !player.getPersistentData().getBoolean("evilrobots_safe_mode")
                && !player.getPersistentData().getBoolean("evilrobots_possessed")
                && !player.getPersistentData().getBoolean("evilrobots_traitor_accepted")
                && !(player.getPersistentData().getBoolean("evilrobots_traitor_active")
                     && player.getPersistentData().getBoolean("evilrobots_traitor_robot_override"))
                && !(player.getVehicle() instanceof EvilRobotEntity);
    }

    public void disableByEmp(int ticks) {
        empDisabledTicks = Math.max(empDisabledTicks, ticks);
        setNoAi(true);
        setTarget(null);
        setAggressive(false);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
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
        tag.putInt("EMPDisabledTicks", empDisabledTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        robotVariant = tag.getString("RobotVariant");
        activated = tag.getBoolean("RobotActivated");
        malfunctioned = tag.getBoolean("RobotMalfunctioned");
        signalJammedTicks = tag.getInt("SignalJammedTicks");
        proximitySignalLossTicks = tag.getInt("ProximitySignalLossTicks");
        empDisabledTicks = tag.getInt("EMPDisabledTicks");
        if (empDisabledTicks > 0) setNoAi(true);
    }

    public void beginHunt() {
        activated = true;
        malfunctioned = true;
        Player initialTarget = findTarget();
        if (initialTarget != null) setTarget(initialTarget);
        setAggressive(initialTarget != null);
        setCustomName(net.minecraft.network.chat.Component.literal("§c" + getRobotName()));
        setCustomNameVisible(true);
        if (level() instanceof ServerLevel server) {
            server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,
                    net.minecraft.sounds.SoundSource.HOSTILE, 0.9F, 0.75F);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                    getX(), getY() + 1.0D, getZ(), 55, 0.8D, 0.9D, 0.8D, 0.15D);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    getX(), getY() + 1.0D, getZ(), 35, 0.7D, 0.8D, 0.7D, 0.08D);
        }
    }

    public void resetRobot() {
        activated = false;
        malfunctioned = false;
        signalJammedTicks = 0;
        proximitySignalLossTicks = 0;
        setTarget(null);
        setAggressive(false);
        flightTicks = 0;
        setNoGravity(false);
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
                if (level() instanceof ServerLevel server) {
                    server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT,
                            net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.25F);
                    server.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                            getX(), getY() + 1.0D, getZ(), 20, 0.45D, 0.55D, 0.45D, 0.04D);
                }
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