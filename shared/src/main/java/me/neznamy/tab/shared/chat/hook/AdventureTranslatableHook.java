package me.neznamy.tab.shared.chat.hook;

import me.neznamy.tab.shared.chat.component.TabComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A separate class for handling translation arguments in adventure components.
 * It is required to be separate because {@link TranslationArgument} was added in Adventure 4.15.0
 * and referencing it directly in {@link AdventureHook} would fail on older versions.
 */
public class AdventureTranslatableHook {

    /**
     * Converts arguments of an adventure translatable component to TAB components.
     *
     * @param   component
     *          Translatable component to get arguments of
     * @return  List of converted TAB components
     */
    @NotNull
    public static List<TabComponent> getArguments(@NotNull TranslatableComponent component) {
        List<TranslationArgument> arguments = component.arguments();
        if (arguments.isEmpty()) return Collections.emptyList();
        List<TabComponent> result = new ArrayList<>(arguments.size());
        for (TranslationArgument arg : arguments) {
            result.add(AdventureHook.convert(arg.asComponent()));
        }
        return result;
    }
}
