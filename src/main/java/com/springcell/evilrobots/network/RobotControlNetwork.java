package com.springcell.evilrobots.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class RobotControlNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("evilrobots", "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private RobotControlNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(LaserPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(LaserPacket::encode).decoder(LaserPacket::decode)
                .consumerMainThread(LaserPacket::handle).add();
    }

    public static void sendLaser() {
        CHANNEL.send(PacketDistributor.SERVER.noArg(), new LaserPacket());
    }

    public static class LaserPacket {
        public void encode(FriendlyByteBuf buf) {}

        public static LaserPacket decode(FriendlyByteBuf buf) {
            return new LaserPacket();
        }

        public void handle(java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> contextSupplier) {
            net.minecraftforge.network.NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && player.getPersistentData().getBoolean("evilrobots_possessed")
                    && player.getTeam() != null && player.getTeam().getName().equals("er_springcell4216")) {
                long now = player.level().getGameTime();
                long last = player.getPersistentData().getLong("evilrobots_last_laser");
                if (last == 0L || now - last >= 25L) {
                    player.getPersistentData().putLong("evilrobots_last_laser", now);
                    net.minecraft.world.phys.Vec3 start = player.getEyePosition();
                    net.minecraft.world.phys.Vec3 end = start.add(player.getLookAngle().scale(32.0D));
                    net.minecraft.world.level.ClipContext clip = new net.minecraft.world.level.ClipContext(
                            start, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, player);
                    net.minecraft.world.phys.BlockHitResult blockHit = player.level().clip(clip);
                    net.minecraft.world.phys.Vec3 hitEnd = blockHit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                            ? end : blockHit.getLocation();
                    net.minecraft.world.phys.EntityHitResult entityHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                            player.level(), player, start, hitEnd,
                            player.getBoundingBox().expandTowards(player.getLookAngle().scale(32.0D)).inflate(1.0D),
                            entity -> entity instanceof net.minecraft.world.entity.LivingEntity && entity != player);
                    if (entityHit != null && entityHit.getEntity() instanceof net.minecraft.world.entity.LivingEntity target) {
                        target.hurt(player.damageSources().playerAttack(player), 18.0F);
                        target.setSecondsOnFire(2);
                    }
                    net.minecraft.world.phys.Vec3 particleEnd = entityHit == null ? hitEnd : entityHit.getLocation();
                    for (int i = 0; i < 12; i++) {
                        net.minecraft.world.phys.Vec3 point = start.lerp(particleEnd, i / 12.0D);
                        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                                    point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                        }
                    }
                }
            }
            context.setPacketHandled(true);
        }
    }
}
