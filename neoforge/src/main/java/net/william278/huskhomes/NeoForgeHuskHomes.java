/*
 * This file is part of HuskHomes, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package net.william278.huskhomes;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeVersion;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.william278.desertwell.util.Version;
import net.william278.huskhomes.api.NeoForgeHuskHomesAPI;
import net.william278.huskhomes.command.Command;
import net.william278.huskhomes.command.NeoForgeCommand;
import net.william278.huskhomes.config.Locales;
import net.william278.huskhomes.config.Server;
import net.william278.huskhomes.config.Settings;
import net.william278.huskhomes.config.Spawn;
import net.william278.huskhomes.database.Database;
import net.william278.huskhomes.event.NeoForgeEventDispatcher;
import net.william278.huskhomes.hook.Hook;
import net.william278.huskhomes.hook.NeoForgeHookProvider;
import net.william278.huskhomes.listener.EventListener;
import net.william278.huskhomes.listener.NeoForgeEventListener;
import net.william278.huskhomes.manager.Manager;
import net.william278.huskhomes.network.Broker;
import net.william278.huskhomes.network.NeoForgePluginMessaging;
import net.william278.huskhomes.network.PluginMessageBroker;
import net.william278.huskhomes.position.Location;
import net.william278.huskhomes.position.Position;
import net.william278.huskhomes.position.World;
import net.william278.huskhomes.random.RandomTeleportEngine;
import net.william278.huskhomes.user.*;
import net.william278.huskhomes.util.NeoForgePermissions;
import net.william278.huskhomes.util.NeoForgeSavePositionProvider;
import net.william278.huskhomes.util.NeoForgeTask;
import net.william278.huskhomes.util.NeoForgeToilet;
import net.william278.huskhomes.util.UnsafeBlocks;
import net.william278.toilet.Toilet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Level;

@Getter
@Mod(value = NeoForgeHuskHomes.MOD_ID, dist = Dist.DEDICATED_SERVER)
public class NeoForgeHuskHomes implements HuskHomes, NeoForgeTask.Supplier, NeoForgeEventDispatcher,
        NeoForgeSavePositionProvider, NeoForgeUserProvider, NeoForgeHookProvider {

    public static final String MOD_ID = "huskhomes";
    public static final Logger LOGGER = LoggerFactory.getLogger("HuskHomes");

    private final ModContainer modContainer;
    private final Map<String, Boolean> permissions = Maps.newConcurrentMap();
    private final NeoForgePermissions permissionManager;

    private MinecraftServerAudiences audiences;
    private MinecraftServer minecraftServer;
    private Toilet toilet;

    private final Set<SavedUser> savedUsers = Sets.newHashSet();
    private final Set<UUID> currentlyOnWarmup = Sets.newConcurrentHashSet();
    private final Set<UUID> warmupDamagedUsers = Sets.newConcurrentHashSet();
    private final Map<UUID, OnlineUser> onlineUserMap = Maps.newConcurrentMap();
    private final Map<String, List<User>> globalUserList = Maps.newConcurrentMap();
    private final List<Command> commands = Lists.newArrayList();

    @Setter
    private Set<Hook> hooks = Sets.newHashSet();
    @Setter
    private Settings settings;
    @Setter
    private Locales locales;
    @Setter
    private Database database;
    @Setter
    private Manager manager;
    @Setter
    private EventListener eventListener;
    @Setter
    private RandomTeleportEngine randomTeleportEngine;
    @Setter
    private Spawn serverSpawn;
    @Setter
    private UnsafeBlocks unsafeBlocks;
    @Setter
    @Nullable
    private Broker broker;
    @Setter
    @Nullable
    private Server serverName;

    public NeoForgeHuskHomes(@NotNull IEventBus modEventBus, @NotNull ModContainer modContainer) {
        this.modContainer = modContainer;
        this.permissionManager = new NeoForgePermissions(this);

        // Plugin message payloads must be registered on the mod bus during mod construction
        NeoForgePluginMessaging.register(modEventBus);

        this.load();
        this.loadCommands();

        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, this::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, this::onServerStopping);
        permissionManager.register(NeoForge.EVENT_BUS);
    }

    private void onServerAboutToStart(@NotNull ServerAboutToStartEvent event) {
        this.minecraftServer = event.getServer();
        this.toilet = NeoForgeToilet.create(getDumpOptions(), minecraftServer);
        this.audiences = MinecraftServerAudiences.of(minecraftServer);
        this.enable();
    }

    private void onServerStopping(@NotNull ServerStoppingEvent event) {
        this.onDisable();
    }

    private void onDisable() {
        this.shutdown();
        if (audiences != null) {
            audiences.close();
            audiences = null;
        }
    }

    @Override
    public void loadAPI() {
        NeoForgeHuskHomesAPI.register(this);
    }

    @Override
    public void loadMetrics() {
        // No metrics on NeoForge
    }

    @Override
    public void disablePlugin() {
        if (minecraftServer != null) {
            onDisable();
        }
    }

    @Override
    @NotNull
    public ConsoleUser getConsole() {
        return new ConsoleUser(audiences.console());
    }

    @NotNull
    @Override
    public Audience getAudience(@NotNull UUID user) {
        return audiences.player(user);
    }

    @Override
    public void setWorldSpawn(@NotNull Position position) {
        final ServerLevel world = Adapter.adapt(position, minecraftServer);
        if (world == null) {
            return;
        }
        world.setRespawnData(LevelData.RespawnData.of(
                world.dimension(),
                BlockPos.containing(position.getX(), position.getY(), position.getZ()),
                position.getYaw(),
                0
        ));
    }

    @Override
    public Optional<Spawn> getServerSpawn() {
        return Optional.ofNullable(serverSpawn);
    }

    @Override
    @NotNull
    public String getServerName() {
        return serverName == null ? "server" : serverName.getName();
    }

    @Override
    @Nullable
    public InputStream getResource(@NotNull String name) {
        return NeoForgeHuskHomes.class.getClassLoader().getResourceAsStream(name);
    }

    @Override
    @NotNull
    public Path getConfigDirectory() {
        return FMLPaths.CONFIGDIR.get().resolve(MOD_ID);
    }

    @Override
    @NotNull
    public List<World> getWorlds() {
        final List<World> worlds = Lists.newArrayList();
        minecraftServer.getAllLevels().forEach(level -> worlds.add(Adapter.adapt(level)));
        return worlds;
    }

    @Override
    @NotNull
    public Version getPluginVersion() {
        return Version.fromString(modContainer.getModInfo().getVersion().toString(), "-");
    }

    @Override
    @NotNull
    public String getServerType() {
        return String.format("neoforge %s/%s", NeoForgeVersion.getVersion(), minecraftServer.getServerVersion());
    }

    @Override
    @NotNull
    public Version getMinecraftVersion() {
        return Version.fromString(minecraftServer.getServerVersion());
    }

    @Override
    public void registerCommands(@NotNull List<Command> toRegister) {
        commands.addAll(toRegister);
        final List<NeoForgeCommand> neoForgeCommands = toRegister.stream()
                .map(command -> new NeoForgeCommand(command, this))
                .toList();
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> neoForgeCommands
                .forEach(command -> command.register(event.getDispatcher())));
    }

    @Override
    @NotNull
    public EventListener createListener() {
        return new NeoForgeEventListener(this);
    }

    @Override
    public Optional<Broker> getBroker() {
        return Optional.ofNullable(broker);
    }

    @Override
    public void setupPluginMessagingChannels() {
        NeoForgePluginMessaging.setHandler((player, data) -> {
            if (broker instanceof PluginMessageBroker messenger
                && getSettings().getCrossServer().getBrokerType() == Broker.Type.PLUGIN_MESSAGE) {
                messenger.onReceive(PluginMessageBroker.BUNGEE_CHANNEL_ID, getOnlineUser(player), data);
            }
        });
    }

    @Override
    public void log(@NotNull Level level, @NotNull String message, @NotNull Throwable... exceptions) {
        LoggingEventBuilder logEvent = LOGGER.makeLoggingEventBuilder(
                switch (level.getName()) {
                    case "WARNING" -> org.slf4j.event.Level.WARN;
                    case "SEVERE" -> org.slf4j.event.Level.ERROR;
                    default -> org.slf4j.event.Level.INFO;
                }
        );
        if (exceptions.length >= 1) {
            logEvent = logEvent.setCause(exceptions[0]);
        }
        logEvent.log(message);
    }

    @Override
    public void closeDatabase() {
        if (database != null) {
            database.close();
        }
    }

    @Override
    public void closeBroker() {
        if (broker != null) {
            broker.close();
        }
    }

    @Override
    @NotNull
    public NeoForgeHuskHomes getPlugin() {
        return this;
    }

    public static class Adapter {

        @NotNull
        public static Location adapt(@NotNull Vec3 pos, @NotNull ServerLevel world, float yaw, float pitch) {
            return Position.at(
                    pos.get(Direction.Axis.X), pos.get(Direction.Axis.Y), pos.get(Direction.Axis.Z),
                    yaw, pitch,
                    adapt(world)
            );
        }

        @NotNull
        public static Position adapt(@NotNull Vec3 pos, @NotNull ServerLevel world, float yaw, float pitch,
                                     @NotNull String server) {
            return Position.at(adapt(pos, world, yaw, pitch), server);
        }

        @NotNull
        public static TeleportTransition adapt(@NotNull Location location, @NotNull MinecraftServer server,
                                               @NotNull Consumer<Entity> runAfterTeleport) {
            return new TeleportTransition(
                    Objects.requireNonNull(adapt(location.getWorld(), server)),
                    new Vec3(location.getX(), location.getY(), location.getZ()),
                    Vec3.ZERO,
                    location.getYaw(),
                    location.getPitch(),
                    runAfterTeleport::accept
            );
        }

        @Nullable
        public static ServerLevel adapt(@NotNull World world, @NotNull MinecraftServer server) {
            final Identifier identifier = Identifier.tryParse(world.getName());
            if (identifier == null) {
                return null;
            }
            return server.getLevel(ResourceKey.create(Registries.DIMENSION, identifier));
        }

        @Nullable
        public static ServerLevel adapt(@NotNull Position position, @NotNull MinecraftServer server) {
            return adapt(position.getWorld(), server);
        }

        @NotNull
        public static World adapt(@NotNull ServerLevel world) {
            final String name = world.dimension().identifier().toString().replace("minecraft:", "");
            return World.from(
                    name,
                    UUID.nameUUIDFromBytes(name.getBytes()),
                    World.Environment.match(name)
            );
        }

    }

}
