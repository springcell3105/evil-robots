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
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import java.util.UUID;

public class CookieGuardEntity extends Monster {
    private UUID ownerId;
    private int attackCooldown;
    private int cookieBlastCooldown;

    public CookieGuardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 900.0D)
                .add(Attributes.ATTACK_DAMAGE, 40.0D)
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
        if (cookieBlastCooldown > 0) cookieBlastCooldown--;
        // The guard does not need to rescan nearby monsters every game tick.
        if (tickCount % 5 != 0) return;

        Player owner = ownerId == null ? null : level().getPlayerByUUID(ownerId);
        Monster target = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(32.0D),
                mob -> mob != this && mob.isAlive() && isEnemy(mob))
                .stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b)))
                .orElse(null);

        if (target != null) {
            getLookControl().setLookAt(target, 30.0F, 30.0F);

            // Reuse the Cookie Explosive's blast: detonate at the enemy and
            // instantly trigger primed TNT within 25 blocks of the blast.
            if (distanceToSqr(target) <= 32.0D * 32.0D && cookieBlastCooldown == 0) {
                detonateCookieBlast(target);
                cookieBlastCooldown = 100;
            }

            if (distanceToSqr(target) <= 3.6D * 3.6D) {
                getNavigation().stop();
                if (attackCooldown == 0) {
                    target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                    attackCooldown = 12;
                }
            } else if (distanceToSqr(target) > 8.0D * 8.0D) {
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

    private void detonateCookieBlast(Monster target) {
        BlockPos pos = target.blockPosition();
        for (PrimedTnt tnt : level().getEntitiesOfClass(PrimedTnt.class,
                new AABB(pos).inflate(25.0D))) {
            if (tnt.isAlive()) tnt.setFuse(0);
        }
        level().explode(this, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                1.5F, Level.ExplosionInteraction.TNT);
    }

    private boolean isEnemy(Monster mob) {
        if (mob instanceof EvilRobotEntity robot) {
            return robot.isAlive();
        }
        // Only the actual boss is hostile; Furkan Prime's NPC is a separate entity.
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
        tag.putInt("CookieGuardBlastCooldown", cookieBlastCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ownerId = tag.hasUUID("CookieGuardOwner") ? tag.getUUID("CookieGuardOwner") : null;
        attackCooldown = tag.getInt("CookieGuardAttackCooldown");
        cookieBlastCooldown = tag.getInt("CookieGuardBlastCooldown");
    }
}
