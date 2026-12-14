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

package net.william278.huskhomes.listener;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.william278.huskhomes.NeoForgeHuskHomes;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

// Note that the teleport event and update player respawn position events are not handled on NeoForge.
// The "update last position on teleport event" and "global respawn" features are not supported on NeoForge.
public class NeoForgeEventListener extends EventListener {

    public NeoForgeEventListener(@NotNull NeoForgeHuskHomes plugin) {
        super(plugin);
    }

    @Override
    public void register() {
        // Join event
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) {
                return;
            }
            getPlugin().getOnlineUserMap().remove(player.getUUID());
            super.handlePlayerJoin(getPlugin().getOnlineUser(player));
        });

        // Quit event
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                super.handlePlayerLeave(getPlugin().getOnlineUser(player));
            }
        });

        // Death event (lowest priority, so it's only handled if the death wasn't cancelled)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                super.handlePlayerDeath(getPlugin().getOnlineUser(player));
            }
        });

        // Damage event (to cancel teleport warmups)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingIncomingDamageEvent.class, event -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) {
                return;
            }

            // Cancel warmup on any "hurt" event during warmup, even if damage is blocked/absorbed
            final UUID uuid = player.getUUID();
            if (!getPlugin().isWarmingUp(uuid) || event.getOriginalAmount() <= 0) {
                return;
            }
            getPlugin().getWarmupDamagedUsers().add(uuid);
        });

        // Respawn event
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) {
                return;
            }
            getPlugin().getOnlineUserMap().remove(player.getUUID());
            super.handlePlayerRespawn(getPlugin().getOnlineUser(player));
        });
    }

    @NotNull
    @Override
    protected NeoForgeHuskHomes getPlugin() {
        return (NeoForgeHuskHomes) super.getPlugin();
    }

}
