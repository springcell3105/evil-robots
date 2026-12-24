package com.springcell.evilrobots.item;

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

public class PrimeReturnBeaconItem extends Item {
    public PrimeReturnBeaconItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.fail(stack);

        ItemStack portal = findPortalItem(serverPlayer);
        if (portal.isEmpty() || !portal.hasTag() || !portal.getTag().contains("PrimeArenaReturn")) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cÖnce Prime Portal Anahtarı ile geldiğin yere bir dönüş noktası kaydetmelisin."));
            return InteractionResultHolder.fail(stack);
        }

        CompoundTag origin = portal.getTag().getCompound("PrimeArenaReturn");
        ResourceLocation dimensionId = ResourceLocation.tryParse(origin.getString("dimension"));
        if (dimensionId == null) return InteractionResultHolder.fail(stack);
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimensionId);
        ServerLevel destination = serverPlayer.server.getLevel(key);
        if (destination == null) {
            serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cKayıtlı dönüş boyutu bulunamadı."));
            return InteractionResultHolder.fail(stack);
        }

        serverPlayer.teleportTo(destination, origin.getDouble("x"), origin.getDouble("y"), origin.getDouble("z"),
                Set.of(), origin.getFloat("yaw"), origin.getFloat("pitch"));
        portal.getTag().remove("PrimeArenaReturn");
        serverPlayer.getCooldowns().addCooldown(this, 40);
        serverPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aÖnceki konumuna geri döndün."));
        return InteractionResultHolder.success(stack);
    }

    private static ItemStack findPortalItem(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof PrimePortalItem) return stack;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.getItem() instanceof PrimePortalItem) return stack;
        }
        return ItemStack.EMPTY;
    }
}
