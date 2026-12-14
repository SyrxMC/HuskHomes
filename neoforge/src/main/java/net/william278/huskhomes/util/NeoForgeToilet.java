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

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForgeVersion;
import net.neoforged.neoforgespi.language.IModInfo;
import net.william278.toilet.DumpOptions;
import net.william278.toilet.Toilet;
import net.william278.toilet.dump.PluginInfo;
import net.william278.toilet.dump.ServerMeta;
import net.william278.toilet.util.FileReaderUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Toilet dump implementation for NeoForge servers.
 */
public class NeoForgeToilet extends Toilet {

    private static final String SERVER_TYPE = "neoforge";
    private static final List<String> PROXY_MODS = List.of("proxy_compatible_forge", "neovelocity");
    private final MinecraftServer server;

    private NeoForgeToilet(@NotNull DumpOptions options, @NotNull MinecraftServer server) {
        super(options);
        this.server = server;
    }

    @NotNull
    public static NeoForgeToilet create(@NotNull DumpOptions options, @NotNull MinecraftServer server) {
        return new NeoForgeToilet(options, server);
    }

    @Override
    @NotNull
    @Unmodifiable
    public List<PluginInfo> getPlugins() {
        return ModList.get().getMods().stream()
                .map(mod -> PluginInfo.builder()
                        .name(mod.getDisplayName())
                        .labels(getOptions().getLabelsFor(mod.getDisplayName(), mod.getVersion().toString()))
                        .version(mod.getVersion().toString())
                        .description(mod.getDescription())
                        .enabled(true)
                        .authors(getAuthors(mod))
                        .build())
                .toList();
    }

    @NotNull
    private static List<String> getAuthors(@NotNull IModInfo mod) {
        final Optional<Object> authors = mod.getConfig().getConfigElement("authors");
        return authors.map(Object::toString).map(List::of).orElse(List.of());
    }

    @Override
    @NotNull
    public ServerMeta getServerMeta() {
        return ServerMeta.builder()
                .minecraftVersion(server.getServerVersion())
                .serverJarType(SERVER_TYPE)
                .serverJarVersion(NeoForgeVersion.getVersion())
                .proxyState(PROXY_MODS.stream().anyMatch(ModList.get()::isLoaded)
                        ? ServerMeta.ProxyState.BEHIND_VELOCITY_PROXY : ServerMeta.ProxyState.NO_PROXY)
                .onlineMode(server.usesAuthentication())
                .build();
    }

    @Override
    @NotNull
    public Path getProjectConfigDirectory() {
        return FMLPaths.CONFIGDIR.get().resolve(getProjectMeta().getId());
    }

    @Override
    @NotNull
    public String getLatestLog() {
        try {
            return FileReaderUtil.readLargeFile(FMLPaths.GAMEDIR.get().resolve("logs")
                    .resolve("latest.log"), LATEST_LOG_MAX_LINES);
        } catch (IOException e) {
            return "Failed to read latest.log";
        }
    }

}
