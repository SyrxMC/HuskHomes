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

package net.william278.huskhomes.event;

import net.neoforged.bus.api.Event;
import net.william278.huskhomes.teleport.TimedTeleport;
import org.jetbrains.annotations.NotNull;

import static net.william278.huskhomes.event.ITeleportWarmupCancelledEvent.CancelReason;

/**
 * Fired when a player's teleport warmup is cancelled.
 * <p>
 * Posted on the {@code NeoForge.EVENT_BUS}.
 */
public class TeleportWarmupCancelledEvent extends Event implements ITeleportWarmupCancelledEvent {

    private final TimedTeleport timedTeleport;
    private final int warmupDuration;
    private final int cancelledAfter;
    private final CancelReason cancelReason;

    public TeleportWarmupCancelledEvent(@NotNull TimedTeleport timedTeleport, int warmupDuration, int cancelledAfter, @NotNull CancelReason cancelReason) {
        this.timedTeleport = timedTeleport;
        this.warmupDuration = warmupDuration;
        this.cancelledAfter = cancelledAfter;
        this.cancelReason = cancelReason;
    }

    @Override
    @NotNull
    public TimedTeleport getTimedTeleport() {
        return timedTeleport;
    }

    @Override
    public int getWarmupDuration() {
        return warmupDuration;
    }

    @Override
    public int cancelledAfter() {
        return cancelledAfter;
    }

    @Override
    @NotNull
    public CancelReason getCancelReason() {
        return cancelReason;
    }

}
