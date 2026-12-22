package com.bingbaihanji.gfv.plugin;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.bingbaihanji.gfv.GeoFunVisApplication;

/**
 * 解析 GFV 插件目录的工具类.
 * <p>
 * 优先级: 系统属性 {@code gfv.plugins.dir} &gt; fat JAR 同目录 plugins &gt; 开发模式项目根目录 bin/plugins.
 */
public final class GfvPluginPaths {

    // 可通过系统属性覆盖插件目录
    public static final String PLUGINS_DIR_PROPERTY = "gfv.plugins.dir";

    // 日志记录器
    private static final System.Logger LOGGER = System.getLogger(GfvPluginPaths.class.getName());

    // 工具类禁止实例化
    private GfvPluginPaths() {
        throw new AssertionError("No instances");
    }

    /**
     * 解析插件目录绝对路径, 不会自动创建目录.
     *
     * @return 插件目录路径
     */
    public static Path resolvePluginsDir() {
        String override = System.getProperty(PLUGINS_DIR_PROPERTY);
        if (override != null && !override.isBlank()) {
            return Paths.get(override.trim()).toAbsolutePath().normalize();
        }
        try {
            URL location = GeoFunVisApplication.class.getProtectionDomain().getCodeSource().getLocation();
            if (location != null) {
                Path path = Paths.get(location.toURI()).toAbsolutePath().normalize();
                // fat JAR 运行时, 插件目录与 JAR 位于同一父目录
                if (Files.isRegularFile(path) && path.getFileName().toString().endsWith(".jar")) {
                    return path.getParent().resolve("plugins").normalize();
                }
                Path dir = Files.isDirectory(path) ? path : path.getParent();
                Path projectRoot = findProjectRoot(dir);
                if (projectRoot != null) {
                    return projectRoot.resolve("bin").resolve("plugins").normalize();
                }
                if (dir != null) {
                    return dir.resolve("plugins").normalize();
                }
            }
        } catch (URISyntaxException | RuntimeException e) {
            LOGGER.log(System.Logger.Level.WARNING, "Failed to resolve plugins directory from code source", e);
        }
        return Paths.get("plugins").toAbsolutePath().normalize();
    }

    /**
     * 从启动路径向上查找 GeoFunVis 项目根目录.
     *
     * @param start 起始目录
     * @return 项目根目录, 未找到返回 null
     */
    private static Path findProjectRoot(Path start) {
        Path current = start;
        for (int depth = 0; current != null && depth < 8; depth++, current = current.getParent()) {
            if (Files.isRegularFile(current.resolve("pom.xml"))
                    && Files.isDirectory(current.resolve("gfv-desktop"))
                    && Files.isDirectory(current.resolve("geo-canvas-javafx"))) {
                return current;
            }
        }
        return null;
    }
}
