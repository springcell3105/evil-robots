package com.springcell.evilrobots.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side controls for a player whose body is being remotely possessed.
 * Kept separate from the EvilRobotEntity control path so robot movement stays untouched.
 */
final class PlayerRemoteControl {
    private static final String ATTACK_TICK_TAG = "evilrobots_player_remote_attack_tick";
    private static final double MOVE_SPEED = 0.12D;
    private static final double JUMP_SPEED = 0.42D;
    private static final double ATTACK_REACH = 3.5D;

    private PlayerRemoteControl() {}

    static void apply(ServerPlayer controller, ServerPlayer target,
                      float yaw, float pitch, float forward, float strafe,
                      boolean jump, boolean sneak, boolean attack) {
        if (!controller.isSpectator() || controller.getCamera() != target
                || target == controller || !target.isAlive()
                || target.isRemoved() || target.level() != controller.level()) {
            return;
        }
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)
                || !Float.isFinite(forward) || !Float.isFinite(strafe)) {
            return;
        }

        float safeYaw = yaw % 360.0F;
        float safePitch = Math.max(-90.0F, Math.min(90.0F, pitch));
        float safeForward = Math.max(-1.0F, Math.min(1.0F, forward));
        float safeStrafe = Math.max(-1.0F, Math.min(1.0F, strafe));

        target.setYRot(safeYaw);
        target.setXRot(safePitch);
        target.yRotO = safeYaw;
        target.xRotO = safePitch;
        target.setYHeadRot(safeYaw);
        target.yHeadRotO = safeYaw;
        target.setShiftKeyDown(sneak);

        // Match normal player movement: WASD stays on the horizontal plane;
        // jump is a separate vertical impulse and gravity remains vanilla.
        Vec3 flatForward = new Vec3(
                -Math.sin(Math.toRadians(safeYaw)), 0.0D,
                Math.cos(Math.toRadians(safeYaw))).normalize();
        Vec3 right = new Vec3(flatForward.z, 0.0D, -flatForward.x);
        Vec3 movement = flatForward.scale(safeForward).add(right.scale(safeStrafe));
        if (movement.lengthSqr() > 1.0D) movement = movement.normalize();

        if (jump && target.onGround()) {
            target.setDeltaMovement(target.getDeltaMovement().x, JUMP_SPEED, target.getDeltaMovement().z);
            target.hasImpulse = true;
        }

        target.move(MoverType.SELF,
                new Vec3(movement.x * MOVE_SPEED, 0.0D, movement.z * MOVE_SPEED));

        if (!attack) return;

        int currentTick = target.tickCount;
        if (target.getPersistentData().getInt(ATTACK_TICK_TAG) == currentTick) return;

        Vec3 look = target.getLookAngle();
        Vec3 eye = target.getEyePosition();
        Vec3 end = eye.add(look.scale(ATTACK_REACH));
        var hit = target.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        target.getBoundingBox().expandTowards(look.scale(ATTACK_REACH)).inflate(0.8D),
                        entity -> entity != target && entity != controller && entity.isAlive())
                .stream()
                .filter(entity -> entity.getBoundingBox().clip(eye, end).isPresent())
                .min((a, b) -> Double.compare(target.distanceToSqr(a), target.distanceToSqr(b)))
                .orElse(null);

        if (hit != null && target.getAttackStrengthScale(0.5F) >= 0.9F) {
            target.attack(hit);
            target.resetAttackStrengthTicker();
            target.getPersistentData().putInt(ATTACK_TICK_TAG, currentTick);
        }
    }
}
