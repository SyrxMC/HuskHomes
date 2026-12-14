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

package net.william278.huskhomes.user;

import net.kyori.adventure.audience.Audience;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.william278.huskhomes.NeoForgeHuskHomes;
import net.william278.huskhomes.network.NeoForgePluginMessaging;
import net.william278.huskhomes.position.Location;
import net.william278.huskhomes.position.Position;
import net.william278.huskhomes.position.World;
import net.william278.huskhomes.teleport.TeleportationException;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class NeoForgeUser extends OnlineUser {

    private final String invulnerableTag = plugin.getKey("invulnerable").asString();
    private final ServerPlayer player;

    private NeoForgeUser(@NotNull ServerPlayer player, @NotNull NeoForgeHuskHomes plugin) {
        super(player.getUUID(), player.getGameProfile().name(), plugin);
        this.player = player;
    }

    @NotNull
    @ApiStatus.Internal
    public static NeoForgeUser adapt(@NotNull ServerPlayer player, @NotNull NeoForgeHuskHomes plugin) {
        return new NeoForgeUser(player, plugin);
    }

    @Override
    public Position getPosition() {
        return NeoForgeHuskHomes.Adapter.adapt(
                player.position(),
                player.level(),
                player.getYRot(), player.getXRot(),
                plugin.getServerName()
        );
    }

    @Override
    public Optional<Position> getBedSpawnPosition() {
        final ServerPlayer.RespawnConfig respawnConfig = player.getRespawnConfig();
        if (respawnConfig == null) {
            return Optional.empty();
        }

        final BlockPos spawn = respawnConfig.respawnData().pos();
        final float angle = respawnConfig.respawnData().yaw();
        final ResourceKey<net.minecraft.world.level.Level> world = respawnConfig.respawnData().dimension();
        if (spawn == null || world == null) {
            return Optional.empty();
        }

        return Optional.of(Position.at(
                spawn.getX(), spawn.getY(), spawn.getZ(),
                angle, 0,
                World.from(
                        world.identifier().toString(),
                        UUID.nameUUIDFromBytes(world.identifier().toString().getBytes())
                ),
                plugin.getServerName()
        ));
    }

    @Override
    public double getHealth() {
        return player.getHealth();
    }

    @Override
    public boolean isPermissionSet(@NotNull String permission) {
        return neoForge().getPermissionManager().isPermissionSet(player, permission);
    }

    @Override
    public boolean hasPermission(@NotNull String node) {
        return neoForge().getPermissionManager().hasPermission(player, node);
    }

    @Override
    @NotNull
    public Map<String, Boolean> getPermissions() {
        return neoForge().getPermissions().entrySet().stream()
                .filter(entry -> hasPermission(entry.getKey()))
                .collect(HashMap::new, (map, entry) -> map.put(entry.getKey(), entry.getValue()), HashMap::putAll);
    }

    @Override
    @NotNull
    protected List<Integer> getNumericalPermissions(@NotNull String nodePrefix) {
        final List<Integer> permissions = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            if (hasPermission(nodePrefix + i)) {
                permissions.add(i);
            }
        }
        return permissions.stream().sorted(Collections.reverseOrder()).toList();
    }

    @Override
    @NotNull
    public Audience getAudience() {
        return neoForge().getAudience(player.getUUID());
    }

    @Override
    public CompletableFuture<Void> dismount() {
        final CompletableFuture<Void> future = new CompletableFuture<>();
        plugin.runSync(() -> {
            player.stopRiding();
            player.getPassengers().forEach(Entity::stopRiding);
            future.complete(null);
        }, this);
        return future;
    }

    @Override
    public void teleportLocally(@NotNull Location location, boolean async) throws TeleportationException {
        final MinecraftServer server = player.level().getServer();
        if (server == null) {
            throw new TeleportationException(TeleportationException.Type.ILLEGAL_TARGET_COORDINATES, plugin);
        }
        final ServerLevel world = NeoForgeHuskHomes.Adapter.adapt(location.getWorld(), server);
        if (world == null) {
            throw new TeleportationException(TeleportationException.Type.WORLD_NOT_FOUND, plugin);
        }

        // Synchronously teleport
        plugin.runSync(() -> {
            player.stopRiding();
            player.getPassengers().forEach(Entity::stopRiding);
            player.fallDistance = 0f;
            player.teleportTo(
                    world,
                    location.getX(),
                    location.getY(),
                    location.getZ(),
                    Set.of(),
                    location.getYaw(),
                    location.getPitch(),
                    true
            );
        }, this);
    }

    @Override
    public void sendPluginMessage(byte[] message) {
        NeoForgePluginMessaging.send(player, message);
    }

    @Override
    public boolean isMoving() {
        return player.isInWater() || player.isFallFlying() || player.isSprinting() || player.isShiftKeyDown();
    }

    @Override
    public boolean isVanished() {
        return false;
    }

    @Override
    public boolean hasInvulnerability() {
        return markedAsInvulnerable || player.entityTags().contains(invulnerableTag);
    }

    @Override
    public void handleInvulnerability() {
        final long invulnerableTicks = 20L * plugin.getSettings().getGeneral().getTeleportInvulnerabilityTime();
        if (invulnerableTicks <= 0) {
            return;
        }
        player.setInvulnerable(true);
        player.addTag(invulnerableTag);
        markedAsInvulnerable = true;
        plugin.runSyncDelayed(this::removeInvulnerabilityIfPermitted, this, invulnerableTicks);
    }

    @Override
    public void removeInvulnerabilityIfPermitted() {
        if (this.hasInvulnerability()) {
            player.setInvulnerable(false);
        }
        player.removeTag(invulnerableTag);
        markedAsInvulnerable = false;
    }

    @NotNull
    public ServerPlayer getPlayer() {
        return player;
    }

    @NotNull
    private NeoForgeHuskHomes neoForge() {
        return (NeoForgeHuskHomes) plugin;
    }

    /**
     * Check if the teleporter can teleport.
     *
     * @return true if the teleport may complete.
     */
    @Override
    public boolean isValid() {
        return player.isAlive();
    }
}
