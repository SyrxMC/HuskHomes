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
import net.neoforged.bus.api.ICancellableEvent;
import net.william278.huskhomes.position.Warp;
import net.william278.huskhomes.user.CommandUser;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a warp is edited.
 * <p>
 * Posted on the {@code NeoForge.EVENT_BUS}. Cancel the event to prevent the action.
 */
public class WarpEditEvent extends Event implements IWarpEditEvent, ICancellableEvent {

    private final Warp warp;
    private final Warp originalWarp;
    private final CommandUser editor;

    public WarpEditEvent(@NotNull Warp warp, @NotNull Warp originalWarp, @NotNull CommandUser editor) {
        this.warp = warp;
        this.originalWarp = originalWarp;
        this.editor = editor;
    }

    @Override
    @NotNull
    public Warp getWarp() {
        return warp;
    }

    @Override
    @NotNull
    public Warp getOriginalWarp() {
        return originalWarp;
    }

    @Override
    @NotNull
    public CommandUser getEditor() {
        return editor;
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
