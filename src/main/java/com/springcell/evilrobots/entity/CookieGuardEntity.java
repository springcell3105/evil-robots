package com.springcell.evilrobots.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.UUID;

public class CookieGuardEntity extends Monster {
    private UUID ownerId;
    private int attackCooldown;

    public CookieGuardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900.0D)
                .add(Attributes.ATTACK_DAMAGE, 100.0D)
                .add(Attributes.ARMOR, 60.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 30.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.FLYING_SPEED, 0.68D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    public void setOwner(Player owner) { ownerId = owner.getUUID(); }
    public UUID getOwnerId() { return ownerId; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (attackCooldown > 0) attackCooldown--;
        // The guard does not need to rescan nearby monsters every game tick.
        if (tickCount % 5 != 0) return;

        Player owner = ownerId == null ? null : level().getPlayerByUUID(ownerId);
        Monster target = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(25.0D),
                mob -> mob != this && mob.isAlive() && isEnemy(mob))
                .stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b)))
                .orElse(null);

        if (target != null) {
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (distanceToSqr(target) <= 3.6D * 3.6D) {
                getNavigation().stop();
                if (attackCooldown == 0) {
                    target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                    attackCooldown = 12;
                }
            } else {
                getNavigation().moveTo(target, 1.8D);
            }
            return;
        }

        if (owner != null && owner.isAlive()) {
            if (distanceToSqr(owner) > 5.0D * 5.0D) getNavigation().moveTo(owner, 1.25D);
            else getNavigation().stop();
        } else {
            getNavigation().stop();
        }
    }

    private boolean isEnemy(Monster mob) {
        if (mob instanceof EvilRobotEntity robot) {
            return robot.isAlive() && robot.isActivated() && robot.hasMalfunctioned();
        }
        // Use the entity type, not its optional custom name, to recognize the boss.
        return mob instanceof FurkanPrimeEntity;
    }

    @Override
    public boolean canAttack(net.minecraft.world.entity.LivingEntity target) {
        return target instanceof Monster monster && isEnemy(monster);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("CookieGuardOwner", ownerId);
        tag.putInt("CookieGuardAttackCooldown", attackCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ownerId = tag.hasUUID("CookieGuardOwner") ? tag.getUUID("CookieGuardOwner") : null;
        attackCooldown = tag.getInt("CookieGuardAttackCooldown");
    }
}
