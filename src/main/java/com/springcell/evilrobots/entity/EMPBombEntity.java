package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

public class EMPBombEntity extends ThrowableItemProjectile {
    public EMPBombEntity(EntityType<? extends EMPBombEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.EMP_BOMB.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            var area = getBoundingBox().inflate(8.0D);
            for (EvilRobotEntity robot : level().getEntitiesOfClass(EvilRobotEntity.class, area,
                    entity -> entity.isAlive() && entity.distanceToSqr(this) <= 64.0D)) {
                robot.disableByEmp(100);
            }
            for (FurkanPrimeEntity boss : level().getEntitiesOfClass(FurkanPrimeEntity.class, area,
                    entity -> entity.isAlive() && entity.distanceToSqr(this) <= 64.0D)) {
                boss.disableByEmp(40);
            }
            if (level() instanceof net.minecraft.server.level.ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(),
                        90, 3.0D, 2.0D, 3.0D, 0.12D);
                server.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER,
                    net.minecraft.sounds.SoundSource.HOSTILE, 0.45F, 1.8F);
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
