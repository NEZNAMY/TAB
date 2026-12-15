package me.neznamy.tab.platforms.fabric;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionProviderCheck;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Base class for Fabric command handlers.
 */
public abstract class FabricCommand extends LiteralCommandNode<CommandSourceStack>
        implements Command<CommandSourceStack>, ServerOnlyCustomSuggestion {

    protected FabricCommand(@NotNull String name) {
        super(name, null, PermissionProviderCheck.ALWAYS_PASS.cast(), null, null, false);
        addChild(Commands.argument("args", StringArgument.greedyString())
                .suggests(toBrigadier())
                .executes(this)
                .build());
    }

    @Override
    public Command<CommandSourceStack> getCommand() {
        return this;
    }

    @Override
    @NotNull
    public CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        String[] args = getArguments(context.getInput());
        SuggestionsBuilder argsBuilder = builder;
        int lastSpace = argsBuilder.getRemaining().lastIndexOf(' ');
        if (lastSpace != -1) {
            argsBuilder = argsBuilder.createOffset(lastSpace + 1 + argsBuilder.getStart());
        }
        for (String suggestion : complete(context.getSource(), args)) {
            argsBuilder.suggest(suggestion);
        }
        return argsBuilder.buildFuture();
    }

    @Override
    public int run(@NotNull CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return execute(context.getSource(), getArguments(context.getInput()));
    }

    /**
     * Executes the command with given arguments.
     *
     * @param   source
     *          Command source
     * @param   args
     *          Command arguments
     * @return  Command result
     */
    public abstract int execute(@NotNull CommandSourceStack source, @NotNull String[] args);

    /**
     * Returns possible completions for given arguments.
     *
     * @param   source
     *          Suggestion context
     * @param   args
     *          Command arguments
     * @return  Possible completions
     */
    @NotNull
    public List<String> complete(@NotNull SuggestionContext source, @NotNull String[] args) {
        return Collections.emptyList();
    }

    @NotNull
    private static String[] getArguments(@NotNull String input) {
        int commandEnd = input.indexOf(' ');
        if (commandEnd == -1) return new String[0];
        return input.substring(commandEnd + 1).split(" ", -1);
    }
}
