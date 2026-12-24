package com.springcell.evilrobots.item;

import com.springcell.evilrobots.EvilRobots;
import com.springcell.evilrobots.RobotCommands;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Set;

public class PrimePortalItem extends Item {
    public PrimePortalItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.fail(stack);

        ResourceKey<Level> arenaKey = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(EvilRobots.MOD_ID, "prime_arena"));
        ServerLevel arena = serverPlayer.server.getLevel(arenaKey);
        if (arena == null) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§cPrime Arena boyutu yüklenemedi. Oyunu/sunucuyu yeniden başlatıp tekrar dene."));
            return InteractionResultHolder.fail(stack);
        }
        if (serverPlayer.serverLevel() == arena) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§eZaten Furkan Prime boyutundasın. Geri dönmek için Prime Dönüş İşaretçisi kullan."));
            return InteractionResultHolder.fail(stack);
        }

        CompoundTag tag = stack.getOrCreateTag();
        CompoundTag origin = new CompoundTag();
        origin.putString("dimension", serverPlayer.level().dimension().location().toString());
        origin.putDouble("x", serverPlayer.getX());
        origin.putDouble("y", serverPlayer.getY());
        origin.putDouble("z", serverPlayer.getZ());
        origin.putFloat("yaw", serverPlayer.getYRot());
        origin.putFloat("pitch", serverPlayer.getXRot());
        tag.put("PrimeArenaReturn", origin);

        RobotCommands.buildPrimeArena(arena);
        serverPlayer.teleportTo(arena, 0.5D, 66.0D, 0.5D, Set.of(), serverPlayer.getYRot(), 0.0F);
        serverPlayer.getCooldowns().addCooldown(this, 40);
        serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§5Furkan Prime boyutuna geçtin. Dönmek için Prime Dönüş İşaretçisi kullan."));
        return InteractionResultHolder.success(stack);
    }
}
