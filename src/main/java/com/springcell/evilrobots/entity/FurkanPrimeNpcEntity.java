package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.UUID;

public class FurkanPrimeNpcEntity extends Monster {
    private UUID storyPlayer;
    private int dialogueTick;
    private boolean giftsDelivered;

    public FurkanPrimeNpcEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        moveControl = new FlyingMoveControl(this, 20, true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FLYING_SPEED, 0.35D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public void setStoryPlayer(UUID playerId) {
        this.storyPlayer = playerId;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    private void sayNearby(ServerLevel server, String message) {
        Component line = Component.literal(message);
        for (ServerPlayer viewer : server.players()) {
            if (viewer.distanceToSqr(this) <= 48.0D * 48.0D) {
                viewer.sendSystemMessage(line);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel server) || storyPlayer == null) return;

        ServerPlayer player = server.getServer().getPlayerList().getPlayer(storyPlayer);
        if (player == null || !player.isAlive()) return;

        dialogueTick++;
        switch (dialogueTick) {
            case 1 -> sayNearby(server, "§2Furkan Prime: Furkan1359... sonunda seni buldum.");
            case 80 -> sayNearby(server, "§2Furkan Prime: Sana önemli bir teklifle geldim.");
            case 160 -> sayNearby(server, "§2Furkan Prime: Bu robot kafaları ve çekirdeği al. Sana büyük bir güç verebilirler.");
            case 240 -> sayNearby(server, "§2Furkan Prime: Bana katıl. Birlikte bu dünyanın kontrolünü ele geçirebiliriz.");
            case 320 -> sayNearby(server, "§bFurkan1359: Hayır. Senin teklifini kabul etmiyorum.");
            case 400 -> {
                sayNearby(server, "§2Furkan Prime: Reddedeceğini tahmin etmiştim... Yine de söz verdiğim hediyeler senin.");
                deliverGifts(server, player);
            }
            case 500 -> sayNearby(server, "§2Furkan Prime: Hoşça kal, Furkan1359. Bir gün tekrar karşılaşacağız.");
            case 580 -> leaveThroughPortal(server);
        }
    }

    private void deliverGifts(ServerLevel server, ServerPlayer player) {
        if (giftsDelivered) return;
        giftsDelivered = true;

        player.getInventory().add(new ItemStack(ModItems.ROBOT_CORE.get(), 1));
        player.getInventory().add(new ItemStack(ModItems.SPRINGCELL_HEAD.get(), 1));
        player.getInventory().add(new ItemStack(ModItems.FURKAN2460_HEAD.get(), 1));
        player.getInventory().add(new ItemStack(ModItems.ITSSELO2_HEAD.get(), 1));
        player.getInventory().add(new ItemStack(ModItems.BUYUKKFC_HEAD.get(), 1));

        CompoundTag data = player.getPersistentData();
        data.putBoolean("evilrobots_furkanprime_gift", true);
        data.putBoolean("evilrobots_traitor_active", true);
        data.putBoolean("evilrobots_traitor_accepted", false);
        data.putBoolean("evilrobots_traitor_declined", true);
        data.putBoolean("evilrobots_traitor_robot_override", false);
        data.putInt("evilrobots_traitor_idle_ticks", 0);
        data.putInt("evilrobots_traitor_message_timer", 200);

        com.springcell.evilrobots.entity.EvilRobotEntity.startHunt();
        // Furkan Prime starts the hunt for every loaded robot, including robots
        // currently loaded in another dimension or far from the NPC.
        for (ServerLevel loadedLevel : server.getServer().getAllLevels()) {
            for (net.minecraft.world.entity.Entity entity : loadedLevel.getEntities().getAll()) {
                if (entity instanceof com.springcell.evilrobots.entity.EvilRobotEntity robot) {
                    robot.beginHunt();
                }
            }
        }
    }

    private void leaveThroughPortal(ServerLevel server) {
        server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.0D, getZ(),
                100, 0.8D, 1.1D, 0.8D, 0.15D);
        server.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.0D, getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        server.playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.8F, 0.65F);
        discard();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.SUCCESS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (storyPlayer != null) tag.putUUID("StoryPlayer", storyPlayer);
        tag.putInt("DialogueTick", dialogueTick);
        tag.putBoolean("GiftsDelivered", giftsDelivered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("StoryPlayer")) storyPlayer = tag.getUUID("StoryPlayer");
        dialogueTick = tag.getInt("DialogueTick");
        giftsDelivered = tag.getBoolean("GiftsDelivered");
    }
}
