package com.bingbaihanji.sunsen.api.support;

import com.bingbaihanji.sunsen.api.PluginDescriptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PluginPropertiesTest {

    StubPluginContext context;
    PluginProperties props;

    @BeforeEach
    void setUp() {
        PluginDescriptor descriptor = new PluginDescriptor(
                "test.plugin", "Test", "", "1.0.0", "1.1", "Main",
                List.of("test.plugin"), List.of(), Set.of(), Map.of()
        );
        context = new StubPluginContext(descriptor, Path.of("."));
        props = PluginProperties.of(context);
    }

    @Test
    void getStringDistinguishesEmptyFromMissing() {
        context.properties.put("empty", "");
        assertEquals("", props.getString("empty", "default"));
        assertEquals("default", props.getString("missing", "default"));
        assertNull(props.getString("missing"));
    }

    @Test
    void typedGettersFallbackOnBlankOrInvalid() {
        context.properties.put("num", " 42 ");
        context.properties.put("blank", "  ");
        context.properties.put("bad", "abc");
        assertEquals(42, props.getInt("num", 0));
        assertEquals(7, props.getInt("blank", 7));
        assertEquals(7, props.getInt("bad", 7));
        assertEquals(7, props.getInt("missing", 7));

        context.properties.put("flag", "TRUE");
        context.properties.put("noFlag", "yes");
        assertTrue(props.getBoolean("flag", false));
        assertTrue(props.getBoolean("noFlag", true));
        assertFalse(props.getBoolean("noFlag", false));
    }

    @Test
    void getEnumIsCaseInsensitiveWithLocaleRoot() {
        Locale previous = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            context.properties.put("level", "info");
            assertEquals(LogLevel.INFO, props.getEnum("level", LogLevel.class, LogLevel.DEBUG));
            context.properties.put("bad", "unknown");
            assertEquals(LogLevel.DEBUG, props.getEnum("bad", LogLevel.class, LogLevel.DEBUG));
            assertEquals(LogLevel.DEBUG, props.getEnum("missing", LogLevel.class, LogLevel.DEBUG));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void getListSplitsTrimsAndFiltersEmptyItems() {
        context.properties.put("items", " a, ,b , ");
        assertEquals(List.of("a", "b"), props.getList("items"));
        assertEquals(List.of("a", "b"), props.getList("items", ","));
        assertEquals(List.of(), props.getList("missing"));
    }

    @Test
    void requireTrimsAndRejectsBlank() {
        context.properties.put("key", " value ");
        assertEquals("value", props.require("key"));
        context.properties.put("blank", "   ");
        assertThrows(IllegalStateException.class, () -> props.require("blank"));
        assertThrows(IllegalStateException.class, () -> props.require("missing"));
    }

    @Test
    void containsTreatsEmptyStringAsPresent() {
        context.properties.put("empty", "");
        assertTrue(props.contains("empty"));
        assertFalse(props.contains("missing"));
    }

    enum LogLevel {
        DEBUG, INFO, WARN, ERROR
    }
}
