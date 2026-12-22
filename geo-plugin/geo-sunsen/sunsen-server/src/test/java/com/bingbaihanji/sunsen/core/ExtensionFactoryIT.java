package com.bingbaihanji.sunsen.core;

import com.bingbaihanji.sunsen.api.PluginLoadException;
import com.bingbaihanji.sunsen.api.PluginState;
import com.bingbaihanji.sunsen.core.test.ext.ContextAwareExtension;
import com.bingbaihanji.sunsen.core.test.ext.InjectedExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 扩展实例工厂与上下文注入测试
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class ExtensionFactoryIT {

    @TempDir
    static Path tempDir;

    static Path contextAwareJar;
    static Path customFactoryJar;

    Path pluginsDir;
    DefaultPluginManager manager;

    @BeforeAll
    static void setUpAll() throws Exception {
        Path fixtureDir = tempDir.resolve("fixtures");
        Files.createDirectories(fixtureDir);
        Path srcDir = Path.of("src/test/resources/test-plugins");
        contextAwareJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-context-aware"), fixtureDir);
        customFactoryJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-custom-factory"), fixtureDir);
    }

    @BeforeEach
    void setUp() throws Exception {
        pluginsDir = tempDir.resolve("extension-factory-" + System.nanoTime());
        Files.createDirectories(pluginsDir);
        manager = new DefaultPluginManager();
        manager.setPluginsDir(pluginsDir);
    }

    @AfterEach
    void tearDown() {
        if (manager != null) {
            try {
                manager.unloadPlugins();
            } catch (Exception ignored) {
            }
            manager = null;
        }
    }

    @Test
    void testDefaultFactoryInjectsPluginContextForSingletonAndPrototype() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.contextaware";
        Files.copy(contextAwareJar, pluginsDir.resolve("plugin-context-aware.jar"));
        manager.loadPlugins();
        manager.startPlugins();
        assertEquals(PluginState.ACTIVE, manager.getPluginState(pluginId));

        List<ContextAwareExtension> first = manager.getExtensions(ContextAwareExtension.class);
        assertEquals(2, first.size());
        assertEquals(pluginId + "|-ctx", first.get(0).contextInfo());
        assertEquals("proto:" + pluginId + "|-ctx", first.get(1).contextInfo());

        List<ContextAwareExtension> second = manager.getExtensions(ContextAwareExtension.class);
        assertEquals(2, second.size());
        assertSame(first.get(0), second.get(0), "singleton extension should reuse instance");
        assertNotSame(first.get(1), second.get(1), "prototype extension should be recreated");
        assertEquals("proto:" + pluginId + "|-ctx", second.get(1).contextInfo());
    }

    @Test
    void testCustomFactoryCreatesExtensionWithoutNoArgConstructor() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.customfactory";
        Files.copy(customFactoryJar, pluginsDir.resolve("plugin-custom-factory.jar"));

        manager.setExtensionFactory((extensionClass, pluginContext) -> {
            if (extensionClass.getName().endsWith("InjectedGreeting")) {
                Constructor<?> ctor = extensionClass.getDeclaredConstructor(String.class);
                ctor.setAccessible(true);
                return ctor.newInstance(pluginContext.getProperty("injected.value"));
            }
            return new DefaultExtensionFactory().create(extensionClass, pluginContext);
        });

        manager.loadPlugins();
        manager.startPlugins();
        assertEquals(PluginState.ACTIVE, manager.getPluginState(pluginId));

        List<InjectedExtension> extensions = manager.getExtensions(InjectedExtension.class);
        assertEquals(1, extensions.size());
        assertEquals("from-factory", extensions.get(0).value());
    }

    @Test
    void testFactoryFailureFailsPluginLoadCleanly() throws Exception {
        Files.copy(contextAwareJar, pluginsDir.resolve("plugin-context-aware.jar"));
        manager.setExtensionFactory((extensionClass, pluginContext) -> {
            throw new IllegalStateException("factory failure");
        });

        List<com.bingbaihanji.sunsen.api.PluginLoadError> errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty());
        assertTrue(manager.getExtensions(ContextAwareExtension.class).isEmpty());
        assertEquals(PluginState.FAILED,
                manager.getPluginState("com.bingbaihanji.sunsen.core.test.contextaware"));
        assertThrows(PluginLoadException.class, () -> manager.startPlugin("com.bingbaihanji.sunsen.core.test.contextaware"));
    }

    @Test
    void testFactoryResultValidationAndResetToDefault() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.contextaware";
        Files.copy(contextAwareJar, pluginsDir.resolve("plugin-context-aware.jar"));

        manager.setExtensionFactory((extensionClass, pluginContext) -> null);
        List<com.bingbaihanji.sunsen.api.PluginLoadError> errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty(), "null factory result must be rejected");
        assertTrue(manager.getExtensions(ContextAwareExtension.class).isEmpty());
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isEmpty());

        manager.setExtensionFactory((extensionClass, pluginContext) -> "not-an-extension");
        errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty(), "wrong-type factory result must be rejected");
        assertTrue(manager.getExtensions(ContextAwareExtension.class).isEmpty());
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));

        manager.setExtensionFactory(null);
        manager.unloadPlugin(pluginId);
        assertNull(manager.getPluginState(pluginId));
        List<com.bingbaihanji.sunsen.api.PluginLoadError> retryErrors = manager.loadPluginsWithResult();
        assertTrue(retryErrors.isEmpty());
        assertEquals(PluginState.LOADED, manager.getPluginState(pluginId));
        assertEquals(2, manager.getExtensions(ContextAwareExtension.class).size());
    }

    @Test
    void testPrototypeFactoryFailureIsDeferredToRetrieval() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.contextaware";
        Files.copy(contextAwareJar, pluginsDir.resolve("plugin-context-aware.jar"));
        DefaultExtensionFactory delegate = new DefaultExtensionFactory();
        manager.setExtensionFactory((extensionClass, pluginContext) -> {
            if (extensionClass.getName().contains("Prototype")) {
                throw new IllegalStateException("prototype factory failure");
            }
            return delegate.create(extensionClass, pluginContext);
        });

        List<com.bingbaihanji.sunsen.api.PluginLoadError> errors = manager.loadPluginsWithResult();
        assertTrue(errors.isEmpty(), "singleton creation should succeed at load time");
        assertEquals(PluginState.LOADED, manager.getPluginState(pluginId));
        assertThrows(RuntimeException.class, () -> manager.getExtensions(ContextAwareExtension.class));
    }
}
