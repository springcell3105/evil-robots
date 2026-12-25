package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

public class PortalPearlEntity extends ThrowableProjectile implements ItemSupplier {
    public PortalPearlEntity(EntityType<? extends PortalPearlEntity> type, Level level) {
        super(type, level);
    }

    public PortalPearlEntity(Level level, LivingEntity owner) {
        super(com.springcell.evilrobots.registry.ModEntities.PORTAL_PEARL.get(), owner, level);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.PORTAL_GUN.get());
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server && getOwner() instanceof ServerPlayer player) {
            double x = result.getLocation().x;
            double y = result.getLocation().y;
            double z = result.getLocation().z;
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(), getZ(),
                    35, 0.45D, 0.55D, 0.45D, 0.08D);
            player.teleportTo(x, y, z);
            player.hurt(server.damageSources().fall(), 5.0F);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.8D, z,
                    45, 0.55D, 0.8D, 0.55D, 0.08D);
            server.sendParticles(ParticleTypes.WAX_ON, x, y + 0.8D, z,
                    24, 0.45D, 0.6D, 0.45D, 0.06D);
        }
        discard();
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
