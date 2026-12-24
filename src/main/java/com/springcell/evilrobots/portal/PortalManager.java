package com.springcell.evilrobots.portal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.springcell.evilrobots.EvilRobots;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class PortalManager {
    private static Endpoint first;
    private static Endpoint second;
    private static boolean nextFirst = true;
    private static final Map<UUID, Long> LAST_TELEPORT = new HashMap<>();

    private PortalManager() {}

    public static void setFromGun(ServerLevel level, BlockPos pos, net.minecraft.server.level.ServerPlayer player) {
        Endpoint endpoint = new Endpoint(level.dimension(), pos.immutable(), 3, 4);
        if (nextFirst || first == null || second != null && first == null) {
            first = endpoint;
            second = null;
            nextFirst = false;
            player.sendSystemMessage(Component.literal("§bİlk portal yerleştirildi. Şimdi çıkış portalını yerleştir."));
        } else {
            second = endpoint;
            nextFirst = true;
            player.sendSystemMessage(Component.literal("§aİki portal da hazır! Tüm entity'ler portallardan geçebilir."));
        }
    }

    private static void setEndpoint(boolean isFirst, ServerLevel level, BlockPos pos, int width, int height) {
        Endpoint endpoint = new Endpoint(level.dimension(), pos.immutable(), width, height);
        if (isFirst) first = endpoint; else second = endpoint;
        nextFirst = first == null || second != null;
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("portal")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("side", StringArgumentType.word())
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("y", IntegerArgumentType.integer())
                                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                                        .then(Commands.argument("width", IntegerArgumentType.integer(1, 32))
                                                                .then(Commands.argument("height", IntegerArgumentType.integer(1, 32))
                                                                        .executes(context -> {
                                                                            String side = StringArgumentType.getString(context, "side");
                                                                            if (!side.equals("a") && !side.equals("b")) {
                                                                                context.getSource().sendFailure(Component.literal("Kullanım: /portal set <a|b> <x> <y> <z> <genişlik> <yükseklik>"));
                                                                                return 0;
                                                                            }
                                                                            BlockPos pos = new BlockPos(
                                                                                    IntegerArgumentType.getInteger(context, "x"),
                                                                                    IntegerArgumentType.getInteger(context, "y"),
                                                                                    IntegerArgumentType.getInteger(context, "z"));
                                                                            setEndpoint(side.equals("a"), context.getSource().getLevel(), pos,
                                                                                    IntegerArgumentType.getInteger(context, "width"),
                                                                                    IntegerArgumentType.getInteger(context, "height"));
                                                                            context.getSource().sendSuccess(() -> Component.literal("§bPortal " + side.toUpperCase()
                                                                                    + " ayarlandı: " + pos.toShortString()), true);
                                                                            return 1;
                                                                        }))))))))
                .then(Commands.literal("clear").executes(context -> {
                    first = null;
                    second = null;
                    nextFirst = true;
                    context.getSource().sendSuccess(() -> Component.literal("§cPortallar kapatıldı."), true);
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || first == null || second == null) return;
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 10 == 0) {
            showPortal(server, first);
            showPortal(server, second);
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension() == first.dimension) teleportEntities(server, level, first, second);
            if (level.dimension() == second.dimension) teleportEntities(server, level, second, first);
        }
        if (LAST_TELEPORT.size() > 4096) {
            long cutoff = server.getTickCount() - 40L;
            LAST_TELEPORT.entrySet().removeIf(entry -> entry.getValue() < cutoff);
        }
    }

    private static void showPortal(MinecraftServer server, Endpoint endpoint) {
        ServerLevel level = server.getLevel(endpoint.dimension);
        if (level == null) return;
        double x = endpoint.pos.getX() + 0.5D;
        double y = endpoint.pos.getY() + 0.5D;
        double z = endpoint.pos.getZ() + 0.5D;
        for (int i = 0; i <= endpoint.height * 4; i++) {
            double yy = y - endpoint.height / 2.0D + i * 0.25D;
            level.sendParticles(ParticleTypes.PORTAL, x - endpoint.width / 2.0D, yy, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
            level.sendParticles(ParticleTypes.PORTAL, x + endpoint.width / 2.0D, yy, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
        }
        for (int i = 0; i <= endpoint.width * 4; i++) {
            double xx = x - endpoint.width / 2.0D + i * 0.25D;
            level.sendParticles(ParticleTypes.PORTAL, xx, y - endpoint.height / 2.0D, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
            level.sendParticles(ParticleTypes.PORTAL, xx, y + endpoint.height / 2.0D, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
        }
    }

    private static void teleportEntities(MinecraftServer server, ServerLevel source, Endpoint from, Endpoint to) {
        AABB area = new AABB(from.pos.getX() + 0.5D - from.width / 2.0D,
                from.pos.getY() + 0.5D - from.height / 2.0D,
                from.pos.getZ() - 0.8D,
                from.pos.getX() + 0.5D + from.width / 2.0D,
                from.pos.getY() + 0.5D + from.height / 2.0D,
                from.pos.getZ() + 1.8D);
        for (Entity entity : source.getEntitiesOfClass(Entity.class, area, e -> e.isAlive())) {
            long now = server.getTickCount();
            if (now - LAST_TELEPORT.getOrDefault(entity.getUUID(), -1000L) < 20L) continue;
            ServerLevel destination = server.getLevel(to.dimension);
            if (destination == null) continue;
            LAST_TELEPORT.put(entity.getUUID(), now);
            double x = to.pos.getX() + 0.5D;
            double y = to.pos.getY() + 0.5D;
            double z = to.pos.getZ() + 1.2D;
            if (source == destination) {
                entity.teleportTo(x, y, z);
            } else {
                Entity moved = entity.changeDimension(destination);
                if (moved != null) moved.teleportTo(x, y, z);
            }
            destination.sendParticles(ParticleTypes.PORTAL, x, y, z, 45, 0.7D, 1.0D, 0.7D, 0.12D);
        }
    }

    private record Endpoint(ResourceKey<Level> dimension, BlockPos pos, int width, int height) {}
}
