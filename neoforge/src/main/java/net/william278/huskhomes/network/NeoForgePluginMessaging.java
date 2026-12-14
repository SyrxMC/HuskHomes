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

package net.william278.huskhomes.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * Handles BungeeCord-style plugin messages ({@code bungeecord:main}) on NeoForge.
 * <p>
 * The channel is registered as an optional payload, so vanilla clients (and proxies) that never negotiated it
 * can still exchange messages on it.
 */
public final class NeoForgePluginMessaging {

    public static final Identifier BUNGEE_CHANNEL = Identifier.fromNamespaceAndPath("bungeecord", "main");

    @Nullable
    private static BiConsumer<ServerPlayer, byte[]> handler;

    private NeoForgePluginMessaging() {
    }

    /**
     * Register the plugin message payload with NeoForge's network registry.
     *
     * @param modEventBus the mod event bus
     */
    public static void register(@NotNull IEventBus modEventBus) {
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .optional()
                .playBidirectional(Payload.TYPE, Payload.CODEC, NeoForgePluginMessaging::handle));
    }

    /**
     * Set the handler for plugin messages received from the proxy.
     *
     * @param messageHandler the handler, accepting the player whose connection received the message and the data
     */
    public static void setHandler(@NotNull BiConsumer<ServerPlayer, byte[]> messageHandler) {
        handler = messageHandler;
    }

    /**
     * Send a plugin message to the proxy through a player's connection.
     *
     * @param player the player whose connection to send the message through
     * @param data   the raw message data
     */
    public static void send(@NotNull ServerPlayer player, byte[] data) {
        // Written straight to the connection: the listener refuses payloads on channels the client
        // didn't negotiate, but the proxy (not the client) consumes these messages
        player.connection.getConnection().send(new ClientboundCustomPayloadPacket(new Payload(data)));
    }

    private static void handle(@NotNull Payload payload, @NotNull IPayloadContext context) {
        final BiConsumer<ServerPlayer, byte[]> messageHandler = handler;
        if (messageHandler != null && context.player() instanceof ServerPlayer player) {
            messageHandler.accept(player, payload.data());
        }
    }

    /**
     * A plugin message payload. Plugin messages are raw bytes, without a length prefix.
     *
     * @param data the message data
     */
    public record Payload(byte[] data) implements CustomPacketPayload {

        public static final Type<Payload> TYPE = new Type<>(BUNGEE_CHANNEL);
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = CustomPacketPayload.codec(
                (payload, buf) -> buf.writeBytes(payload.data()),
                buf -> {
                    final byte[] data = new byte[buf.readableBytes()];
                    buf.readBytes(data);
                    return new Payload(data);
                }
        );

        @Override
        @NotNull
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

    }

}
