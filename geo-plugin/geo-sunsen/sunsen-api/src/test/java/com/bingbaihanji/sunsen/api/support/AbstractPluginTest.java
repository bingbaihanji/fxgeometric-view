package com.bingbaihanji.sunsen.api.support;

import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.PluginDescriptor;
import com.bingbaihanji.sunsen.api.PluginPermissionException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AbstractPluginTest {

    private StubPluginContext context(Set<String> permissions) {
        PluginDescriptor descriptor = new PluginDescriptor(
                "test.plugin", "Test", "", "1.0.0", "1.1", "Main",
                List.of("test.plugin"), List.of(), permissions, Map.of()
        );
        return new StubPluginContext(descriptor, Path.of("."));
    }

    @Test
    void onInitInvokesOnInitializedAndDestroyManagesResourcesLifo() {
        TestPlugin plugin = new TestPlugin();
        List<String> closed = new ArrayList<>();
        plugin.resourcesToManage = List.of(
                new NamedCloseable("first", closed),
                new NamedCloseable("second", closed)
        );
        PluginContext ctx = context(Set.of("test:perm"));
        plugin.onInit(ctx);
        assertTrue(plugin.initialized);
        assertSame(ctx, plugin.exposedContext());

        plugin.onDestroy();
        assertEquals(List.of("second", "first"), closed);
        assertNull(plugin.exposedContext());
    }

    @Test
    void requirePermissionThrowsWhenMissing() {
        TestPlugin plugin = new TestPlugin();
        plugin.requirePermissionOnInit = false;
        plugin.onInit(context(Set.of()));
        assertThrows(PluginPermissionException.class, plugin::checkPermission);
    }

    static class TestPlugin extends AbstractPlugin {
        boolean initialized;
        boolean requirePermissionOnInit = true;
        List<AutoCloseable> resourcesToManage = List.of();

        @Override
        protected void onInitialized() {
            initialized = true;
            if (requirePermissionOnInit) {
                requirePermission("test:perm");
            }
            for (AutoCloseable resource : resourcesToManage) {
                manage(resource);
            }
        }

        PluginContext exposedContext() {
            return context();
        }

        void checkPermission() {
            requirePermission("test:perm");
        }
    }

    static class NamedCloseable implements AutoCloseable {
        private final String name;
        private final List<String> closed;

        NamedCloseable(String name, List<String> closed) {
            this.name = name;
            this.closed = closed;
        }

        @Override
        public void close() {
            closed.add(name);
        }
    }
}
