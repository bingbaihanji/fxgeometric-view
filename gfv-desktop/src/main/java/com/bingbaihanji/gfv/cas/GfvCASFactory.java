package com.bingbaihanji.gfv.cas;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.bingbaihanji.geo.common.cas.CASparser;
import com.bingbaihanji.geo.common.factories.CASFactory;
import com.bingbaihanji.geo.common.jre.cas.giac.CASgiacJre;
import com.bingbaihanji.geo.common.kernel.CASGenericInterface;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.util.debug.Log;

/**
 * GFV 的 Giac CAS 工厂：从 classpath 的 natives jar 中提取 javagiac 动态库并加载，
 * 再返回基于 {@link CASgiacJre} 的 Giac 引擎实例。
 */
public final class GfvCASFactory extends CASFactory {

    private static boolean loadAttempted;
    private static boolean nativeLoaded;

    public GfvCASFactory() {
        ensureNativeLoaded();
    }

    private static synchronized void ensureNativeLoaded() {
        if (loadAttempted) {
            return;
        }
        loadAttempted = true;
        try {
            String file = nativeFileName();
            try (InputStream in = openNative(file)) {
                if (in != null) {
                    String suffix = file.substring(file.lastIndexOf('.'));
                    File temp = File.createTempFile("gfv_giac_", suffix);
                    temp.deleteOnExit();
                    try (FileOutputStream out = new FileOutputStream(temp)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            out.write(buf, 0, n);
                        }
                    }
                    System.load(temp.getAbsolutePath());
                    nativeLoaded = true;
                    Log.debug("Loaded Giac native library from classpath: " + file);
                }
            }
            if (!nativeLoaded) {
                String lib = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")
                        ? "javagiac64" : "javagiac64";
                System.loadLibrary(lib);
                nativeLoaded = true;
            }
            if (nativeLoaded) {
                App.setCASVersionString("Giac/JNI");
            }
        } catch (Throwable t) {
            Log.debug(t);
            Log.debug("Giac native library load failed: " + t.getMessage());
        }
    }

    private static InputStream openNative(String file) throws IOException {
        String resource = "/com/bingbaihanji/gfv/cas/natives/" + file;
        InputStream own = GfvCASFactory.class.getResourceAsStream(resource);
        if (own != null) {
            return own;
        }
        InputStream in = ClassLoader.getSystemResourceAsStream(file);
        if (in != null) {
            return in;
        }
        ClassLoader cl = GfvCASFactory.class.getClassLoader();
        if (cl != null) {
            in = cl.getResourceAsStream(file);
            if (in != null) {
                return in;
            }
        }
        ClassLoader ctx = Thread.currentThread().getContextClassLoader();
        if (ctx != null) {
            in = ctx.getResourceAsStream(file);
            if (in != null) {
                return in;
            }
        }
        String cp = System.getProperty("java.class.path", "");
        for (String entry : cp.split(File.pathSeparator)) {
            String lower = entry.toLowerCase(Locale.ROOT);
            if (lower.contains("javagiac") && lower.endsWith(".jar") && new File(entry).isFile()) {
                try (ZipFile zip = new ZipFile(entry)) {
                    ZipEntry ze = zip.getEntry(file);
                    if (ze != null) {
                        byte[] bytes = zip.getInputStream(ze).readAllBytes();
                        return new ByteArrayInputStream(bytes);
                    }
                }
            }
        }
        Log.debug("Giac native resource not found: " + file);
        return null;
    }

    private static String nativeFileName() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return "javagiac64.dll";
        }
        if (os.contains("mac")) {
            return arch.contains("aarch64") || arch.contains("arm64")
                    ? "libjavagiac-arm64.jnilib" : "libjavagiac.jnilib";
        }
        return "libjavagiac64.so";
    }

    public static boolean isNativeLoaded() {
        return nativeLoaded;
    }

    @Override
    public CASGenericInterface newGiac(CASparser parser, Kernel kernel) {
        ensureNativeLoaded();
        return new CASgiacJre(parser) {
            @Override
            protected boolean useThread() {
                return true;
            }
        };
    }
}
