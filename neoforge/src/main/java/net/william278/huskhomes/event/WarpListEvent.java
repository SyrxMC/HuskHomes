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

import java.util.List;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.william278.huskhomes.position.Warp;
import net.william278.huskhomes.user.CommandUser;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player views the list of warps.
 * <p>
 * Posted on the {@code NeoForge.EVENT_BUS}. Cancel the event to prevent the action.
 */
public class WarpListEvent extends Event implements IWarpListEvent, ICancellableEvent {

    private List<Warp> warps;
    private final CommandUser listViewer;

    public WarpListEvent(@NotNull List<Warp> warps, @NotNull CommandUser listViewer) {
        this.warps = warps;
        this.listViewer = listViewer;
    }

    @Override
    @NotNull
    public List<Warp> getWarps() {
        return warps;
    }

    @Override
    public void setWarps(@NotNull List<Warp> warps) {
        this.warps = warps;
    }

    @Override
    @NotNull
    public CommandUser getListViewer() {
        return listViewer;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        setCanceled(cancelled);
    }

    @Override
    public boolean isCancelled() {
        return isCanceled();
    }

}
