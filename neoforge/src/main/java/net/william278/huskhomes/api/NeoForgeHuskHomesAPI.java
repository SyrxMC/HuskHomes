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

package net.william278.huskhomes.api;

import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.portal.TeleportTransition;
import net.william278.huskhomes.NeoForgeHuskHomes;
import net.william278.huskhomes.config.Server;
import net.william278.huskhomes.position.Location;
import net.william278.huskhomes.position.Position;
import net.william278.huskhomes.position.World;
import net.william278.huskhomes.user.NeoForgeUser;
import net.william278.huskhomes.user.OnlineUser;
import net.william278.huskhomes.user.User;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The HuskHomes API implementation for the NeoForge platform, providing methods to access ServerPlayerEntity data,
 * homes, warps and process teleports
 *
 * <p>Retrieve an instance of the API class via {@link #getInstance()}.
 *
 * @since 4.7
 */
@SuppressWarnings("unused")
public class NeoForgeHuskHomesAPI extends BaseHuskHomesAPI {

    /**
     * <b>(Internal use only)</b> - Constructor, instantiating the API.
     */
    @ApiStatus.Internal
    private NeoForgeHuskHomesAPI(@NotNull NeoForgeHuskHomes plugin) {
        super(plugin);
    }

    /**
     * Get an instance of the HuskHomes API.
     *
     * @return instance of the HuskHomes API
     * @throws NotRegisteredException if the API has not yet been registered.
     */
    @NotNull
    public static NeoForgeHuskHomesAPI getInstance() throws NotRegisteredException {
        return (NeoForgeHuskHomesAPI) BaseHuskHomesAPI.getInstance();
    }

    /**
     * <b>(Internal use only)</b> - Register the API for this platform.
     *
     * @param plugin the plugin instance
     */
    @ApiStatus.Internal
    public static void register(@NotNull NeoForgeHuskHomes plugin) {
        instance = new NeoForgeHuskHomesAPI(plugin);
    }

    /**
     * Returns an {@link OnlineUser} instance for the given NeoForge {@link ServerPlayer}.
     *
     * @param player the NeoForge ServerPlayer to get the {@link User} instance for
     * @return the {@link OnlineUser} instance for the given NeoForge {@link ServerPlayer}
     * @since 4.7
     */
    @NotNull
    public OnlineUser adaptUser(
            @NotNull ServerPlayer player
    ) {
        return ((NeoForgeHuskHomes) plugin).getOnlineUser(player);
    }

    /**
     * Returns the NeoForge {@link ServerPlayer} being represented by the given {@link OnlineUser}.
     *
     * @param user {@link OnlineUser} to get the NeoForge ServerPlayer from
     * @return the NeoForge {@link ServerPlayer} being represented by the given {@link OnlineUser}
     * @since 4.7
     */
    @NotNull
    public ServerPlayer getServerPlayerEntity(@NotNull OnlineUser user) {
        return ((NeoForgeUser) user).getPlayer();
    }

    /**
     * Returns the NeoForge {@link Location} being represented by the given {@link Position}.
     *
     * @param position the {@link Position} to get the NeoForge location from
     * @return the NeoForge {@link ServerLevel} being represented by the given {@link Position}
     * @since 4.7
     */
    @Nullable
    public ServerLevel getServerWorld(@NotNull World position) {
        return NeoForgeHuskHomes.Adapter.adapt(position, ((NeoForgeHuskHomes) plugin).getMinecraftServer());
    }

    /**
     * Returns the NeoForge {@link TeleportTransition} being represented by the given {@link Location}.
     *
     * @param location      the {@link Location} to get the {@link TeleportTransition} from
     * @param afterTeleport the {@link Consumer} to run after the teleport completes
     * @return the {@link TeleportTransition} being represented by the given {@link Location}
     * @since 4.7
     */
    @Nullable
    public TeleportTransition getTeleportTarget(@NotNull Location location, @NotNull Consumer<Entity> afterTeleport) {
        return NeoForgeHuskHomes.Adapter.adapt(location, ((NeoForgeHuskHomes) plugin).getMinecraftServer(), afterTeleport);
    }

    /**
     * Returns the NeoForge {@link TeleportTransition} being represented by the given {@link Location}.
     *
     * @param location the {@link Location} to get the {@link TeleportTransition} from
     * @return the {@link TeleportTransition} being represented by the given {@link Location}
     * @since 4.7
     */
    @Nullable
    public TeleportTransition getTeleportTarget(@NotNull Location location) {
        return getTeleportTarget(location, (entity) -> {
        });
    }

    /**
     * Returns a {@link Location} instance for the given NeoForge {@link Location} on the server.
     *
     * @return the {@link Location} instance for the given NeoForge {@link Location}
     * @since 4.7
     */
    @Nullable
    public Location adaptLocation(
            @NotNull Vec3 pos,
            @NotNull ServerLevel world,
            float yaw, float pitch
    ) {
        return NeoForgeHuskHomes.Adapter.adapt(pos, world, yaw, pitch);
    }

    /**
     * Returns a {@link Position} instance for the given NeoForge {@link Location} on the server.
     *
     * @param pos    the {@link Vec3} position to get the {@link Position} instance for
     * @param world  the world the position is on
     * @param yaw    the yaw of the position
     * @param pitch  the pitch of the position
     * @param server the {@link Server} the position is on
     * @return the {@link Position} instance for the given NeoForge {@link Location} on the given {@link Server}
     * @see Position#getServer() to get the server the position is on
     * @since 4.7
     */
    @NotNull
    public Position adaptPosition(
            @NotNull Vec3 pos,
            @NotNull ServerLevel world,
            float yaw, float pitch,
            @NotNull String server
    ) {
        return NeoForgeHuskHomes.Adapter.adapt(pos, world, yaw, pitch, server);
    }

    /**
     * Returns a {@link Position} instance for the given NeoForge {@link Location} on the server.
     *
     * @param pos   the {@link Vec3} position to get the {@link Position} instance for
     * @param world the world the position is on
     * @param yaw   the yaw of the position
     * @param pitch the pitch of the position
     * @return the {@link Position} instance for the given NeoForge {@link Location} on the given {@link Server}
     * @see Position#getServer() to get the server the position is on
     * @since 4.7
     */
    @NotNull
    public Position adaptPosition(
            @NotNull Vec3 pos,
            @NotNull ServerLevel world,
            float yaw, float pitch
    ) {
        return NeoForgeHuskHomes.Adapter.adapt(pos, world, yaw, pitch, getServer());
    }

}
