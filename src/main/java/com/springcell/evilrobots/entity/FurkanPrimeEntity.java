package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import com.springcell.evilrobots.portal.PortalManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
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
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount % 6 == 0 && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(),
                    8, 0.65D, 1.0D, 0.65D, 0.08D);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(),
                    3, 0.45D, 0.7D, 0.45D, 0.03D);
        }
        if (empDisabledTicks > 0) {
            empDisabledTicks--;
            setTarget(null);
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (empDisabledTicks == 0) setNoAi(false);
            return;
        }
        if (getLastHurtByMob() != null) attacked = true;
        if (!attacked && --portalTicks <= 0) {
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(),
                        90, 1.2D, 1.6D, 1.2D, 0.18D);
                server.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.0D, getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            discard();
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

        CompoundTag data = serverPlayer.getPersistentData();
        if (!data.getBoolean("evilrobots_furkanprime_gift")) {
            data.putBoolean("evilrobots_furkanprime_gift", true);
            data.putBoolean("evilrobots_traitor_active", true);
            data.putBoolean("evilrobots_traitor_accepted", false);
            data.putBoolean("evilrobots_traitor_declined", false);
            data.putInt("evilrobots_traitor_idle_ticks", 0);
            data.putInt("evilrobots_traitor_message_timer", 200);

            serverPlayer.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.ROBOT_CORE.get(), 1));
            serverPlayer.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.SPRINGCELL_HEAD.get(), 1));
            serverPlayer.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.FURKAN2460_HEAD.get(), 1));
            serverPlayer.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.ITSSELO2_HEAD.get(), 1));
            serverPlayer.getInventory().add(new net.minecraft.world.item.ItemStack(ModItems.BUYUKKFC_HEAD.get(), 1));

            serverPlayer.sendSystemMessage(Component.literal("§2Furkan Prime: Sana güveniyorum. Bu teknolojiyle gücünü kanıtla."));
            serverPlayer.sendSystemMessage(Component.literal("§cTeklifimi kabul etmek için /accept, reddetmek için /decline yaz."));
            serverPlayer.sendSystemMessage(Component.literal("§8Verdiği teknolojinin içine gizlice bir kontrol yazılımı yerleştirdi..."));

            if (level() instanceof ServerLevel server) {
                EvilRobotEntity.startHunt();
                for (EvilRobotEntity robot : server.getEntitiesOfClass(EvilRobotEntity.class,
                        getBoundingBox().inflate(256.0D))) {
                    robot.beginHunt();
                }
            }
            return InteractionResult.CONSUME;
        }

        serverPlayer.sendSystemMessage(Component.literal("§2Furkan Prime: Kararını verdin. Artık sonuçlarıyla yüzleş."));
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
        if (hurt && !level().isClientSide) attacked = true;
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PortalTicks", portalTicks);
        tag.putBoolean("Attacked", attacked);
        tag.putInt("EMPDisabledTicks", empDisabledTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        portalTicks = tag.getInt("PortalTicks");
        attacked = tag.getBoolean("Attacked");
        empDisabledTicks = tag.getInt("EMPDisabledTicks");
        if (empDisabledTicks > 0) setNoAi(true);
    }
}
