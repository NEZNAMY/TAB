package me.neznamy.tab.shared.chat.component;

import me.neznamy.tab.shared.chat.TabStyle;
import me.neznamy.tab.shared.chat.TabTextColor;
import me.neznamy.tab.shared.chat.hook.AdventureHook;
import me.neznamy.tab.shared.hook.MiniMessageHook;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.TranslationArgument;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class TabTranslatableComponentTest {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    @Test
    void testMiniMessageIssue1752StyledArgumentAndInheritance() {
        String input = "<gray><bold>>> <lang:myserver.tab.welcome:'<dark_aqua>Steve</dark_aqua>'> <<</bold></gray>";
        Component original = MINI_MESSAGE.deserialize(input);

        TabComponent tab = AdventureHook.convert(original);
        TabTranslatableComponent translatable = findFirstTranslatable(tab);
        assertNotNull(translatable, "Expected a TabTranslatableComponent in parsed tree");
        assertEquals("myserver.tab.welcome", translatable.getKey());
        assertNull(translatable.getFallback());
        assertEquals(1, translatable.getArguments().size());

        TabComponent arg = translatable.getArguments().get(0);
        assertInstanceOf(TabTextComponent.class, arg);
        assertEquals("Steve", ((TabTextComponent) arg).getText());
        assertNotNull(arg.getModifier().getColor());
        assertEquals(TabTextColor.DARK_AQUA.getRgb(), arg.getModifier().getColor().getRgb());
        assertNull(arg.getModifier().getBold(), "Argument should inherit bold from parent instead of overriding it");

        // Verify full TAB -> Adventure roundtrip (bypassing cached adventureComponent)
        Component roundtripped = AdventureHook.convert(tab);
        assertEquals(original, roundtripped);
    }

    @Test
    void testMiniMessageTranslatableTagAliases() {
        String[] inputs = {
                "<lang:myserver.tab.welcome:Steve>",
                "<lang:myserver.tab.welcome:'Steve'>",
                "<translate:myserver.tab.welcome:'Steve'>",
                "<tr:myserver.tab.welcome:'Steve'>"
        };
        for (String input : inputs) {
            Component original = MINI_MESSAGE.deserialize(input);
            TabComponent tab = MiniMessageHook.parseText(input);
            assertNotNull(tab, "MiniMessageHook.parseText returned null for: " + input);
            assertInstanceOf(TabTranslatableComponent.class, tab);

            TabTranslatableComponent translatable = (TabTranslatableComponent) tab;
            assertEquals("myserver.tab.welcome", translatable.getKey());
            assertNull(translatable.getFallback());
            assertEquals(1, translatable.getArguments().size());
            assertInstanceOf(TabTextComponent.class, translatable.getArguments().get(0));
            assertEquals("Steve", ((TabTextComponent) translatable.getArguments().get(0)).getText());

            assertEquals(original, AdventureHook.convert(tab));
        }
    }

    @Test
    void testMiniMessageFallbackTagsWithAndWithoutArguments() {
        String[] noArgInputs = {
                "<lang_or:myserver.test.nonexistent:'Fallback'>",
                "<translate_or:myserver.test.nonexistent:'Fallback'>",
                "<tr_or:myserver.test.nonexistent:'Fallback'>"
        };
        for (String input : noArgInputs) {
            Component original = MINI_MESSAGE.deserialize(input);
            TabComponent tab = MiniMessageHook.parseText(input);
            assertNotNull(tab);
            assertInstanceOf(TabTranslatableComponent.class, tab);

            TabTranslatableComponent translatable = (TabTranslatableComponent) tab;
            assertEquals("myserver.test.nonexistent", translatable.getKey());
            assertEquals("Fallback", translatable.getFallback());
            assertTrue(translatable.getArguments().isEmpty());
            assertEquals("Fallback", translatable.toLegacyText());

            assertEquals(original, AdventureHook.convert(tab));
        }

        String withArgsInput = "<lang_or:myserver.test.nonexistent:'Welcome, %s (#%s)!':'<red>Steve</red>':'<gold>42</gold>'>";
        Component originalWithArgs = MINI_MESSAGE.deserialize(withArgsInput);
        TabComponent tabWithArgs = MiniMessageHook.parseText(withArgsInput);
        assertNotNull(tabWithArgs);
        assertInstanceOf(TabTranslatableComponent.class, tabWithArgs);

        TabTranslatableComponent translatable = (TabTranslatableComponent) tabWithArgs;
        assertEquals("myserver.test.nonexistent", translatable.getKey());
        assertEquals("Welcome, %s (#%s)!", translatable.getFallback());
        assertEquals(2, translatable.getArguments().size());
        assertEquals("Steve", ((TabTextComponent) translatable.getArguments().get(0)).getText());
        assertNotNull(translatable.getArguments().get(0).getModifier().getColor());
        assertEquals(TabTextColor.RED.getRgb(), translatable.getArguments().get(0).getModifier().getColor().getRgb());
        assertEquals("42", ((TabTextComponent) translatable.getArguments().get(1)).getText());
        assertNotNull(translatable.getArguments().get(1).getModifier().getColor());
        assertEquals(TabTextColor.GOLD.getRgb(), translatable.getArguments().get(1).getModifier().getColor().getRgb());

        assertEquals(originalWithArgs, AdventureHook.convert(tabWithArgs));

        String emptyFallbackInput = "<lang_or:myserver.test.empty:''>";
        Component originalEmptyFallback = MINI_MESSAGE.deserialize(emptyFallbackInput);
        TabComponent tabEmptyFallback = MiniMessageHook.parseText(emptyFallbackInput);
        assertNotNull(tabEmptyFallback);
        assertInstanceOf(TabTranslatableComponent.class, tabEmptyFallback);
        assertEquals("", ((TabTranslatableComponent) tabEmptyFallback).getFallback());
        assertEquals("", tabEmptyFallback.toLegacyText());
        assertEquals(originalEmptyFallback, AdventureHook.convert(tabEmptyFallback));
    }

    @Test
    void testNestedTranslatableArgumentsAndFormatting() {
        String input = "<lang:myserver.outer:'<lang:myserver.inner:\\'<green>Nested</green>\\'>':'<lang_or:myserver.missing:\\'Default\\'>'>";
        Component original = MINI_MESSAGE.deserialize(input);
        TabComponent tab = MiniMessageHook.parseText(input);
        assertNotNull(tab);
        assertInstanceOf(TabTranslatableComponent.class, tab);

        TabTranslatableComponent outer = (TabTranslatableComponent) tab;
        assertEquals("myserver.outer", outer.getKey());
        assertNull(outer.getFallback());
        assertEquals(2, outer.getArguments().size());

        assertInstanceOf(TabTranslatableComponent.class, outer.getArguments().get(0));
        TabTranslatableComponent inner = (TabTranslatableComponent) outer.getArguments().get(0);
        assertEquals("myserver.inner", inner.getKey());
        assertEquals(1, inner.getArguments().size());
        assertEquals("Nested", ((TabTextComponent) inner.getArguments().get(0)).getText());
        assertNotNull(inner.getArguments().get(0).getModifier().getColor());
        assertEquals(TabTextColor.GREEN.getRgb(), inner.getArguments().get(0).getModifier().getColor().getRgb());

        assertInstanceOf(TabTranslatableComponent.class, outer.getArguments().get(1));
        TabTranslatableComponent fallbackArg = (TabTranslatableComponent) outer.getArguments().get(1);
        assertEquals("myserver.missing", fallbackArg.getKey());
        assertEquals("Default", fallbackArg.getFallback());
        assertTrue(fallbackArg.getArguments().isEmpty());

        assertEquals(original, AdventureHook.convert(tab));
    }

    @Test
    void testPrimitiveTranslationArgumentsAndChildrenAndStyle() {
        TranslatableComponent original = Component.translatable(
                "myserver.stats",
                "Stats: %s / %s",
                TranslationArgument.numeric(99),
                TranslationArgument.bool(true)
        ).color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD).append(Component.text("!"));

        TabComponent tab = AdventureHook.convert(original);
        assertInstanceOf(TabTranslatableComponent.class, tab);

        TabTranslatableComponent translatable = (TabTranslatableComponent) tab;
        assertEquals("myserver.stats", translatable.getKey());
        assertEquals("Stats: %s / %s", translatable.getFallback());
        assertEquals(2, translatable.getArguments().size());
        assertEquals("99", ((TabTextComponent) translatable.getArguments().get(0)).getText());
        assertEquals("true", ((TabTextComponent) translatable.getArguments().get(1)).getText());
        assertNotNull(translatable.getModifier().getColor());
        assertEquals(TabTextColor.AQUA.getRgb(), translatable.getModifier().getColor().getRgb());
        assertEquals(Boolean.TRUE, translatable.getModifier().getBold());
        assertEquals(1, translatable.getExtra().size());
        assertEquals("!", ((TabTextComponent) translatable.getExtra().get(0)).getText());

        Component converted = AdventureHook.convert(tab);
        assertInstanceOf(TranslatableComponent.class, converted);
        TranslatableComponent convertedTranslatable = (TranslatableComponent) converted;
        assertEquals("myserver.stats", convertedTranslatable.key());
        assertEquals("Stats: %s / %s", convertedTranslatable.fallback());
        assertEquals(2, convertedTranslatable.arguments().size());
        assertEquals(Component.text("99"), convertedTranslatable.arguments().get(0).asComponent());
        assertEquals(Component.text("true"), convertedTranslatable.arguments().get(1).asComponent());
        assertEquals(NamedTextColor.AQUA, convertedTranslatable.color());
        assertEquals(TextDecoration.State.TRUE, convertedTranslatable.decoration(TextDecoration.BOLD));
        assertEquals(Collections.singletonList(Component.text("!")), convertedTranslatable.children());
    }

    @Test
    void testFactoryMethodsAndLegacyText() {
        TabTranslatableComponent keyOnly = TabComponent.translatable("myserver.key");
        assertEquals("myserver.key", keyOnly.getKey());
        assertNull(keyOnly.getFallback());
        assertTrue(keyOnly.getArguments().isEmpty());
        assertEquals("myserver.key", keyOnly.toLegacyText());

        TabTextComponent styledArg = new TabTextComponent("Steve", TabTextColor.DARK_AQUA);
        TabTranslatableComponent full = TabComponent.translatable(
                "myserver.welcome",
                "Welcome, %s!",
                Arrays.asList(styledArg)
        );
        TabStyle style = new TabStyle();
        style.setColor(TabTextColor.GRAY);
        style.setBold(true);
        full.setModifier(style);

        assertEquals("Welcome, %s!", full.toLegacyText());

        Component adventure = AdventureHook.convert(full);
        assertInstanceOf(TranslatableComponent.class, adventure);
        TranslatableComponent advTranslatable = (TranslatableComponent) adventure;
        assertEquals("myserver.welcome", advTranslatable.key());
        assertEquals("Welcome, %s!", advTranslatable.fallback());
        assertEquals(1, advTranslatable.arguments().size());
        assertEquals(Component.text("Steve", NamedTextColor.DARK_AQUA), advTranslatable.arguments().get(0).asComponent());
        assertEquals(NamedTextColor.GRAY, advTranslatable.color());
        assertEquals(TextDecoration.State.TRUE, advTranslatable.decoration(TextDecoration.BOLD));
    }

    private static TabTranslatableComponent findFirstTranslatable(TabComponent root) {
        if (root instanceof TabTranslatableComponent) {
            return (TabTranslatableComponent) root;
        }
        for (TabComponent extra : root.getExtra()) {
            TabTranslatableComponent found = findFirstTranslatable(extra);
            if (found != null) return found;
        }
        return null;
    }
}
