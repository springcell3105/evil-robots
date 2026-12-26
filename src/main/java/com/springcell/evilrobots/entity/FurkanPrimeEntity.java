package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import com.springcell.evilrobots.portal.PortalManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FurkanPrimeEntity extends Monster {
    private int portalTicks = 2400;
    private boolean attacked;
    private int empDisabledTicks;
    private int specialAttackCooldown = 160;
    private int specialAttackCharge;
    private int laserCooldown = 100;
    private int punchCooldown = 0;
    private java.util.UUID provokedPlayer;
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(FurkanPrimeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_CHARGE =
            SynchedEntityData.defineId(FurkanPrimeEntity.class, EntityDataSerializers.INT);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("Furkan Prime"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public FurkanPrimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        // Furkan Prime is a ground boss; only his laser and shockwave are ranged attacks.
        setNoGravity(false);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10000.0D)
                .add(Attributes.ATTACK_DAMAGE, 85.0D)
                .add(Attributes.ARMOR, 100.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 80.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.42D)
                .add(Attributes.FLYING_SPEED, 0.85D)
                .add(Attributes.FOLLOW_RANGE, 128.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 1);
        entityData.define(ATTACK_CHARGE, 0);
    }

    public int getBossPhase() { return entityData.get(PHASE); }
    public int getAttackCharge() { return entityData.get(ATTACK_CHARGE); }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Hunt every living creature except the Evil Robots faction.
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this,
                net.minecraft.world.entity.LivingEntity.class, 10, true, false,
                entity -> isEligibleBossTarget(entity)));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        // Furkan Prime is an independent boss: robot /start and /stop commands
        // must not disable his target selection or combat AI.

        updateBossPhase();
        if (getTarget() != null) attacked = true;
        bossEvent.setProgress(Math.max(0.0F, getHealth() / getMaxHealth()));

        if (empDisabledTicks > 0) {
            empDisabledTicks--;
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (empDisabledTicks == 0) setNoAi(false);
            return;
        }

        if (specialAttackCooldown > 0) specialAttackCooldown--;
        if (laserCooldown > 0) laserCooldown--;
        if (punchCooldown > 0) punchCooldown--;
        if (specialAttackCharge > 0) {
            specialAttackCharge--;
            entityData.set(ATTACK_CHARGE, specialAttackCharge);
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(0.25D));
            if (level() instanceof ServerLevel server && specialAttackCharge % 3 == 0) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(),
                        10, 0.9D, 0.8D, 0.9D, 0.12D);
                server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0D, getZ(),
                        5, 0.6D, 0.7D, 0.6D, 0.04D);
                if (specialAttackCharge % 6 == 0) {
                    double warningRadius = getBossPhase() == 3 ? 8.0D : 6.0D;
                    double ringY = getY() - 0.9D;
                    for (int i = 0; i < 24; i++) {
                        double angle = Math.PI * 2.0D * i / 24.0D;
                        server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                getX() + Math.cos(angle) * warningRadius, ringY,
                                getZ() + Math.sin(angle) * warningRadius,
                                1, 0.025D, 0.025D, 0.025D, 0.01D);
                    }
                }
            }
            if (specialAttackCharge == 0) unleashShockwave();
            return;
        }

        net.minecraft.world.entity.LivingEntity target = getTarget();
        if (target != null && target.isAlive()) {
            // Ground pursuit: pathfind across terrain instead of flying toward target coordinates.
            double distance = distanceToSqr(target);
            if (distance > 3.5D * 3.5D) {
                double speed = getBossPhase() == 3 ? 1.25D : getBossPhase() == 2 ? 1.05D : 0.9D;
                if (tickCount % 10 == 0) getNavigation().moveTo(target, speed);
            } else {
                getNavigation().stop();
            }

            // Guaranteed close-range punch: do not rely on navigation goal timing.
            // This direct attack also synchronizes the standard player-model swing animation.
            if (distance <= 4.5D * 4.5D && punchCooldown == 0) {
                target.hurt(damageSources().mobAttack(this),
                        (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                swing(InteractionHand.MAIN_HAND);
                playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_STRONG, 1.8F, 0.65F);
                punchCooldown = getBossPhase() == 3 ? 8 : getBossPhase() == 2 ? 10 : 12;
            }

            // Laser is reserved for long range so it cannot replace close combat.
            if (distance > 10.0D * 10.0D && distance <= 40.0D * 40.0D
                    && laserCooldown == 0) {
                fireLaser(target);
                laserCooldown = getBossPhase() == 3 ? 80 : getBossPhase() == 2 ? 100 : 120;
            }

            // Shockwave is reserved for mid-range and cannot interrupt close punches.
            if (distance <= 9.0D * 9.0D && distance > 5.5D * 5.5D
                    && specialAttackCooldown == 0) {
                specialAttackCooldown = getBossPhase() == 3 ? 100 : getBossPhase() == 2 ? 150 : 200;
                specialAttackCharge = getBossPhase() == 3 ? 8 : 12;
                entityData.set(ATTACK_CHARGE, specialAttackCharge);
                playSound(net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.55F);
            }
        } else {
            // No target: damp horizontal drift so the boss does not fly off randomly.
            Vec3 velocity = getDeltaMovement();
            setDeltaMovement(velocity.x * 0.75D, velocity.y * 0.75D, velocity.z * 0.75D);
        }

        // Seyrek aura parçacıkları sunucu ve ağ yükünü azaltır.
        if (tickCount % 12 == 0 && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(),
                    3, 0.45D, 0.7D, 0.45D, 0.025D);
            if (getBossPhase() >= 2) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(),
                        2, 0.35D, 0.5D, 0.35D, 0.02D);
            }
        }

        if (!attacked && --portalTicks <= 0) {
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(),
                        50, 1.0D, 1.2D, 1.0D, 0.12D);
                server.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.0D, getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            discard();
        }
    }

    private void updateBossPhase() {
        int next = getHealth() <= getMaxHealth() * 0.30F ? 3
                : getHealth() <= getMaxHealth() * 0.65F ? 2 : 1;
        if (next != entityData.get(PHASE)) {
            entityData.set(PHASE, next);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(next == 3 ? 0.58D : next == 2 ? 0.50D : 0.42D);
            getAttribute(Attributes.FLYING_SPEED).setBaseValue(next == 3 ? 1.05D : next == 2 ? 0.95D : 0.85D);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(next == 3 ? 140.0D : next == 2 ? 110.0D : 85.0D);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0D, getZ(),
                        2, 0.8D, 0.8D, 0.8D, 0.0D);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(),
                        45, 1.0D, 1.2D, 1.0D, 0.12D);
                server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.WITHER_SPAWN,
                        net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, next == 3 ? 0.75F : 1.0F);
            }
            bossEvent.setColor(next == 3 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        }
    }


    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // Cookie Explosive/TNT chains should pressure the boss, not delete him in a few hits.
        float adjustedDamage = source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                ? amount * 0.05F : amount;
        boolean damaged = super.hurt(source, adjustedDamage);
        if (damaged && !level().isClientSide) {
            attacked = true;
            net.minecraft.world.entity.Entity attacker = source.getEntity();
            if (!(attacker instanceof Player)) attacker = source.getDirectEntity();
            if (attacker instanceof net.minecraft.world.entity.LivingEntity living
                    && isEligibleBossTarget(living)) {
                setTarget(living);
                setLastHurtByMob(living);
            }
        }
        return damaged;
    }

    private boolean isEligibleBossTarget(net.minecraft.world.entity.LivingEntity entity) {
        if (entity == this || !entity.isAlive()
                || entity instanceof EvilRobotEntity
                || entity instanceof FurkanPrimeNpcEntity
                || entity instanceof net.minecraft.world.entity.player.Player player && player.isSpectator()) {
            return false;
        }

        // Cookie Guard is deliberately hostile to the boss and is a valid target.
        if (entity instanceof CookieGuardEntity) return true;

        // All other living entities are valid targets as well.
        return true;
    }

    private void fireLaser(net.minecraft.world.entity.LivingEntity target) {
        if (!(level() instanceof ServerLevel server) || target == null || !target.isAlive()) return;

        Vec3 start = position().add(0.0D, getBbHeight() * 0.72D, 0.0D);
        Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 beam = end.subtract(start);
        double length = beam.length();
        if (length < 0.1D) return;

        // Stop the beam at solid blocks so the laser cannot shoot through walls.
        net.minecraft.world.phys.BlockHitResult blockHit = level().clip(
                new net.minecraft.world.level.ClipContext(start, end,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        Vec3 beamEnd = blockHit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                ? end : blockHit.getLocation();
        boolean hitsTarget = target.getBoundingBox().inflate(0.45D).clip(start, beamEnd).isPresent();

        Vec3 direction = beamEnd.subtract(start).normalize();
        double beamLength = start.distanceTo(beamEnd);
        for (double step = 0.0D; step <= beamLength; step += 0.45D) {
            Vec3 point = start.add(direction.scale(step));
            server.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z,
                    2, 0.035D, 0.035D, 0.035D, 0.01D);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z,
                    1, 0.025D, 0.025D, 0.025D, 0.015D);
        }
        server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.8F, 1.6F);

        if (hitsTarget) {
            float damage = getBossPhase() == 3 ? 60.0F : getBossPhase() == 2 ? 45.0F : 30.0F;
            target.hurt(damageSources().mobAttack(this), damage);
            target.setSecondsOnFire(2);
        }
    }

    private void unleashShockwave() {
        if (!(level() instanceof ServerLevel server)) return;
        double radius = getBossPhase() == 3 ? 12.0D : 9.0D;
        float damage = getBossPhase() == 3 ? 75.0F : 50.0F;
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5D, getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5D, getZ(),
                90, 1.8D, 0.35D, 1.8D, 0.18D);
        server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.HOSTILE, 2.5F, 0.65F);
        for (net.minecraft.world.entity.LivingEntity victim : server.getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class, getBoundingBox().inflate(radius),
                this::isEligibleBossTarget)) {
            if (distanceToSqr(victim) > radius * radius) continue;
            victim.hurt(damageSources().mobAttack(this), damage);
            Vec3 push = victim.position().subtract(position()).normalize().scale(1.8D);
            victim.push(push.x, 0.9D, push.z);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        if (serverPlayer.getItemInHand(hand).is(ModItems.PORTAL_GUN.get())) {
            if (level() instanceof ServerLevel serverLevel) {
                PortalManager.setFromGun(serverLevel, blockPosition(), serverPlayer);
            }
            return InteractionResult.CONSUME;
        }

        serverPlayer.sendSystemMessage(Component.literal("§7Furkan Prime artık seninle konuşmuyor."));
        return InteractionResult.CONSUME;
    }

    public void disableByEmp(int ticks) {
        empDisabledTicks = Math.max(empDisabledTicks, ticks);
        setNoAi(true);
        setTarget(null);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
    }


    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        super.die(source);
        bossEvent.removeAllPlayers();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PortalTicks", portalTicks);
        tag.putBoolean("Attacked", attacked);
        tag.putInt("EMPDisabledTicks", empDisabledTicks);
        tag.putInt("SpecialAttackCooldown", specialAttackCooldown);
        tag.putInt("SpecialAttackCharge", specialAttackCharge);
        tag.putInt("LaserCooldown", laserCooldown);
        tag.putInt("PunchCooldown", punchCooldown);
        if (provokedPlayer != null) tag.putUUID("ProvokedPlayer", provokedPlayer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        portalTicks = tag.getInt("PortalTicks");
        attacked = tag.getBoolean("Attacked");
        empDisabledTicks = tag.getInt("EMPDisabledTicks");
        specialAttackCooldown = tag.getInt("SpecialAttackCooldown");
        specialAttackCharge = tag.getInt("SpecialAttackCharge");
        laserCooldown = tag.contains("LaserCooldown") ? tag.getInt("LaserCooldown") : 100;
        punchCooldown = tag.getInt("PunchCooldown");
        provokedPlayer = tag.hasUUID("ProvokedPlayer") ? tag.getUUID("ProvokedPlayer") : null;
        entityData.set(ATTACK_CHARGE, specialAttackCharge);
        if (empDisabledTicks > 0) setNoAi(true);
    }
}
