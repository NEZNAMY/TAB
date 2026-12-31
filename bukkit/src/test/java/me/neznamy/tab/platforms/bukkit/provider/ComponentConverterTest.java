package me.neznamy.tab.platforms.bukkit.provider;

import me.neznamy.tab.shared.chat.TabStyle;
import me.neznamy.tab.shared.chat.TabTextColor;
import me.neznamy.tab.shared.chat.component.TabComponent;
import me.neznamy.tab.shared.chat.component.object.TabAtlasSprite;
import me.neznamy.tab.shared.chat.component.object.TabPlayerSprite;
import me.neznamy.tab.shared.hook.MiniMessageHook;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ComponentConverterTest {

    private static final class TestNode {
        final String type;
        final String value;
        @Nullable final String fallback;
        final Object[] args;
        TabStyle style;
        final List<TestNode> siblings = new ArrayList<>();

        TestNode(String type, String value, @Nullable String fallback, Object[] args) {
            this.type = type;
            this.value = value;
            this.fallback = fallback;
            this.args = args;
        }
    }

    private static final class RecordingConverter extends ComponentConverter<TestNode> {

        @Override
        @NotNull
        public TestNode newTextComponent(@NotNull String text) {
            return new TestNode("text", text, null, new Object[0]);
        }

        @Override
        @NotNull
        public TestNode newTranslatableComponent(@NotNull String key, @Nullable String fallback, @NotNull Object[] args) {
            return new TestNode("translatable", key, fallback, args);
        }

        @Override
        @NotNull
        public TestNode newKeybindComponent(@NotNull String keybind) {
            return new TestNode("keybind", keybind, null, new Object[0]);
        }

        @Override
        @NotNull
        public TestNode newObjectComponent(@NotNull TabAtlasSprite sprite) {
            return new TestNode("atlas", sprite.getAtlas() + ":" + sprite.getSprite(), null, new Object[0]);
        }

        @Override
        @NotNull
        public TestNode newObjectComponent(@NotNull TabPlayerSprite sprite) {
            return new TestNode("player", String.valueOf(sprite.getName()), null, new Object[0]);
        }

        @Override
        public void applyStyle(@NotNull TestNode nmsComponent, @NotNull TabStyle style) {
            nmsComponent.style = style;
        }

        @Override
        public void addSibling(@NotNull TestNode parent, @NotNull TestNode child) {
            parent.siblings.add(child);
        }
    }

    private final RecordingConverter converter = new RecordingConverter();

    @Test
    void testIssue1752MiniMessageConversionPreservesArgsAndStyle() {
        TabComponent tab = MiniMessageHook.parseText(
                "<gray><bold>>> <lang:myserver.tab.welcome:'<dark_aqua>Steve</dark_aqua>'> <<</bold></gray>"
        );
        assertNotNull(tab);

        TestNode root = converter.convert(tab);
        assertNotNull(root.style.getColor());
        assertEquals(TabTextColor.GRAY.getRgb(), root.style.getColor().getRgb());
        assertEquals(Boolean.TRUE, root.style.getBold());

        TestNode translatable = findFirstTranslatable(root);
        assertNotNull(translatable);
        assertEquals("myserver.tab.welcome", translatable.value);
        assertNull(translatable.fallback);
        assertEquals(1, translatable.args.length);

        TestNode arg = (TestNode) translatable.args[0];
        assertEquals("text", arg.type);
        assertEquals("Steve", arg.value);
        assertNotNull(arg.style.getColor());
        assertEquals(TabTextColor.DARK_AQUA.getRgb(), arg.style.getColor().getRgb());
        assertNull(arg.style.getBold());
    }

    @Test
    void testFallbackAndNestedTranslatableArgsConversion() {
        TabComponent tab = MiniMessageHook.parseText(
                "<lang_or:myserver.outer:'Outer %s %s':'<lang:myserver.inner:\\'<green>Nested</green>\\'>':'<red>Two</red>'>"
        );
        assertNotNull(tab);

        TestNode outer = converter.convert(tab);
        assertEquals("translatable", outer.type);
        assertEquals("myserver.outer", outer.value);
        assertEquals("Outer %s %s", outer.fallback);
        assertEquals(2, outer.args.length);

        TestNode inner = (TestNode) outer.args[0];
        assertEquals("translatable", inner.type);
        assertEquals("myserver.inner", inner.value);
        assertNull(inner.fallback);
        assertEquals(1, inner.args.length);

        TestNode nestedText = (TestNode) inner.args[0];
        assertEquals("text", nestedText.type);
        assertEquals("Nested", nestedText.value);
        assertNotNull(nestedText.style.getColor());
        assertEquals(TabTextColor.GREEN.getRgb(), nestedText.style.getColor().getRgb());

        TestNode second = (TestNode) outer.args[1];
        assertEquals("text", second.type);
        assertEquals("Two", second.value);
        assertNotNull(second.style.getColor());
        assertEquals(TabTextColor.RED.getRgb(), second.style.getColor().getRgb());
    }

    @Test
    void testTranslatableWithoutArgumentsPassesEmptyArray() {
        TabComponent tab = TabComponent.translatable("myserver.simple");
        TestNode node = converter.convert(tab);
        assertEquals("translatable", node.type);
        assertEquals("myserver.simple", node.value);
        assertNull(node.fallback);
        assertEquals(0, node.args.length);
    }

    private static TestNode findFirstTranslatable(TestNode root) {
        if ("translatable".equals(root.type)) {
            return root;
        }
        for (TestNode sibling : root.siblings) {
            TestNode found = findFirstTranslatable(sibling);
            if (found != null) return found;
        }
        return null;
    }
}
