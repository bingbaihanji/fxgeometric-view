package com.bingbaihanji.gfv.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class I18nContextTest {

    @TempDir
    Path tempDir;

    // 验证默认语言与英文资源独立加载
    @Test
    void independentContextsLoadChineseAndEnglish() {
        I18nContext zh = I18nContext.of(Locale.SIMPLIFIED_CHINESE);
        assertEquals("就绪", zh.getString("status.ready"));
        assertEquals("表格: A",
                java.text.MessageFormat.format(zh.getString("stats.source.spreadsheet"), "A"));

        I18nContext en = I18nContext.of(Locale.US);
        assertEquals("Ready", en.getString("status.ready"));
        assertEquals("Spreadsheet: A", java.text.MessageFormat.format(
                en.getString("stats.source.spreadsheet"), "A"));
        assertEquals("missing.key", en.getString("missing.key"));
        assertFalse(zh.containsKey("missing.key"));
    }

    // 验证全局上下文语言切换会通知可刷新组件
    @Test
    void globalSwitchNotifiesRefreshables() {
        I18nUtil.switchLocale(Locale.SIMPLIFIED_CHINESE);
        assertEquals("就绪", I18nUtil.getString("status.ready"));
        AtomicInteger refreshCount = new AtomicInteger();
        I18nRefreshable refreshable = refreshCount::incrementAndGet;
        I18nUtil.addRefreshable(refreshable);
        try {
            I18nUtil.switchLocale(Locale.US);
            assertEquals("Ready", I18nUtil.getString("status.ready"));
            assertEquals("Spreadsheet: A",
                    I18nUtil.getString("stats.source.spreadsheet", "A"));
            assertEquals(1, refreshCount.get());

            I18nUtil.switchLocale(Locale.SIMPLIFIED_CHINESE);
            assertEquals("就绪", I18nUtil.getString("status.ready"));
            assertEquals("表格: A", I18nUtil.getString("stats.source.spreadsheet", "A"));
            assertEquals(2, refreshCount.get());
        } finally {
            I18nUtil.removeRefreshable(refreshable);
            I18nUtil.switchLocale(Locale.SIMPLIFIED_CHINESE);
        }
    }

    // 验证外部目录资源优先于 classpath 资源
    @Test
    void externalResourceOverridesClasspath() throws Exception {
        Path bundle = tempDir.resolve("gfv/i18n/gfv_en_US.properties");
        Files.createDirectories(bundle.getParent());
        Files.writeString(bundle, "status.ready=External Ready\n", StandardCharsets.UTF_8);
        String oldDir = System.getProperty(I18nContext.SYS_PROP_DIR);
        System.setProperty(I18nContext.SYS_PROP_DIR, tempDir.toString());
        try {
            I18nContext en = I18nContext.of(Locale.US);
            assertEquals("External Ready", en.getString("status.ready"));
            assertTrue(en.containsKey("status.ready"));
        } finally {
            if (oldDir == null) {
                System.clearProperty(I18nContext.SYS_PROP_DIR);
            } else {
                System.setProperty(I18nContext.SYS_PROP_DIR, oldDir);
            }
        }
    }
}
