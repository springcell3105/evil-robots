package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;

public class EvilRobotEntity extends Monster {
    private static boolean huntEnabled;
    private static long nextRobotDialogueGameTime;
    private boolean activated;
    private boolean malfunctioned;
    private int signalJammedTicks;
    private int proximitySignalLossTicks;
    private boolean nadakhanFearActive;
    private int empDisabledTicks;
    private int flightTicks;
    private int flightCooldownTicks;
    private int fireballCooldown;
    private int bowCooldown;
    private int fishingRodCooldown;
    private int shieldCooldown;
    private int pearlCooldown;
    private int shieldUseTicks;
    private int shieldThreatTicks;
    private int terrainActionCooldown;
    private int bridgeBuildCooldown;
    private int blockedProgressTicks;
    private int navigationStuckTicks;
    private double lastProgressX, lastProgressY, lastProgressZ;
    private boolean progressPositionInitialized;
    private int robotDialogueCooldownTicks = -1;
    private boolean usingFlightNavigation;
    private boolean initialPositionStored;
    private double initialX, initialY, initialZ;
    private float initialYaw, initialPitch;
    private String initialDimension = "minecraft:overworld";

    public EvilRobotEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 25;
        // Robot variants are persistent world entities and must not despawn at a distance.
        setPersistenceRequired();
        setNoGravity(false);
    }

    public void storeInitialPosition() {
        if (level().isClientSide || initialPositionStored) return;
        initialX = getX(); initialY = getY(); initialZ = getZ();
        initialYaw = getYRot(); initialPitch = getXRot();
        initialDimension = level().dimension().location().toString();
        initialPositionStored = true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Keep placed/spawned robots in the world even when every player leaves the area.
        return false;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        // Explicitly allow the vanilla /kill command's generic-kill damage source.
        if (source.is(DamageTypes.GENERIC_KILL)) return super.hurt(source, amount);
        // Robots do not accidentally kill themselves through environmental damage
        // or their own projectiles/explosions. Player and other-entity attacks still work.
        if (attacker == null || attacker == this) return false;
        if (attacker instanceof net.minecraft.world.entity.projectile.Projectile projectile
                && projectile.getOwner() == this) return false;
        // Raise the shield only in response to an actual player attack (including
        // player-fired projectiles), never merely because a player is nearby.
        Entity playerAttacker = attacker;
        if (playerAttacker instanceof net.minecraft.world.entity.projectile.Projectile projectile) {
            playerAttacker = projectile.getOwner();
        }
        if (playerAttacker instanceof Player) shieldThreatTicks = 100;
        return super.hurt(source, amount);
    }

    @Override
    public void setTarget(net.minecraft.world.entity.LivingEntity target) {
        super.setTarget(target);
        if (target instanceof Player player) {
            getPersistentData().putUUID("evilrobots_tracked_target", player.getUUID());
            if (getPreferredPlayer().equalsIgnoreCase(player.getGameProfile().getName())) {
                getPersistentData().putUUID("evilrobots_assigned_target", player.getUUID());
            }
        } else {
            getPersistentData().remove("evilrobots_tracked_target");
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.ATTACK_DAMAGE, 30.0D)
                .add(Attributes.ARMOR, 24.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 16.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.MOVEMENT_SPEED, 0.85D)
                .add(Attributes.FLYING_SPEED, 1.8D)
                .add(Attributes.FOLLOW_RANGE, 1024.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 2.5D, false));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        tickVisualEffects();
        if (fireballCooldown > 0) fireballCooldown--;
        if (bowCooldown > 0) bowCooldown--;
        if (fishingRodCooldown > 0) fishingRodCooldown--;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldThreatTicks > 0) shieldThreatTicks--;
        if (pearlCooldown > 0) pearlCooldown--;
        if (shieldUseTicks > 0 && --shieldUseTicks == 0) stopUsingItem();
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
        if ("springcell4216".equals(getRobotId())) {
            boolean seesNadakhanMask = !level().getEntitiesOfClass(Player.class,
                    getBoundingBox().inflate(24.0D),
                    player -> player.isAlive() && !player.isSpectator()
                            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                                    .is(ModItems.NADAKHAN_MASK.get())).isEmpty();
            if (seesNadakhanMask) {
                if (!nadakhanFearActive) {
                    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.0D);
                    getAttribute(Attributes.ARMOR).setBaseValue(6.0D);
                    getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(3.0D);
                    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.18D);
                    getAttribute(Attributes.FLYING_SPEED).setBaseValue(0.30D);
                    nadakhanFearActive = true;
                }
                setTarget(null);
                setAggressive(false);
                setNoGravity(false);
                setFlightNavigation(false);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            } else if (nadakhanFearActive) {
                getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(18.0D);
                getAttribute(Attributes.ARMOR).setBaseValue(12.0D);
                getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(6.0D);
                getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.62D);
                getAttribute(Attributes.FLYING_SPEED).setBaseValue(1.35D);
                nadakhanFearActive = false;
            }
        }
        // Büyükkfc, göz bandı takan korsan oyuncuyu görünce korkudan donar.
        if ("buyukpopeyes".equals(getRobotId())) {
            boolean seesPirate = !level().getEntitiesOfClass(Player.class,
                    getBoundingBox().inflate(24.0D),
                    player -> player.isAlive() && !player.isSpectator()
                            && player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                                    .is(com.springcell.evilrobots.registry.ModItems.BLINDFOLD.get())).isEmpty();
            if (seesPirate) {
                setTarget(null);
                setAggressive(false);
                setNoGravity(false);
                setFlightNavigation(false);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                return;
            }
        }

        maintainCombatSystems();

        // Hunt kapalıyken hedef seçilmesini veya yarım kalmış saldırıların sürmesini engelle.
        if (!huntEnabled || !malfunctioned) {
            flightTicks = 0;
            setNoGravity(false);
            setFlightNavigation(false);
            setAggressive(false);
            if (getTarget() != null) setTarget(null);
            if (!getNavigation().isDone()) getNavigation().stop();
            return;
        }

        tickRobotDialogue();

        if (signalJammedTicks > 0) {
            flightTicks = 0;
            setNoGravity(false);
            setFlightNavigation(false);
            signalJammedTicks--;
            setAggressive(false);
            setTarget(null);
            getNavigation().stop();
            return;
        }
        // Nether yolculuğu gerekiyorsa robot önce malzeme toplar ve kendi portalını kurar.
        if (RobotNetherPortalAI.tick(this)) return;

        // Boyut değişimi event'i kaçarsa da mevcut hedefin peşini bırakma.
        if (getTarget() instanceof ServerPlayer crossDimensionTarget
                && crossDimensionTarget.serverLevel() != level()) {
            com.springcell.evilrobots.event.RobotDimensionFollow.follow(this, crossDimensionTarget);
            return;
        }

        if (terrainActionCooldown > 0) terrainActionCooldown--;
        if (bridgeBuildCooldown > 0) bridgeBuildCooldown--;

        // Re-issue the target destination after navigation switches and keep track of stalls.
        if (getTarget() instanceof Player movingTarget && isEligibleTarget(movingTarget)) {
            if (tickCount % 10 == 0) {
                double moved = progressPositionInitialized
                        ? Math.sqrt(distanceToSqr(lastProgressX, lastProgressY, lastProgressZ)) : 1.0D;
                double targetDistance = distanceTo(movingTarget);
                if (targetDistance > 4.0D && moved < 0.35D) {
                    navigationStuckTicks = Math.min(100, navigationStuckTicks + 10);
                    // Jump immediately when wedged against a ledge; if that fails,
                    // updateFlightMode switches to flight shortly afterwards.
                    if (navigationStuckTicks >= 10 && onGround()) {
                        getJumpControl().jump();
                        setDeltaMovement(getDeltaMovement().add(0.0D, 0.22D, 0.0D));
                    }
                    // If a route remains blocked, discard the stale path so the
                    // navigation system calculates a fresh route on the next update.
                    if (navigationStuckTicks >= 30) {
                        getNavigation().stop();
                        progressPositionInitialized = false;
                        navigationStuckTicks = 10;
                    }
                } else {
                    navigationStuckTicks = 0;
                }
                lastProgressX = getX();
                lastProgressY = getY();
                lastProgressZ = getZ();
                progressPositionInitialized = true;
                navigateIntelligently(movingTarget);
            }
            if (terrainActionCooldown == 0) {
                performTerrainActions(movingTarget);
            }
        } else {
            navigationStuckTicks = 0;
            progressPositionInitialized = false;
        }

        // Hedef taramasını saniyede bir yap; hedef geçerliyse her tick yeniden arama.
        if (tickCount % 2 != 0) {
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
        // Keep every active robot within 500 blocks of its online target.
        // Remote targets are handled by the existing cross-dimension transfer system.
        if (getTarget() instanceof ServerPlayer globalTarget && isEligibleTarget(globalTarget)) {
            if (globalTarget.serverLevel() != level()) {
                com.springcell.evilrobots.event.RobotDimensionFollow.follow(this, globalTarget);
                return;
            }
            if (distanceToSqr(globalTarget) > 500.0D * 500.0D) {
                // Reappear on a 50-block ring around the player, rather than
                // teleporting directly on top of them.
                double angle = random.nextDouble() * (Math.PI * 2.0D);
                double offsetX = Math.cos(angle) * 50.0D;
                double offsetZ = Math.sin(angle) * 50.0D;
                teleportTo(globalTarget.getX() + offsetX, globalTarget.getY() + 2.0D,
                        globalTarget.getZ() + offsetZ);
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                flightTicks = Math.max(flightTicks, 40);
                setNoGravity(true);
                setFlightNavigation(true);
            }
        }
        setAggressive(getTarget() instanceof Player target && isEligibleTarget(target));
        updateFlightMode();
        tryFireballAttack();
        useCombatItems();
    }

    private void setFlightNavigation(boolean flying) {
        if (usingFlightNavigation == flying) return;
        getNavigation().stop();
        if (flying) {
            moveControl = new FlyingMoveControl(this, 20, true);
            FlyingPathNavigation flyingNavigation = new FlyingPathNavigation(this, level());
            flyingNavigation.setCanFloat(true);
            navigation = flyingNavigation;
        } else {
            moveControl = new MoveControl(this);
            GroundPathNavigation groundNavigation = new GroundPathNavigation(this, level());
            groundNavigation.setCanFloat(true);
            navigation = groundNavigation;
        }
        usingFlightNavigation = flying;
    }

    /**
     * Predicts where a moving player will be and sends the robot toward an
     * intercept point instead of blindly following the player's last position.
     * Ground navigation remains responsible for finding a safe walkable route.
     */
    private void navigateIntelligently(Player target) {
        double distance = distanceTo(target);
        if (distance <= 3.2D) {
            getNavigation().stop();
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            return;
        }

        double speed = usingFlightNavigation ? 6.0D : 2.8D;
        double leadTicks = net.minecraft.util.Mth.clamp(distance / speed, 1.0D, 8.0D);
        Vec3 targetMotion = target.getDeltaMovement();
        double predictedX = target.getX() + targetMotion.x * leadTicks;
        double predictedZ = target.getZ() + targetMotion.z * leadTicks;

        // Do not aim at a guessed airborne Y coordinate while walking; the
        // ground pathfinder should route to the player's actual floor level.
        double predictedY = usingFlightNavigation
                ? target.getY() + targetMotion.y * Math.min(leadTicks, 4.0D)
                : target.getY();

        getNavigation().moveTo(predictedX, predictedY, predictedZ, speed);
        getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    // Kısa mesafede yürümeyi ve boşlukları blokla geçmeyi tercih et.
    // Uçuşu yalnızca uzun mesafe, belirgin yükseklik farkı veya önündeki yüksek engel için başlat.
    private void updateFlightMode() {
        if (flightCooldownTicks > 0) flightCooldownTicks--;

        // Uçuşun ilk önceliği düşme hasarını engellemektir.
        boolean fallingDangerously = !onGround()
                && getDeltaMovement().y < -0.35D
                && fallDistance >= 3.0F;
        if (fallingDangerously) {
            flightTicks = Math.max(flightTicks, 30);
            setNoGravity(true);
            setFlightNavigation(true);
            return;
        }

        Player target = getTarget() instanceof Player player && isEligibleTarget(player) ? player : null;
        if (target != null && target.level() == level()) {
            double horizontalDistance = Math.sqrt(Math.max(0.0D,
                    distanceToSqr(target) - Math.pow(target.getY() - getY(), 2.0D)));
            double verticalDifference = target.getY() - getY();

            // Oyuncu 100 blok veya daha fazla yukarıdaysa doğrudan uçarak yanına ulaş.
            boolean needsVerticalFlight = verticalDifference >= 100.0D;
            // Yatayda uzaktaki oyuncuya daha hızlı yetişmek için de uç.
            boolean needsSpeedFlight = horizontalDistance >= 32.0D;

            if (needsVerticalFlight || needsSpeedFlight) {
                flightTicks = 20;
                setNoGravity(true);
                setFlightNavigation(true);
                if (tickCount % 5 == 0) getNavigation().moveTo(target, 6.0D);
                return;
            }
        }

        // Uçuş ihtiyacı bittiğinde kısa süre içinde tekrar yürüyüşe dön.
        if (flightTicks > 0) flightTicks--;
        if (flightTicks > 0 && target == null) {
            setNoGravity(true);
            setFlightNavigation(true);
            return;
        }

        flightTicks = 0;
        setNoGravity(false);
        setFlightNavigation(false);
        if (target == null || tickCount % 5 != 0) return;

        // Normal takipte yürüyüş tercih edilir; uçuş yalnızca uzun yatay mesafede açılır.
        getNavigation().moveTo(target, 2.8D);
    }

    /**
     * Uses combat items only when their tactical conditions are worthwhile.
     * Long cooldowns are deliberately spent on clear opportunities, not randomly.
     */
    private void useCombatItems() {
        if (!(getTarget() instanceof Player target) || !isEligibleTarget(target)
                || !target.isAlive() || target.level() != level()) return;

        double distance = distanceTo(target);
        double vertical = target.getY() - getY();
        Vec3 toTarget = target.getEyePosition().subtract(getEyePosition());
        boolean clearShot = hasLineOfSight(target);

        // Tactical items are backups: robots normally close the gap and melee.
        // Ender pearls are an uncommon catch-up option for a very large gap.
        if (pearlCooldown == 0 && ((distance > 42.0D && distance < 64.0D)
                || (vertical > 24.0D && distance < 48.0D))
                && clearShot && onGround()) {
            ThrownEnderpearl pearl = new ThrownEnderpearl(level(), this);
            pearl.setPos(getX(), getY() + getBbHeight() * 0.65D, getZ());
            Vec3 aim = target.getEyePosition().add(target.getDeltaMovement().scale(6.0D))
                    .subtract(pearl.position());
            if (aim.lengthSqr() > 1.0E-4D) {
                pearl.shoot(aim.x, aim.y + Math.min(0.35D, aim.horizontalDistance() * 0.012D),
                        aim.z, 1.45F, 1.0F);
                if (level().addFreshEntity(pearl)) pearlCooldown = 6000;
            }
        }

        // Bow is a rare fallback at longer range, only if the player is retreating.
        if (bowCooldown == 0 && distance >= 18.0D && distance <= 30.0D
                && clearShot && target.getDeltaMovement().dot(toTarget.normalize()) > 0.12D) {
            Arrow arrow = new Arrow(level(), this);
            arrow.setPos(getX(), getY() + getBbHeight() * 0.72D, getZ());
            Vec3 aim = target.getEyePosition().add(target.getDeltaMovement().scale(5.0D))
                    .subtract(arrow.position());
            if (aim.lengthSqr() > 1.0E-4D) {
                arrow.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.035D,
                        aim.z, 2.4F, 1.0F);
                if (level().addFreshEntity(arrow)) bowCooldown = 2400;
            }
        }

        // Fishing rod is an occasional escape-prevention tool, not a main attack.
        // Only use it when a nearby player is clearly retreating.
        if (fishingRodCooldown == 0 && distance >= 9.0D && distance <= 13.0D
                && clearShot && target.getDeltaMovement().dot(toTarget.normalize()) > 0.18D) {
            FishingHook hook = EntityType.FISHING_BOBBER.create(level());
            if (hook != null) {
                hook.setOwner(this);
                hook.setPos(getX(), getY() + getBbHeight() * 0.68D, getZ());
                Vec3 aim = target.getEyePosition().subtract(hook.position());
                hook.shoot(aim.x, aim.y, aim.z, 1.8F, 2.0F);
                if (level().addFreshEntity(hook)) {
                    Vec3 pull = position().subtract(target.position()).normalize().scale(0.42D);
                    target.setDeltaMovement(target.getDeltaMovement().add(pull.x, 0.12D, pull.z));
                    target.hurtMarked = true;
                    fishingRodCooldown = 6000;
                }
            }
        }

        // Shield only after the robot has actually been hit by a player.
        // It never raises the shield just because a player is approaching.
        if (shieldCooldown == 0 && shieldThreatTicks > 0
                && distance <= 7.0D && target.hasLineOfSight(this) && !isUsingItem()) {
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            startUsingItem(InteractionHand.OFF_HAND);
            shieldThreatTicks = 0;
            shieldUseTicks = 40;
            shieldCooldown = 3600;
        }
    }

    private void tryFireballAttack() {
        if (!(getTarget() instanceof Player target) || !isEligibleTarget(target)
                || !target.isAlive() || fireballCooldown > 0) return;
        double distance = distanceToSqr(target);
        // Fireballs are an emergency tool for a genuinely blocked route, not the
        // robot's normal way to approach a player.
        if (distance < 7.0D * 7.0D || distance > 20.0D * 20.0D
                || hasLineOfSight(target) || blockedProgressTicks < 6) return;
        // Never fire steeply downward: explosive impacts at the robot's feet can
        // destroy its own support and trap it in a self-made pit.
        if (target.getY() < getY() - 1.0D) return;

        // Fire toward the target's upper body. The projectile collides with cover
        // and its small vanilla fireball explosion can break the obstructing blocks.
        Vec3 aim = target.getEyePosition().subtract(getX(), getY() + getBbHeight() * 0.72D, getZ());
        if (aim.lengthSqr() < 1.0E-4D) return;
        Vec3 direction = aim.normalize();
        net.minecraft.world.entity.projectile.LargeFireball fireball =
                new net.minecraft.world.entity.projectile.LargeFireball(
                        level(), this, direction.x, direction.y, direction.z, 1);
        fireball.setPos(getX() + direction.x * 0.9D,
                getY() + getBbHeight() * 0.72D + direction.y * 0.9D,
                getZ() + direction.z * 0.9D);
        if (level().addFreshEntity(fireball)) {
            // At most one emergency fireball every 30 seconds per robot.
            fireballCooldown = 600;
            blockedProgressTicks = 0;
            playSound(net.minecraft.sounds.SoundEvents.BLAZE_SHOOT, 1.0F,
                    0.75F + random.nextFloat() * 0.2F);
        }
    }

    /**
     * Upgrade robots that were already present in a world before balance changes,
     * and keep damaged active robots from slowly dying to incidental combat attrition.
     */
    private void maintainCombatSystems() {
        var maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null && maxHealth.getBaseValue() < 500.0D) {
            maxHealth.setBaseValue(500.0D);
            setHealth(500.0F);
        }
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null && attack.getBaseValue() < 30.0D) attack.setBaseValue(30.0D);
        var armor = getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getBaseValue() < 24.0D) armor.setBaseValue(24.0D);
        var toughness = getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null && toughness.getBaseValue() < 16.0D) toughness.setBaseValue(16.0D);
        var knockback = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockback != null && knockback.getBaseValue() < 0.9D) knockback.setBaseValue(0.9D);
        var movement = getAttribute(Attributes.MOVEMENT_SPEED);
        if (movement != null && movement.getBaseValue() < 0.85D) movement.setBaseValue(0.85D);
        var flying = getAttribute(Attributes.FLYING_SPEED);
        if (flying != null && flying.getBaseValue() < 2.8D) flying.setBaseValue(2.8D);
        var follow = getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null && follow.getBaseValue() < 1024.0D) follow.setBaseValue(1024.0D);

        // Active robots regenerate 2 HP each second during a hunt.
        if (malfunctioned && tickCount % 20 == 0 && getHealth() < getMaxHealth()) {
            heal(2.0F);
        }
    }

    private void tickRobotDialogue() {
        if (!(level() instanceof ServerLevel serverLevel)) return;

        // Run the one-time, server-wide scripted conversation before ordinary robot chatter.
        ServerLevel overworld = serverLevel.getServer().overworld();
        if (RobotConversationData.get(serverLevel).tick(overworld)) return;

        // Each robot has its own five-minute speaking interval.
        if (robotDialogueCooldownTicks < 0) {
            robotDialogueCooldownTicks = 1 + random.nextInt(6000);
            return;
        }
        if (robotDialogueCooldownTicks > 0) {
            robotDialogueCooldownTicks--;
            return;
        }

        long gameTime = serverLevel.getServer().overworld().getGameTime();
        if (gameTime < nextRobotDialogueGameTime) return;

        String[] lines = switch (getRobotId()) {
            case "furkan2460" -> new String[] {
                    "well,well,well",
                    "furkan yine sunucuuuu açmııııış,kaçıncı lan bu!"
            };
            case "buyukpopeyes" -> new String[] {
                    "ay",
                    "ben 3 dk 17 buçuk sn afk",
                    "prof. dr. cemil taştaşoğlu şehir hastanesi"
            };
            case "itsselo2" -> new String[] {
                    "ay",
                    "pvp gelin lan anca kaçarsınız >:D",
                    "benim adım selim menemen karapapatya"
            };
            case "springcell4216" -> new String[] {
                    "creeper patladı",
                    "bana smp kurallarını vermeyin zaten uymam",
                    "benim adım cemil savaş",
                    "Dr. Emmet Brown,şuanda yanlış zamandasınız."
            };
            default -> new String[0];
        };
        if (lines.length == 0) return;

        String line = lines[random.nextInt(lines.length)];
        serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.literal("<" + getRobotName() + "> " + line)
                        .withStyle(net.minecraft.ChatFormatting.RED), false);
        robotDialogueCooldownTicks = 6000;
        // A three-minute server-wide pause prevents another robot from speaking.
        nextRobotDialogueGameTime = gameTime + 3600L;
    }

    private void tickVisualEffects() {
        if (!(level() instanceof ServerLevel server) || !malfunctioned || tickCount % 3 != 0) return;
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                getX(), getY() + getBbHeight() * 0.55D, getZ(), 2, 0.32D, 0.42D, 0.32D, 0.015D);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                getX(), getY() + getBbHeight() * 0.5D, getZ(), 1, 0.22D, 0.28D, 0.22D, 0.005D);
        if (flightTicks > 0 || !onGround()) {
            // Flames trail from both hands and both feet while the robot is airborne.
            double side = 0.28D;
            double front = 0.12D;
            double handY = getY() + getBbHeight() * 0.66D;
            double footY = getY() + 0.12D;
            for (double sign : new double[]{-1.0D, 1.0D}) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                        getX() + side * sign, handY, getZ() + front, 2, 0.06D, 0.08D, 0.06D, 0.015D);
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
                        getX() + side * sign, footY, getZ(), 2, 0.06D, 0.08D, 0.06D, 0.015D);
            }
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
    }

    private Player findTarget() {
        // Yalnızca aynı boyuttaki oyuncuları tara; tüm sunucudaki oyuncu listesini dolaşma.
        String preferredName = getPreferredPlayer();
        if (!preferredName.isBlank() && level() instanceof ServerLevel serverLevel) {
            var playerList = serverLevel.getServer().getPlayerList();
            if (getPersistentData().hasUUID("evilrobots_assigned_target")) {
                ServerPlayer remembered = playerList.getPlayer(
                        getPersistentData().getUUID("evilrobots_assigned_target"));
                // Keep the assigned player as the first priority while online and alive.
                // If they are offline/dead, fall through and hunt another eligible online player
                // instead of standing idle; the assigned UUID is retained for their return.
                if (remembered != null && isEligibleTarget(remembered)) return remembered;
            }
            ServerPlayer globalPreferred = playerList.getPlayerByName(preferredName);
            if (globalPreferred != null) {
                getPersistentData().putUUID("evilrobots_assigned_target", globalPreferred.getUUID());
                return isEligibleTarget(globalPreferred) ? globalPreferred : null;
            }
        }
        Player preferred = null;
        Player nearest = null;
        Player remoteOnline = null;
        double nearestDistance = Double.MAX_VALUE;

        if (level() instanceof ServerLevel serverLevel) {
            // Search the complete server player list, including players in other dimensions.
            // A same-dimension player is preferred for direct pathfinding; otherwise the robot
            // keeps a remote target and the dimension-follow system transfers it.
            for (ServerPlayer candidate : serverLevel.getServer().getPlayerList().getPlayers()) {
                if (!isEligibleTarget(candidate)) continue;
                if (remoteOnline == null) remoteOnline = candidate;
                if (level() != candidate.level()) continue;
                double distance = distanceToSqr(candidate);
                if (!preferredName.isBlank() && preferredName.equalsIgnoreCase(candidate.getGameProfile().getName())) {
                    preferred = candidate;
                }
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = candidate;
                }
            }
        }
        // Assigned player always outranks opportunistic targets; if nobody is nearby in this
        // dimension, pursue an online player in another dimension instead of standing idle.
        if (preferred != null) return preferred;

        // Öncelikli hedef yoksa, yakında düşerek ölecek oyuncuya son darbeyi vurup kill almaya çalış.
        // itsselo2, kendi öncelikli hedefi yoksa diğer robotların almak üzere olduğu kill'leri çalmaya çalışır.
        if ("itsselo2".equals(getRobotId())) {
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
        if (fallingKillOpportunity != null) return fallingKillOpportunity;
        return nearest != null ? nearest : remoteOnline;
    }

    private void performTerrainActions(Player target) {
        if (!(level() instanceof ServerLevel serverLevel) || target.level() != level()) return;

        Vec3 toward = new Vec3(target.getX() - getX(), 0.0D, target.getZ() - getZ());
        if (toward.lengthSqr() < 0.01D) return;
        Vec3 direction = toward.normalize();
        double distance = Math.sqrt(distanceToSqr(target));

        // Mining is strictly a pursuit/recovery tool: only clear an actual obstruction
        // between the robot and its player target, or escape when navigation is stuck.
        // Never break blocks while the target is already visible and navigation is progressing.
        boolean needsToReachPlayer = !hasLineOfSight(target);
        boolean needsToEscape = navigationStuckTicks >= 10;
        if (needsToReachPlayer || needsToEscape) {
        // Break solid blocks across the robot's full body height, not just one foot-level point.
        AABB forwardSweep = getBoundingBox()
                .expandTowards(direction.scale(2.4D))
                .inflate(0.06D, 0.02D, 0.06D);
        // Only mine blocks in front of the robot's upper body. Never mine the
        // feet-level block or anything beneath it, so terrain clearing cannot dig
        // away the robot's own floor/support.
        int minY = net.minecraft.util.Mth.floor(getY()) + 1;
        int maxY = net.minecraft.util.Mth.floor(getY() + getBbHeight() - 0.1D);
        for (BlockPos pos : BlockPos.betweenClosed(
                net.minecraft.util.Mth.floor(forwardSweep.minX), minY,
                net.minecraft.util.Mth.floor(forwardSweep.minZ),
                net.minecraft.util.Mth.floor(forwardSweep.maxX), maxY,
                net.minecraft.util.Mth.floor(forwardSweep.maxZ))) {
            if (Vec3.atCenterOf(pos).subtract(position()).dot(direction) < 0.3D) continue;
            BlockState state = serverLevel.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(serverLevel, pos) < 0.0F
                    || serverLevel.getBlockEntity(pos) != null
                    || !state.getFluidState().isEmpty()
                    || state.getCollisionShape(serverLevel, pos).isEmpty()) continue;

            if (serverLevel.destroyBlock(pos, true, this)) {
                blockedProgressTicks = Math.min(20, blockedProgressTicks + 1);
                terrainActionCooldown = 6;
                return;
            }
        }

        } // End obstruction/stuck-only block breaking.

        // Build a short bridge only when there is a genuine gap and solid ground
        // is visible again a few blocks ahead. Repeat one block at a time to form a path.
        if (bridgeBuildCooldown == 0 && onGround() && target.onGround()
                && distance >= 3.0D && distance <= 32.0D
                && Math.abs(target.getY() - getY()) <= 3.0D) {
            for (int step = 1; step <= 4; step++) {
                // Entity Y is already the feet level. Sample the air block where
                // the robot would stand; the support block is directly underneath it.
                BlockPos foot = BlockPos.containing(getX() + direction.x * step,
                        getY() + 0.1D, getZ() + direction.z * step);
                BlockPos support = foot.below();
                BlockState footState = serverLevel.getBlockState(foot);
                BlockState supportState = serverLevel.getBlockState(support);
                if (!footState.isAir() || !supportState.isAir()) continue;

                boolean farSideSupported = false;
                for (int landing = step + 1; landing <= 10; landing++) {
                    BlockPos landingFoot = BlockPos.containing(getX() + direction.x * landing,
                            getY() + 0.1D, getZ() + direction.z * landing);
                    BlockPos landingSupport = landingFoot.below();
                    BlockState landingState = serverLevel.getBlockState(landingSupport);
                    if (!landingState.isAir()
                            && !landingState.getCollisionShape(serverLevel, landingSupport).isEmpty()) {
                        farSideSupported = true;
                        break;
                    }
                }
                if (!farSideSupported || !supportState.getFluidState().isEmpty()
                        || serverLevel.getBlockEntity(support) != null
                        || !serverLevel.getWorldBorder().isWithinBounds(support)
                        || getBoundingBox().intersects(new AABB(support))) continue;

                serverLevel.setBlock(support, Blocks.COBBLESTONE.defaultBlockState(), 3);
                bridgeBuildCooldown = 6;
                terrainActionCooldown = 2;
                navigationStuckTicks = Math.max(0, navigationStuckTicks - 5);
                return;
            }
        }

        terrainActionCooldown = 6;
        if (hasLineOfSight(target)) {
            blockedProgressTicks = Math.max(0, blockedProgressTicks - 1);
        } else {
            blockedProgressTicks = Math.min(20, blockedProgressTicks + 1);
        }
    }

    public boolean canFollowTarget(Player player) {
        if (!isEligibleTarget(player)) return false;
        var data = getPersistentData();
        return (data.hasUUID("evilrobots_tracked_target")
                    && player.getUUID().equals(data.getUUID("evilrobots_tracked_target")))
                || (data.hasUUID("evilrobots_assigned_target")
                    && player.getUUID().equals(data.getUUID("evilrobots_assigned_target")));
    }

    private boolean isEligibleTarget(Player player) {
        return player.isAlive() && !player.isSpectator()
                && (!"buyukpopeyes".equals(getRobotId())
                    || !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(ModItems.BLINDFOLD.get()))
                ;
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
    public static boolean isHuntEnabled() { return huntEnabled; }

    public String getRobotId() {
        EntityType<?> type = getType();
        if (type == com.springcell.evilrobots.registry.ModEntities.SPRINGCELL4216_ROBOT.get()) return "springcell4216";
        if (type == com.springcell.evilrobots.registry.ModEntities.FURKAN2460_ROBOT.get()) return "furkan2460";
        if (type == com.springcell.evilrobots.registry.ModEntities.ITSSELO2_ROBOT.get()) return "itsselo2";
        if (type == com.springcell.evilrobots.registry.ModEntities.BUYUKKFC_ROBOT.get()) return "buyukpopeyes";
        return "rogue_robot";
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("RobotActivated", activated);
        tag.putBoolean("RobotMalfunctioned", malfunctioned);
        tag.putInt("SignalJammedTicks", signalJammedTicks);
        tag.putInt("ProximitySignalLossTicks", proximitySignalLossTicks);
        tag.putInt("EMPDisabledTicks", empDisabledTicks);
        tag.putInt("FireballCooldown", fireballCooldown);
        tag.putInt("BowCooldown", bowCooldown);
        tag.putInt("FishingRodCooldown", fishingRodCooldown);
        tag.putInt("ShieldCooldown", shieldCooldown);
        tag.putInt("PearlCooldown", pearlCooldown);
        tag.putInt("RobotDialogueCooldownTicks", robotDialogueCooldownTicks);
        tag.putBoolean("InitialPositionStored", initialPositionStored);
        if (initialPositionStored) {
            tag.putDouble("InitialX", initialX); tag.putDouble("InitialY", initialY); tag.putDouble("InitialZ", initialZ);
            tag.putFloat("InitialYaw", initialYaw); tag.putFloat("InitialPitch", initialPitch);
            tag.putString("InitialDimension", initialDimension);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        activated = tag.getBoolean("RobotActivated");
        malfunctioned = tag.getBoolean("RobotMalfunctioned");
        signalJammedTicks = tag.getInt("SignalJammedTicks");
        proximitySignalLossTicks = tag.getInt("ProximitySignalLossTicks");
        empDisabledTicks = tag.getInt("EMPDisabledTicks");
        fireballCooldown = tag.getInt("FireballCooldown");
        bowCooldown = tag.getInt("BowCooldown");
        fishingRodCooldown = tag.getInt("FishingRodCooldown");
        shieldCooldown = tag.getInt("ShieldCooldown");
        pearlCooldown = tag.getInt("PearlCooldown");
        robotDialogueCooldownTicks = tag.getInt("RobotDialogueCooldownTicks");
        initialPositionStored = tag.getBoolean("InitialPositionStored");
        if (initialPositionStored) {
            initialX = tag.getDouble("InitialX"); initialY = tag.getDouble("InitialY"); initialZ = tag.getDouble("InitialZ");
            initialYaw = tag.getFloat("InitialYaw"); initialPitch = tag.getFloat("InitialPitch");
            initialDimension = tag.getString("InitialDimension");
        }
        // Robot AI stays dormant after loading until an administrator runs /start.
        if (!huntEnabled) {
            setTarget(null);
            setAggressive(false);
        }
        if (empDisabledTicks > 0) setNoAi(true);
    }

    public void beginHunt() {
        activated = true;
        malfunctioned = true;
        // Stagger the first shot so all robots do not fire at once.
        fireballCooldown = 400 + random.nextInt(401);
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
        setFlightNavigation(false);
        getNavigation().stop();
        if (initialPositionStored && level() instanceof ServerLevel currentLevel) {
            net.minecraft.resources.ResourceLocation dimensionId = net.minecraft.resources.ResourceLocation.tryParse(initialDimension);
            if (dimensionId != null) {
                var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimensionId);
                ServerLevel homeLevel = currentLevel.getServer().getLevel(key);
                if (homeLevel != null) {
                    if (homeLevel != currentLevel) {
                        teleportTo(homeLevel, initialX, initialY, initialZ, java.util.Set.of(), initialYaw, initialPitch);
                    } else {
                        teleportTo(initialX, initialY, initialZ);
                        setYRot(initialYaw); setXRot(initialPitch);
                    }
                }
            }
        }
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
        if (source.is(DamageTypes.GENERIC_KILL)) return false;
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
        return switch (getRobotId()) {
            case "springcell4216" -> "Springcell4216";
            case "furkan2460" -> "Furkan2460";
            case "itsselo2" -> "itsselo2";
            case "buyukpopeyes" -> "Büyükkfc";
            default -> "Rogue Robot";
        };
    }

    protected String getPreferredPlayer() {
        return switch (getRobotId()) {
            case "springcell4216" -> "springcell3105";
            case "furkan2460" -> "furkan1359";
            case "itsselo2" -> "itsselo1";
            case "buyukpopeyes" -> "minikkfc";
            default -> "";
        };
    }
}