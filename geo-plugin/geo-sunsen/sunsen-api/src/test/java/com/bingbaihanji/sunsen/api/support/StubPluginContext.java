package com.bingbaihanji.sunsen.api.support;

import com.bingbaihanji.sunsen.api.ExtensionInfo;
import com.bingbaihanji.sunsen.api.PluginContext;
import com.bingbaihanji.sunsen.api.PluginDescriptor;
import com.bingbaihanji.sunsen.api.PluginManager;
import com.bingbaihanji.sunsen.api.event.PluginEvent;
import com.bingbaihanji.sunsen.api.event.PluginEventListener;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadFactory;

/**
 * sunsen-api 测试用的最小 PluginContext 桩实现
 */
class StubPluginContext implements PluginContext {

    final Map<String, String> properties = new HashMap<>();
    final PluginDescriptor descriptor;
    final Path workDir;

    StubPluginContext(PluginDescriptor descriptor, Path workDir) {
        this.descriptor = descriptor;
        this.workDir = workDir;
    }

    @Override
    public PluginDescriptor getDescriptor() {
        return descriptor;
    }

    @Override
    public Path getPluginWorkDir() {
        return workDir;
    }

    @Override
    public String getProperty(String key) {
        return properties.get(key);
    }

    @Override
    public String getProperty(String key, String defaultValue) {
        return properties.containsKey(key) ? properties.get(key) : defaultValue;
    }

    @Override
    public void reloadConfig() {
    }

    @Override
    public <T> List<T> getExtensions(Class<T> extensionPoint) {
        return List.of();
    }

    @Override
    public <T> List<ExtensionInfo> getExtensionInfos(Class<T> extensionPoint) {
        return List.of();
    }

    @Override
    public void publishEvent(PluginEvent event) {
    }

    @Override
    public <T extends PluginEvent> void subscribe(Class<T> eventType, PluginEventListener<T> listener) {
    }

    @Override
    public <T extends PluginEvent> void unsubscribe(Class<T> eventType, PluginEventListener<T> listener) {
    }

    @Override
    public PluginManager getPluginManager() {
        throw new UnsupportedOperationException("stub");
    }

    @Override
    public ThreadFactory getThreadFactory() {
        return Thread::new;
    }

    @Override
    public <T> Optional<T> getExtension(Class<T> extensionPoint, String extensionId) {
        return Optional.empty();
    }
}
