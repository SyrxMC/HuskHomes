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

import net.neoforged.neoforge.common.NeoForge;
import net.william278.huskhomes.NeoForgeHuskHomes;
import net.william278.huskhomes.position.Home;
import net.william278.huskhomes.position.Position;
import net.william278.huskhomes.position.Warp;
import net.william278.huskhomes.teleport.Teleport;
import net.william278.huskhomes.teleport.TeleportRequest;
import net.william278.huskhomes.teleport.TimedTeleport;
import net.william278.huskhomes.user.CommandUser;
import net.william278.huskhomes.user.OnlineUser;
import net.william278.huskhomes.user.User;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.logging.Level;

import static net.william278.huskhomes.event.ITeleportWarmupCancelledEvent.CancelReason;

/**
 * Dispatches HuskHomes API events on the {@link NeoForge#EVENT_BUS}.
 */
public interface NeoForgeEventDispatcher extends EventDispatcher {

    @Override
    default <T extends Event> boolean fireIsCancelled(@NotNull T event) {
        if (!(event instanceof net.neoforged.bus.api.Event neoForgeEvent)) {
            getPlugin().log(Level.WARNING, "Attempted to fire a non-NeoForge event (" + event.getClass().getName() + ")");
            return false;
        }
        try {
            NeoForge.EVENT_BUS.post(neoForgeEvent);
        } catch (Throwable e) {
            getPlugin().log(Level.WARNING, "An exception occurred handling an event ("
                    + event.getClass().getName() + ")", e);
        }
        return event instanceof Cancellable cancellable && cancellable.isCancelled();
    }

    @Override
    @NotNull
    default ITeleportEvent getTeleportEvent(@NotNull Teleport teleport) {
        return switch (teleport.getType()) {
            case BACK -> new TeleportBackEvent(teleport);
            case RANDOM_TELEPORT -> new RandomTeleportEvent(teleport);
            default -> new TeleportEvent(teleport);
        };
    }

    @Override
    @NotNull
    default ITeleportWarmupEvent getTeleportWarmupEvent(@NotNull TimedTeleport teleport, int duration) {
        return new TeleportWarmupEvent(teleport, duration);
    }

    @Override
    @NotNull
    default ITeleportWarmupCancelledEvent getTeleportWarmupCancelledEvent(@NotNull TimedTeleport teleport,
                                                                          int duration, int cancelledAfter,
                                                                          @NotNull CancelReason cancelReason) {
        return new TeleportWarmupCancelledEvent(teleport, duration, cancelledAfter, cancelReason);
    }

    @Override
    @NotNull
    default ISendTeleportRequestEvent getSendTeleportRequestEvent(@NotNull OnlineUser sender,
                                                                  @NotNull TeleportRequest request) {
        return new SendTeleportRequestEvent(sender, request);
    }

    @Override
    @NotNull
    default IReceiveTeleportRequestEvent getReceiveTeleportRequestEvent(@NotNull OnlineUser recipient,
                                                                        @NotNull TeleportRequest request) {
        return new ReceiveTeleportRequestEvent(recipient, request);
    }

    @Override
    @NotNull
    default IReplyTeleportRequestEvent getReplyTeleportRequestEvent(@NotNull OnlineUser recipient,
                                                                    @NotNull TeleportRequest request) {
        return new ReplyTeleportRequestEvent(recipient, request);
    }

    @Override
    @NotNull
    default IHomeCreateEvent getHomeCreateEvent(@NotNull User owner, @NotNull String name,
                                                @NotNull Position position, @NotNull CommandUser creator) {
        return new HomeCreateEvent(owner, name, position, creator);
    }

    @Override
    @NotNull
    default IHomeEditEvent getHomeEditEvent(@NotNull Home home, @NotNull Home original,
                                            @NotNull CommandUser editor) {
        return new HomeEditEvent(home, original, editor);
    }

    @Override
    @NotNull
    default IHomeDeleteEvent getHomeDeleteEvent(@NotNull Home home, @NotNull CommandUser deleter) {
        return new HomeDeleteEvent(home, deleter);
    }

    @Override
    @NotNull
    default IWarpCreateEvent getWarpCreateEvent(@NotNull String name, @NotNull Position position,
                                                @NotNull CommandUser creator) {
        return new WarpCreateEvent(name, position, creator);
    }

    @Override
    @NotNull
    default IWarpEditEvent getWarpEditEvent(@NotNull Warp warp, @NotNull Warp original,
                                            @NotNull CommandUser editor) {
        return new WarpEditEvent(warp, original, editor);
    }

    @Override
    @NotNull
    default IWarpDeleteEvent getWarpDeleteEvent(@NotNull Warp warp, @NotNull CommandUser deleter) {
        return new WarpDeleteEvent(warp, deleter);
    }

    @Override
    @NotNull
    default IHomeListEvent getViewHomeListEvent(@NotNull List<Home> homes, @NotNull CommandUser listViewer,
                                                boolean publicHomeList) {
        return new HomeListEvent(homes, listViewer, publicHomeList);
    }

    @Override
    @NotNull
    default IWarpListEvent getViewWarpListEvent(@NotNull List<Warp> warps, @NotNull CommandUser listViewer) {
        return new WarpListEvent(warps, listViewer);
    }

    @Override
    @NotNull
    default IDeleteAllHomesEvent getDeleteAllHomesEvent(@NotNull User user, @NotNull CommandUser deleter) {
        return new DeleteAllHomesEvent(user, deleter);
    }

    @Override
    @NotNull
    default IDeleteAllWarpsEvent getDeleteAllWarpsEvent(@NotNull CommandUser deleter) {
        return new DeleteAllWarpsEvent(deleter);
    }

    @Override
    @NotNull
    NeoForgeHuskHomes getPlugin();

}
