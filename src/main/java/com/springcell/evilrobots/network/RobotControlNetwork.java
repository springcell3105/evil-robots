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
                } else if (player.getCamera() instanceof ServerPlayer target && target != player) {
                    PlayerRemoteControl.apply(player, target, yaw, pitch, forward, strafe, jump, sneak, attack);
                }
            }
            context.setPacketHandled(true);
        }
    }
}