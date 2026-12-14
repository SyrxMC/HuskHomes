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
import net.william278.huskhomes.position.Position;
import net.william278.huskhomes.user.CommandUser;
import net.william278.huskhomes.user.User;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a home is created.
 * <p>
 * Posted on the {@code NeoForge.EVENT_BUS}. Cancel the event to prevent the action.
 */
public class HomeCreateEvent extends Event implements IHomeCreateEvent, ICancellableEvent {

    private final User owner;
    private String name;
    private Position position;
    private final CommandUser creator;

    public HomeCreateEvent(@NotNull User owner, @NotNull String name, @NotNull Position position, @NotNull CommandUser creator) {
        this.owner = owner;
        this.name = name;
        this.position = position;
        this.creator = creator;
    }

    @Override
    @NotNull
    public User getOwner() {
        return owner;
    }

    @Override
    @NotNull
    public String getName() {
        return name;
    }

    @Override
    public void setName(@NotNull String name) {
        this.name = name;
    }

    @Override
    @NotNull
    public Position getPosition() {
        return position;
    }

    @Override
    public void setPosition(@NotNull Position position) {
        this.position = position;
    }

    @Override
    @NotNull
    public CommandUser getCreator() {
        return creator;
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
