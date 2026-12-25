package com.springcell.evilrobots.entity;

import com.springcell.evilrobots.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
    private static final EntityDataAccessor<Integer> DIALOGUE_PROGRESS =
            SynchedEntityData.defineId(FurkanPrimeNpcEntity.class, EntityDataSerializers.INT);

    private UUID storyPlayer;
    private int dialogueTick;
    private boolean giftsDelivered;
    private int dialogueLinesSent;
    private BlockPos portalPosition;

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

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DIALOGUE_PROGRESS, 0);
    }

    public void setStoryPlayer(UUID playerId) {
        this.storyPlayer = playerId;
    }

    public boolean belongsToStory(UUID playerId) {
        return storyPlayer != null && storyPlayer.equals(playerId);
    }

    public int getDialogueTick() { return entityData.get(DIALOGUE_PROGRESS); }

    private String getStoryPlayerName(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    public void setPortalPosition(BlockPos position) {
        this.portalPosition = position == null ? blockPosition() : position.immutable();
    }

    private void showGreenPortal(ServerLevel server, BlockPos position) {
        double centerX = position.getX() + 0.5D;
        double centerY = position.getY() + 1.0D;
        double centerZ = position.getZ() + 0.5D;
        for (int i = 0; i < 20; i++) {
            double angle = Math.PI * 2.0D * i / 20.0D;
            double x = centerX + Math.cos(angle) * 0.72D;
            double y = centerY + Math.sin(angle) * 1.28D;
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, centerZ,
                    2, 0.04D, 0.06D, 0.04D, 0.01D);
            server.sendParticles(ParticleTypes.WAX_ON, x, y, centerZ,
                    1, 0.02D, 0.03D, 0.02D, 0.01D);
        }
        server.sendParticles(ParticleTypes.WARPED_SPORE, centerX, centerY, centerZ,
                10, 0.22D, 0.65D, 0.12D, 0.025D);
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

    private void sayNearbyOnce(ServerLevel server, String message, int lineBit) {
        if ((dialogueLinesSent & lineBit) != 0) return;
        dialogueLinesSent |= lineBit;
        sayNearby(server, message);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel server) || storyPlayer == null) return;

        ServerPlayer player = server.getServer().getPlayerList().getPlayer(storyPlayer);
        if (player == null || !player.isAlive()) { discard(); return; }
        if (com.springcell.evilrobots.TraitorSystem.hasDeclinedFurkanOffer(player)) {
            discard();
            return;
        }

        String storyName = getStoryPlayerName(player);
        if (dialogueTick == 239) {
            com.springcell.evilrobots.TraitorSystem.clearFurkanOffer(player);
        }
        dialogueTick++;
        if (dialogueTick == 1 || dialogueTick % 5 == 0) {
            entityData.set(DIALOGUE_PROGRESS, dialogueTick);
        }
        if (portalPosition == null) portalPosition = blockPosition();
        if (dialogueTick == 1 || dialogueTick % 10 == 0) showGreenPortal(server, portalPosition);
        switch (dialogueTick) {
            case 1 -> sayNearbyOnce(server, "§2Furkan Prime: " + storyName + "... sonunda seni buldum.", 1);
            case 80 -> sayNearbyOnce(server, "§2Furkan Prime: Sana önemli bir teklifle geldim.", 2);
            case 160 -> {
                sayNearbyOnce(server, "§2Furkan Prime: Bana katıl. Bu robot kafalarını ve çekirdeği senin için getirdim.", 4);
                sayNearbyOnce(server, "§eBu teklifi kabul edemezsin. Konuşmayı durdurmak için /declineprime yaz.", 8);
                com.springcell.evilrobots.TraitorSystem.beginFurkanOffer(player);
                swing(InteractionHand.MAIN_HAND);
            }
            case 240 -> {
                sayNearbyOnce(server, "§2Furkan Prime: Bu dünyada büyük şeyler olacak. Hazırlıklı ol.", 16);
                deliverGifts(server);
                swing(InteractionHand.MAIN_HAND);
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D,
                        player.getZ(), 28, 0.65D, 0.8D, 0.65D, 0.04D);
                server.sendParticles(ParticleTypes.WARPED_SPORE, player.getX(), player.getY() + 1.0D,
                        player.getZ(), 35, 0.8D, 0.9D, 0.8D, 0.03D);
                server.playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                        net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.8F);
            }
            case 400 -> {
                sayNearbyOnce(server, "§2Furkan Prime: Hediyelerim artık senin. Yakında her şey değişecek.", 32);
            }
            case 500 -> {
                sayNearbyOnce(server, "§2Furkan Prime: Hoşça kal, " + storyName + ". Bir gün tekrar karşılaşacağız.", 64);
                swing(InteractionHand.MAIN_HAND);
                server.sendParticles(ParticleTypes.WARPED_SPORE, getX(), getY() + 1.0D, getZ(),
                        24, 0.45D, 0.7D, 0.45D, 0.025D);
            }
            case 580 -> leaveThroughPortal(server);
        }
    }

    private void deliverGifts(ServerLevel server) {
        if (giftsDelivered) return;
        giftsDelivered = true;

        for (ServerPlayer recipient : server.getServer().getPlayerList().getPlayers()) {
            giveOrDrop(recipient, new ItemStack(ModItems.ROBOT_CORE.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.SPRINGCELL_HEAD.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.FURKAN2460_HEAD.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.ITSSELO2_HEAD.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.BUYUKKFC_HEAD.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.PORTAL_GUN.get(), 1));
            giveOrDrop(recipient, new ItemStack(ModItems.STATUS_TABLET.get(), 1));
            recipient.getPersistentData().putBoolean("evilrobots_furkanprime_gift", true);
            recipient.sendSystemMessage(Component.literal("§2Furkan Prime sana hediyelerini bıraktı!"));
        }

    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    private void leaveThroughPortal(ServerLevel server) {
        BlockPos exit = portalPosition == null ? blockPosition() : portalPosition;
        showGreenPortal(server, exit);
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, exit.getX() + 0.5D,
                exit.getY() + 1.0D, exit.getZ() + 0.5D, 100,
                0.8D, 1.1D, 0.8D, 0.15D);
        server.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 1.0D, getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
        server.playSound(null, exit, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT,
                net.minecraft.sounds.SoundSource.HOSTILE, 1.8F, 0.65F);
        discard();

        // The story NPC never starts the robot hunt. Only the admin /start command can do that.
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.SUCCESS;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (storyPlayer != null) tag.putUUID("StoryPlayer", storyPlayer);
        if (portalPosition != null) tag.putLong("PortalPosition", portalPosition.asLong());
        tag.putInt("DialogueTick", dialogueTick);
        tag.putBoolean("GiftsDelivered", giftsDelivered);
        tag.putInt("DialogueLinesSent", dialogueLinesSent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("StoryPlayer")) storyPlayer = tag.getUUID("StoryPlayer");
        if (tag.contains("PortalPosition")) portalPosition = BlockPos.of(tag.getLong("PortalPosition"));
        dialogueTick = tag.getInt("DialogueTick");
        entityData.set(DIALOGUE_PROGRESS, dialogueTick);
        giftsDelivered = tag.getBoolean("GiftsDelivered");
        dialogueLinesSent = tag.getInt("DialogueLinesSent");
    }
}
