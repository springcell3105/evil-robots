package com.springcell.evilrobots.network;

import com.springcell.evilrobots.entity.EvilRobotEntity;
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
        CHANNEL.messageBuilder(ControlPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ControlPacket::encode).decoder(ControlPacket::decode)
                .consumerMainThread(ControlPacket::handle).add();
    }

    public static void send(float yaw, float pitch, float forward, float strafe,
                            boolean jump, boolean sneak, boolean attack) {
        CHANNEL.send(PacketDistributor.SERVER.noArg(),
                new ControlPacket(yaw, pitch, forward, strafe, jump, sneak, attack));
    }

    public static class ControlPacket {
        private final float yaw, pitch, forward, strafe;
        private final boolean jump, sneak, attack;

        public ControlPacket(float yaw, float pitch, float forward, float strafe,
                             boolean jump, boolean sneak, boolean attack) {
            this.yaw = yaw; this.pitch = pitch; this.forward = forward; this.strafe = strafe;
            this.jump = jump; this.sneak = sneak; this.attack = attack;
        }
        public void encode(FriendlyByteBuf buf) {
            buf.writeFloat(yaw); buf.writeFloat(pitch); buf.writeFloat(forward); buf.writeFloat(strafe);
            buf.writeBoolean(jump); buf.writeBoolean(sneak); buf.writeBoolean(attack);
        }
        public static ControlPacket decode(FriendlyByteBuf buf) {
            return new ControlPacket(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
        }
        public void handle(java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> contextSupplier) {
            net.minecraftforge.network.NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();
            if (player != null && player.isSpectator()
                    && (!player.getPersistentData().contains("evilrobots_last_control_packet_tick")
                        || player.getPersistentData().getInt("evilrobots_last_control_packet_tick") != player.tickCount)
                    && Float.isFinite(yaw) && Float.isFinite(pitch)
                    && Float.isFinite(forward) && Float.isFinite(strafe)
                    && Math.abs(yaw) <= 36000.0F && Math.abs(pitch) <= 36000.0F
                    && Math.abs(forward) <= 1.0F && Math.abs(strafe) <= 1.0F
                    && player.getCamera() != player) {
                player.getPersistentData().putInt("evilrobots_last_control_packet_tick", player.tickCount);
                if (player.getCamera() instanceof EvilRobotEntity robot && robot.hasMalfunctioned()) {
                    robot.remoteControl(player, yaw, pitch, forward, strafe, jump, sneak, attack);
                } else if (player.getCamera() instanceof ServerPlayer target && target != player
                        && target.isAlive() && target.level() == player.level()) {
                    float safeYaw = yaw % 360.0F;
                    float safePitch = Math.max(-90.0F, Math.min(90.0F, pitch));
                    target.setYRot(safeYaw);
                    target.setXRot(safePitch);
                    target.yRotO = safeYaw;
                    target.xRotO = safePitch;
                    net.minecraft.world.phys.Vec3 forwardVector = new net.minecraft.world.phys.Vec3(
                            -Math.sin(Math.toRadians(safeYaw)), 0.0D,
                            Math.cos(Math.toRadians(safeYaw))).normalize();
                    net.minecraft.world.phys.Vec3 rightVector = new net.minecraft.world.phys.Vec3(
                            forwardVector.z, 0.0D, -forwardVector.x);
                    net.minecraft.world.phys.Vec3 movement = forwardVector.scale(forward).add(rightVector.scale(strafe));
                    if (movement.lengthSqr() > 1.0D) movement = movement.normalize();
                    target.setShiftKeyDown(sneak);
                    if (jump && target.onGround()) {
                        target.setDeltaMovement(target.getDeltaMovement().x, 0.42D, target.getDeltaMovement().z);
                        target.hasImpulse = true;
                    }
                    target.move(net.minecraft.world.entity.MoverType.SELF,
                            new net.minecraft.world.phys.Vec3(movement.x * 0.22D, 0.0D, movement.z * 0.22D));
                    if (attack) {
                        net.minecraft.world.phys.Vec3 eye = target.getEyePosition();
                        net.minecraft.world.phys.Vec3 end = eye.add(look.scale(3.0D));
                        var hit = target.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                                        target.getBoundingBox().expandTowards(look.scale(3.0D)).inflate(0.6D),
                                        entity -> entity != target && entity != player && entity.isAlive())
                                .stream().filter(entity -> entity.getBoundingBox().clip(eye, end).isPresent())
                                .min((a, b) -> Double.compare(target.distanceToSqr(a), target.distanceToSqr(b)))
                                .orElse(null);
                        if (hit != null && target.getAttackStrengthScale(0.5F) >= 0.9F) {
                            target.attack(hit);
                            target.resetAttackStrengthTicker();
                        }
                    }
                }
            }
            context.setPacketHandled(true);
        }
    }
}