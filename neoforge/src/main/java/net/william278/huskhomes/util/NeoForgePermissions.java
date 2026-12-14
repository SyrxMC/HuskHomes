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

package net.william278.huskhomes.util;

import com.google.common.collect.Maps;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.util.Tristate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;
import net.william278.huskhomes.NeoForgeHuskHomes;
import net.william278.huskhomes.teleport.TimedTeleport;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;

/**
 * Resolves HuskHomes permissions on NeoForge.
 * <p>
 * Permissions are resolved, in order, by:
 * <ol>
 *     <li>LuckPerms, if installed and the permission is explicitly set for the player</li>
 *     <li>The NeoForge {@link PermissionAPI}, for nodes HuskHomes registered (command and bypass permissions)</li>
 *     <li>The default: operator-only permissions require permission level 3, others are granted</li>
 * </ol>
 * Dynamic permissions (such as per-warp and numerical permissions) can't be registered with the
 * {@link PermissionAPI}, so they rely on LuckPerms or the default.
 */
public class NeoForgePermissions {

    /**
     * The permission level required for operator-only permissions.
     */
    public static final int OPERATOR_LEVEL = 3;
    private static final String NODE_PREFIX = NeoForgeHuskHomes.MOD_ID + ".";

    private final NeoForgeHuskHomes plugin;
    private final Map<String, PermissionNode<Boolean>> nodes = Maps.newConcurrentMap();
    private boolean luckPermsAvailable;

    public NeoForgePermissions(@NotNull NeoForgeHuskHomes plugin) {
        this.plugin = plugin;
    }

    /**
     * Register the listener that registers HuskHomes' permission nodes with the {@link PermissionAPI}.
     *
     * @param eventBus the game event bus
     */
    public void register(@NotNull IEventBus eventBus) {
        eventBus.addListener(PermissionGatherEvent.Nodes.class, this::onGatherNodes);
    }

    private void onGatherNodes(@NotNull PermissionGatherEvent.Nodes event) {
        this.luckPermsAvailable = ModList.get().isLoaded("luckperms");
        this.nodes.clear();

        // Command permissions, plus static bypass permissions
        final Map<String, Boolean> permissions = Maps.newHashMap(plugin.getPermissions());
        permissions.putIfAbsent(TransactionResolver.Action.BYPASS_COOLDOWNS_PERMISSION, true);
        permissions.putIfAbsent(TransactionResolver.Action.BYPASS_ECONOMY_PERMISSION, true);
        permissions.putIfAbsent(TimedTeleport.BYPASS_PERMISSION, true);
        permissions.forEach((permission, operatorOnly) -> {
            if (!permission.startsWith(NODE_PREFIX) || event.getNodes().stream()
                    .anyMatch(node -> node.getNodeName().equals(permission))) {
                return;
            }
            final PermissionNode<Boolean> node = new PermissionNode<>(
                    NeoForgeHuskHomes.MOD_ID, permission.substring(NODE_PREFIX.length()), PermissionTypes.BOOLEAN,
                    (player, uuid, context) -> player == null
                            ? !operatorOnly : getDefault(player, permission)
            );
            event.addNodes(node);
            nodes.put(permission, node);
        });
    }

    /**
     * Check whether a player has a permission.
     *
     * @param player     the player
     * @param permission the permission node
     * @return whether the player has the permission
     */
    public boolean hasPermission(@NotNull ServerPlayer player, @NotNull String permission) {
        final Optional<Boolean> luckPermsValue = getLuckPermsValue(player, permission);
        if (luckPermsValue.isPresent()) {
            return luckPermsValue.get();
        }

        final PermissionNode<Boolean> node = nodes.get(permission);
        if (node != null) {
            try {
                return PermissionAPI.getPermission(player, node);
            } catch (Throwable e) {
                plugin.log(Level.WARNING, "Failed to check permission " + permission + " via the PermissionAPI", e);
            }
        }
        return getDefault(player, permission);
    }

    /**
     * Check whether a permission has been explicitly set for a player.
     *
     * @param player     the player
     * @param permission the permission node
     * @return whether the permission is set
     */
    public boolean isPermissionSet(@NotNull ServerPlayer player, @NotNull String permission) {
        return getLuckPermsValue(player, permission).isPresent();
    }

    /**
     * Check whether a command source has a command permission.
     *
     * @param source       the command source
     * @param permission   the permission node
     * @param operatorOnly whether the command is operator-only by default
     * @return whether the source may use the command
     */
    public boolean hasPermission(@NotNull CommandSourceStack source, @NotNull String permission,
                                 boolean operatorOnly) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return hasPermission(player, permission);
        }
        return !operatorOnly || hasPermissionLevel(source, OPERATOR_LEVEL);
    }

    // The default value of a permission: operator-only permissions (or unknown ones) require operator status
    private boolean getDefault(@NotNull ServerPlayer player, @NotNull String permission) {
        final boolean operatorOnly = plugin.getPermissions().getOrDefault(permission, true);
        return !operatorOnly || hasPermissionLevel(player, OPERATOR_LEVEL);
    }

    @NotNull
    private Optional<Boolean> getLuckPermsValue(@NotNull ServerPlayer player, @NotNull String permission) {
        if (!luckPermsAvailable) {
            return Optional.empty();
        }
        try {
            final net.luckperms.api.model.user.User user = LuckPermsProvider.get().getUserManager()
                    .getUser(player.getUUID());
            if (user == null) {
                return Optional.empty();
            }
            final Tristate value = user.getCachedData().getPermissionData().checkPermission(permission);
            return value == Tristate.UNDEFINED ? Optional.empty() : Optional.of(value.asBoolean());
        } catch (IllegalStateException | LinkageError e) {
            // LuckPerms isn't loaded (yet)
            return Optional.empty();
        }
    }

    /**
     * Check whether a player has a vanilla permission level.
     *
     * @param player the player
     * @param level  the permission level
     * @return whether the player has the permission level
     */
    public static boolean hasPermissionLevel(@NotNull ServerPlayer player, int level) {
        return player.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level)));
    }

    /**
     * Check whether a command source has a vanilla permission level.
     *
     * @param source the command source
     * @param level  the permission level
     * @return whether the source has the permission level
     */
    public static boolean hasPermissionLevel(@NotNull CommandSourceStack source, int level) {
        return source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level)));
    }

}
