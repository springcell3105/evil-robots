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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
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
    private java.util.UUID provokedPlayer;
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(FurkanPrimeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ATTACK_CHARGE =
            SynchedEntityData.defineId(FurkanPrimeEntity.class, EntityDataSerializers.INT);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("Furkan Prime"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);

    public FurkanPrimeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1500.0D)
                .add(Attributes.ATTACK_DAMAGE, 28.0D)
                .add(Attributes.ARMOR, 40.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FLYING_SPEED, 0.55D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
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
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, false));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Furkan Prime only targets players who have attacked him.
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                player -> isEligibleBossTarget(player)));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!EvilRobotEntity.isHuntEnabled()) {
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            return;
        }

        updateBossPhase();
        if (provokedPlayer != null && getTarget() == null && level() instanceof ServerLevel server) {
            ServerPlayer provoked = server.getServer().getPlayerList().getPlayer(provokedPlayer);
            if (provoked != null && isEligibleBossPlayer(provoked)) setTarget(provoked);
        }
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
        if (specialAttackCharge > 0) {
            specialAttackCharge--;
            entityData.set(ATTACK_CHARGE, specialAttackCharge);
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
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

        if (getTarget() instanceof Player target && target.isAlive()
                && distanceToSqr(target) <= 13.0D * 13.0D && specialAttackCooldown == 0) {
            specialAttackCooldown = getBossPhase() == 3 ? 110 : 160;
            specialAttackCharge = getBossPhase() == 3 ? 18 : 26;
            entityData.set(ATTACK_CHARGE, specialAttackCharge);
            playSound(net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.55F);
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
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(next == 3 ? 0.46D : next == 2 ? 0.38D : 0.32D);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(next == 3 ? 38.0D : next == 2 ? 32.0D : 28.0D);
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
        boolean damaged = super.hurt(source, amount);
        if (damaged && !level().isClientSide) {
            net.minecraft.world.entity.Entity attacker = source.getEntity();
            if (attacker instanceof Player player && isEligibleBossPlayer(player)) {
                provokedPlayer = player.getUUID();
                if (EvilRobotEntity.isHuntEnabled()) {
                    setTarget(player);
                    setLastHurtByMob(player);
                }
            }
        }
        return damaged;
    }

    private boolean isEligibleBossPlayer(Player player) {
        var data = player.getPersistentData();
        return player.isAlive() && !player.isSpectator()
                && !data.getBoolean("evilrobots_possessed")
                && !data.getBoolean("evilrobots_player_form")
                && !data.getBoolean("evilrobots_safe_mode");
    }

    private boolean isEligibleBossTarget(net.minecraft.world.entity.LivingEntity entity) {
        if (!(entity instanceof Player player) || !isEligibleBossPlayer(player)) return false;
        return player.getUUID().equals(provokedPlayer);
    }

    private void unleashShockwave() {
        if (!(level() instanceof ServerLevel server)) return;
        double radius = getBossPhase() == 3 ? 8.0D : 6.0D;
        float damage = getBossPhase() == 3 ? 32.0F : 22.0F;
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5D, getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5D, getZ(),
                90, 1.8D, 0.35D, 1.8D, 0.18D);
        server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.HOSTILE, 2.5F, 0.65F);
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(radius),
                this::isEligibleBossTarget)) {
            if (distanceToSqr(player) > radius * radius) continue;
            player.hurt(damageSources().mobAttack(this), damage);
            Vec3 push = player.position().subtract(position()).normalize().scale(1.25D);
            player.push(push.x, 0.65D, push.z);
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
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            attacked = true;
            net.minecraft.world.entity.Entity attacker = source.getEntity();
            if (!(attacker instanceof Player)) attacker = source.getDirectEntity();
            if (attacker instanceof Player player && isEligibleBossPlayer(player)) {
                // The boss normally hunts rejected traitors, but retaliates against
                // any otherwise-eligible player who chooses to attack him first.
                provokedPlayer = player.getUUID();
                setTarget(player);
            }
        }
        return hurt;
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
        provokedPlayer = tag.hasUUID("ProvokedPlayer") ? tag.getUUID("ProvokedPlayer") : null;
        entityData.set(ATTACK_CHARGE, specialAttackCharge);
        if (empDisabledTicks > 0) setNoAi(true);
    }
}
