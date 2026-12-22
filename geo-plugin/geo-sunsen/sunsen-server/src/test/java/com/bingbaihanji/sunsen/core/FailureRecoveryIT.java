package com.bingbaihanji.sunsen.core;

import com.bingbaihanji.sunsen.api.ExtensionRegistrar;
import com.bingbaihanji.sunsen.api.PluginLoadError;
import com.bingbaihanji.sunsen.api.PluginLoadException;
import com.bingbaihanji.sunsen.api.PluginState;
import com.bingbaihanji.sunsen.core.test.ext.GreetingExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 失败恢复场景回归测试
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class FailureRecoveryIT {

    @TempDir
    static Path tempDir;

    static Path helloJar;
    static Path brokenJar;
    static Path failingJar;
    static Path registerFailJar;

    Path pluginsDir;
    DefaultPluginManager manager;

    @BeforeAll
    static void setUpAll() throws Exception {
        Path fixtureDir = tempDir.resolve("fixtures");
        Files.createDirectories(fixtureDir);
        Path srcDir = Path.of("src/test/resources/test-plugins");
        helloJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-hello"), fixtureDir);
        brokenJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-broken"), fixtureDir);
        failingJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-failing-init"), fixtureDir);
        registerFailJar = TestPluginPackager.packagePlugin(srcDir.resolve("plugin-register-fail"), fixtureDir);
    }

    @BeforeEach
    void setUp() throws Exception {
        pluginsDir = tempDir.resolve("failure-recovery-" + System.nanoTime());
        Files.createDirectories(pluginsDir);
        manager = new DefaultPluginManager();
        manager.setPluginsDir(pluginsDir);
        System.clearProperty("sunsen.test.failOnInit");
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("sunsen.test.failOnInit");
        if (manager != null) {
            try {
                manager.unloadPlugins();
            } catch (Exception ignored) {
            }
            manager = null;
        }
    }

    @Test
    void testBatchLoadFailureCanRetryAfterFixingJar() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.hello";
        Path target = pluginsDir.resolve("plugin-hello.jar");
        Files.copy(brokenJar, target);

        List<PluginLoadError> errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty(), "first load should fail for broken jar");
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isEmpty());

        Files.delete(target);
        Files.copy(helloJar, target);

        errors = manager.loadPluginsWithResult();
        assertTrue(errors.isEmpty(), "fixed jar should load without being skipped as duplicate state");
        assertEquals(PluginState.LOADED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isPresent());
    }

    @Test
    void testSamePathReloadFailureLeavesRetryableOrphanFailed() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.failing";
        Path jar = pluginsDir.resolve("plugin-failing.jar");
        Files.copy(failingJar, jar);

        manager.loadPlugin(jar);
        assertEquals(PluginState.LOADED, manager.getPluginState(pluginId));

        System.setProperty("sunsen.test.failOnInit", "true");
        try {
            assertThrows(PluginLoadException.class, () -> manager.reloadPlugin(pluginId, jar));
        } finally {
            System.clearProperty("sunsen.test.failOnInit");
        }
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isEmpty(), "same-path failure should leave orphan FAILED");

        manager.loadPlugin(jar);
        assertEquals(PluginState.LOADED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isPresent());

        System.setProperty("sunsen.test.failOnInit", "true");
        try {
            assertThrows(PluginLoadException.class, () -> manager.reloadPlugin(pluginId, jar));
        } finally {
            System.clearProperty("sunsen.test.failOnInit");
        }
        manager.unloadPlugin(pluginId);
        assertNull(manager.getPluginState(pluginId), "unloadPlugin should clear orphan FAILED state");
    }

    @Test
    void testOnInitFailureCleansPartialInstanceAndInterruptsThreadGroup() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.failing";
        Path jar = pluginsDir.resolve("plugin-failing.jar");
        Files.copy(failingJar, jar);
        System.setProperty("sunsen.test.failOnInit", "true");

        List<PluginLoadError> errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty());
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isEmpty());

        Path workDir = pluginsDir.resolve(pluginId);
        Path destroyed = workDir.resolve("destroyed.marker");
        Path interrupted = workDir.resolve("interrupted.marker");
        long deadline = System.currentTimeMillis() + 3_000;
        while ((!Files.exists(destroyed) || !Files.exists(interrupted))
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
        }
        assertTrue(Files.exists(destroyed), "onInit failure should invoke onDestroy on partial instance");
        assertTrue(Files.exists(interrupted), "onInit failure should interrupt plugin ThreadGroup");
        assertDoesNotThrow(() -> Files.delete(jar), "failed load should close ClassLoader");

        manager.unloadPlugin(pluginId);
        assertNull(manager.getPluginState(pluginId));
    }

    @Test
    void testExtensionRegistrationFailureCleansPartialExtensionsAndClassLoader() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.registerfail";
        Path jar = pluginsDir.resolve("plugin-register.jar");
        Files.copy(registerFailJar, jar);

        AtomicInteger created = new AtomicInteger();
        manager.setExtensionRegistrar(new ExtensionRegistrar() {
            @Override
            public void afterExtensionCreated(Object extensionInstance, Class<?> extensionPointType) {
                if (created.incrementAndGet() == 2) {
                    throw new IllegalStateException("forced registrar failure");
                }
            }
        });

        List<PluginLoadError> errors = manager.loadPluginsWithResult();
        assertFalse(errors.isEmpty());
        assertTrue(manager.getExtensions(GreetingExtension.class).isEmpty(),
                "already registered extensions must be cleaned after failure");
        assertTrue(manager.getPlugin(pluginId).isEmpty());
        assertEquals(PluginState.FAILED, manager.getPluginState(pluginId));
        assertDoesNotThrow(() -> Files.delete(jar), "failed registration should close ClassLoader");
    }

    @Test
    void testInstallPluginDuplicateIdDoesNotUnloadExistingPlugin() throws Exception {
        String pluginId = "com.bingbaihanji.sunsen.core.test.hello";
        Files.copy(helloJar, pluginsDir.resolve("plugin-hello.jar"));
        manager.loadPlugins();
        manager.startPlugins();
        assertEquals(PluginState.ACTIVE, manager.getPluginState(pluginId));

        Path staging = tempDir.resolve("install-duplicate-" + System.nanoTime());
        Files.createDirectories(staging);
        Path external = staging.resolve("plugin-external.jar");
        Files.copy(helloJar, external);

        assertThrows(PluginLoadException.class, () -> manager.installPlugin(external));
        assertEquals(PluginState.ACTIVE, manager.getPluginState(pluginId));
        assertTrue(manager.getPlugin(pluginId).isPresent());
        assertFalse(Files.exists(pluginsDir.resolve("plugin-external.jar")));
    }

    @Test
    void testInstallPluginCorruptedSourceLeavesNoResidue() throws Exception {
        Files.copy(helloJar, pluginsDir.resolve("plugin-hello.jar"));
        Path badSource = tempDir.resolve("bad-install-" + System.nanoTime() + ".jar");
        Files.write(badSource, new byte[]{0, 1, 2, 3});

        assertThrows(PluginLoadException.class, () -> manager.installPlugin(badSource));
        assertFalse(Files.exists(pluginsDir.resolve(badSource.getFileName())));
    }

    @Test
    void testInstallPluginRejectsExistingDestinationFile() throws Exception {
        Path existing = pluginsDir.resolve("plugin-hello.jar");
        byte[] original = new byte[]{9, 8, 7};
        Files.write(existing, original);

        Path staging = tempDir.resolve("install-collision-" + System.nanoTime());
        Files.createDirectories(staging);
        Path source = staging.resolve("plugin-hello.jar");
        Files.copy(helloJar, source);

        assertThrows(PluginLoadException.class, () -> manager.installPlugin(source));
        assertArrayEquals(original, Files.readAllBytes(existing), "existing file must not be overwritten");
    }
}
