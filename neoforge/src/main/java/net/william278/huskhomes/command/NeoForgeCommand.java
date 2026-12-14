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

package net.william278.huskhomes.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.william278.huskhomes.NeoForgeHuskHomes;
import net.william278.huskhomes.user.CommandUser;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

import static com.mojang.brigadier.arguments.StringArgumentType.greedyString;
import static com.mojang.brigadier.builder.LiteralArgumentBuilder.literal;
import static com.mojang.brigadier.builder.RequiredArgumentBuilder.argument;

public class NeoForgeCommand {

    private final NeoForgeHuskHomes plugin;
    private final Command command;

    public NeoForgeCommand(@NotNull Command command, @NotNull NeoForgeHuskHomes plugin) {
        this.command = command;
        this.plugin = plugin;

        // Register the command's permissions, so they can be registered with the PermissionAPI
        plugin.getPermissions().put(command.getPermission(), command.isOperatorCommand());
        command.getAdditionalPermissions().forEach((permission, isOp) -> plugin.getPermissions().put(permission, isOp));
    }

    public void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        // Register brigadier command
        final Predicate<CommandSourceStack> predicate = source -> plugin.getPermissionManager()
                .hasPermission(source, command.getPermission(), command.isOperatorCommand());
        final RequiredArgumentBuilder<CommandSourceStack, String> requiredArgumentBuilder = argument(
                command.getRawUsage().replaceAll("[<>\\[\\]]", ""), greedyString()
        );
        final LiteralArgumentBuilder<CommandSourceStack> builder = literal(command.getName());
        builder.requires(predicate).executes(getBrigadierExecutor());
        if (!command.getRawUsage().isBlank()) {
            builder.then(requiredArgumentBuilder.executes(getBrigadierExecutor()).suggests(getBrigadierSuggester()));
        }

        // Register aliases
        final LiteralCommandNode<CommandSourceStack> node = dispatcher.register(builder);
        final LiteralArgumentBuilder<CommandSourceStack> subcommandBuilder = literal("huskhomes:%s"
                .formatted(command.getName()));
        dispatcher.register(withArguments(subcommandBuilder.requires(predicate).executes(getBrigadierExecutor()), node));
        command.getAliases().forEach(alias -> {
            final LiteralArgumentBuilder<CommandSourceStack> aliasBuilder = literal(alias);
            final LiteralArgumentBuilder<CommandSourceStack> subcommandAliasBuilder = literal("huskhomes:%s"
                    .formatted(alias));
            dispatcher.register(withArguments(aliasBuilder.requires(predicate)
                    .executes(getBrigadierExecutor()), node));
            dispatcher.register(withArguments(subcommandAliasBuilder.requires(predicate)
                    .executes(getBrigadierExecutor()), node));
        });
    }

    // Aliases share the command's arguments rather than redirecting to it, as the node returned by
    // register() isn't in the tree when merged with a vanilla command (e.g. /tp)
    @NotNull
    private LiteralArgumentBuilder<CommandSourceStack> withArguments(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> alias,
            @NotNull LiteralCommandNode<CommandSourceStack> node
    ) {
        node.getChildren().forEach(alias::then);
        return alias;
    }

    @NotNull
    private com.mojang.brigadier.Command<CommandSourceStack> getBrigadierExecutor() {
        return (context) -> {
            command.onExecuted(
                    resolveExecutor(context.getSource()),
                    context.getNodes().stream()
                            .filter(node -> node.getNode() instanceof ArgumentCommandNode<?, ?>)
                            .map(node -> context.getInput().substring(node.getRange().getStart(),
                                    node.getRange().getEnd()).split(" "))
                            .findFirst().orElseGet(() -> new String[0])
            );
            return 1;
        };
    }

    @NotNull
    private SuggestionProvider<CommandSourceStack> getBrigadierSuggester() {
        return (context, builder) -> suggest(resolveExecutor(context.getSource()), builder);
    }

    @NotNull
    private CompletableFuture<Suggestions> suggest(@NotNull CommandUser executor,
                                                   @NotNull SuggestionsBuilder builder) {
        if (!(command instanceof TabCompletable provider)) {
            return Suggestions.empty();
        }
        final String[] args = builder.getRemaining().split(" ", -1);
        provider.getSuggestions(executor, args).stream()
                .map(suggestion -> {
                    final String completedArgs = String.join(" ", args);
                    int lastIndex = completedArgs.lastIndexOf(" ");
                    if (lastIndex == -1) {
                        return suggestion;
                    }
                    return completedArgs.substring(0, lastIndex + 1) + suggestion;
                })
                .forEach(builder::suggest);
        return builder.buildFuture();
    }

    @NotNull
    private CommandUser resolveExecutor(@NotNull CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return plugin.getOnlineUser(player);
        }
        return plugin.getConsole();
    }

}
