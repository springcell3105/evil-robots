package com.springcell.evilrobots.portal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.springcell.evilrobots.EvilRobots;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;


@Mod.EventBusSubscriber(modid = EvilRobots.MOD_ID)
public final class PortalManager {
    private static final DustParticleOptions GREEN_PORTAL = new DustParticleOptions(new Vector3f(0.05F, 1.0F, 0.12F), 1.35F);
    private static final String DATA_NAME = "evilrobots_portals";

    private PortalManager() {}

    public static void setFromGun(ServerLevel level, BlockPos pos, net.minecraft.server.level.ServerPlayer player) {
        PortalData data = getData(level);
        Endpoint endpoint = new Endpoint(level.dimension(), pos.immutable(), 3, 4);
        if (data.nextFirst || data.first == null) {
            data.first = endpoint;
            data.second = null;
            data.nextFirst = false;
            data.setDirty();
            player.sendSystemMessage(Component.literal("§bİlk portal yerleştirildi. Şimdi çıkış portalını yerleştir."));
        } else {
            data.second = endpoint;
            data.nextFirst = true;
            data.setDirty();
            player.sendSystemMessage(Component.literal("§aİki portal da hazır! Tüm entity'ler portallardan geçebilir."));
        }
    }

    private static PortalData getData(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(PortalData::load, PortalData::new, DATA_NAME);
    }

    private static void setEndpoint(boolean isFirst, ServerLevel level, BlockPos pos, int width, int height) {
        PortalData data = getData(level);
        Endpoint endpoint = new Endpoint(level.dimension(), pos.immutable(), width, height);
        if (isFirst) data.first = endpoint; else data.second = endpoint;
        data.nextFirst = data.first == null || data.second != null;
        data.setDirty();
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
                    PortalData data = getData(context.getSource().getLevel());
                    data.first = null;
                    data.second = null;
                    data.nextFirst = true;
                    data.setDirty();
                    context.getSource().sendSuccess(() -> Component.literal("§cPortallar kapatıldı."), true);
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        PortalData data = getData(server.overworld());
        Endpoint first = data.first;
        Endpoint second = data.second;
        if (first == null || second == null) return;
        if (server.getTickCount() % 10 == 0) {
            showPortal(server, first);
            showPortal(server, second);
        }
        // Portal entity collision checks run four times per second instead of every tick.
        if (server.getTickCount() % 5 != 0) return;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().equals(first.dimension)) teleportEntities(server, level, first, second);
            if (level.dimension().equals(second.dimension)) teleportEntities(server, level, second, first);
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
            level.sendParticles(GREEN_PORTAL, x - endpoint.width / 2.0D, yy, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
            level.sendParticles(GREEN_PORTAL, x + endpoint.width / 2.0D, yy, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
        }
        for (int i = 0; i <= endpoint.width * 4; i++) {
            double xx = x - endpoint.width / 2.0D + i * 0.25D;
            level.sendParticles(GREEN_PORTAL, xx, y - endpoint.height / 2.0D, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
            level.sendParticles(GREEN_PORTAL, xx, y + endpoint.height / 2.0D, z, 2, 0.05D, 0.05D, 0.05D, 0.02D);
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
            // Store the cooldown on the entity itself so it survives server restarts.
            // Overworld game time is persisted and shared as the server-wide clock.
            long now = server.overworld().getGameTime();
            CompoundTag entityData = entity.getPersistentData();
            if (entityData.getLong("evilrobots_portal_cooldown_until") > now) continue;
            ServerLevel destination = server.getLevel(to.dimension);
            if (destination == null) continue;
            entityData.putLong("evilrobots_portal_cooldown_until", now + 20L);
            double x = to.pos.getX() + 0.5D;
            double y = to.pos.getY() + 0.5D;
            double z = to.pos.getZ() + 1.2D;
            if (source == destination) {
                entity.teleportTo(x, y, z);
            } else {
                // Custom dimensions may not have a vanilla portal exit. Supply an explicit
                // destination so Entity.changeDimension never has to search for one.
                double safeY = Math.max(destination.getMinBuildHeight() + 2.0D,
                        Math.min(y, destination.getMaxBuildHeight() - entity.getBbHeight() - 2.0D));
                Entity moved = entity.changeDimension(destination, new net.minecraftforge.common.util.ITeleporter() {
                    @Override
                    public net.minecraft.world.level.portal.PortalInfo getPortalInfo(
                            Entity travelling, ServerLevel destinationLevel,
                            java.util.function.Function<ServerLevel, net.minecraft.world.level.portal.PortalInfo> defaultPortalInfo) {
                        return new net.minecraft.world.level.portal.PortalInfo(
                                new net.minecraft.world.phys.Vec3(x, safeY, z),
                                net.minecraft.world.phys.Vec3.ZERO, travelling.getYRot(), travelling.getXRot());
                    }
                });
                if (moved == null) continue;
            }
            destination.sendParticles(ParticleTypes.PORTAL, x, y, z, 45, 0.7D, 1.0D, 0.7D, 0.12D);
        }
    }

    private static final class PortalData extends SavedData {
        private Endpoint first;
        private Endpoint second;
        private boolean nextFirst = true;

        private static PortalData load(CompoundTag tag) {
            PortalData data = new PortalData();
            data.first = readEndpoint(tag, "First");
            data.second = readEndpoint(tag, "Second");
            data.nextFirst = tag.contains("NextFirst", Tag.TAG_BYTE)
                    ? tag.getBoolean("NextFirst") : data.first == null || data.second != null;
            return data;
        }

        private static Endpoint readEndpoint(CompoundTag root, String key) {
            if (!root.contains(key, Tag.TAG_COMPOUND)) return null;
            CompoundTag tag = root.getCompound(key);
            ResourceLocation location = ResourceLocation.tryParse(tag.getString("Dimension"));
            if (location == null) return null;
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, location);
            BlockPos pos = BlockPos.of(tag.getLong("Pos"));
            int width = Math.max(1, Math.min(32, tag.getInt("Width")));
            int height = Math.max(1, Math.min(32, tag.getInt("Height")));
            return new Endpoint(dimension, pos, width, height);
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            writeEndpoint(tag, "First", first);
            writeEndpoint(tag, "Second", second);
            tag.putBoolean("NextFirst", nextFirst);
            return tag;
        }

        private static void writeEndpoint(CompoundTag root, String key, Endpoint endpoint) {
            if (endpoint == null) {
                root.remove(key);
                return;
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("Dimension", endpoint.dimension.location().toString());
            tag.putLong("Pos", endpoint.pos.asLong());
            tag.putInt("Width", endpoint.width);
            tag.putInt("Height", endpoint.height);
            root.put(key, tag);
        }
    }

    private record Endpoint(ResourceKey<Level> dimension, BlockPos pos, int width, int height) {}
}
