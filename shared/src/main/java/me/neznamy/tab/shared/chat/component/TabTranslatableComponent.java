package me.neznamy.tab.shared.chat.component;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * A component of "translate" type that contains key to translate, optional fallback text, and optional arguments.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class TabTranslatableComponent extends TabComponent {

    @NotNull
    protected final String key;

    @Nullable
    protected final String fallback;

    @NotNull
    protected final List<TabComponent> arguments;

    TabTranslatableComponent(@NotNull String key) {
        this(key, null, Collections.emptyList());
    }

    @Override
    @NotNull
    public String toLegacyText() {
        return fallback != null ? fallback : key;
    }
}
