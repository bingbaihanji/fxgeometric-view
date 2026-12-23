package com.bingbaihanji.gfv.smoke;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.bingbaihanji.geo.javafx.image.FxPngEncoder;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

/**
 * GFV 冒烟测试共享上下文.
 * <p>
 * 持有应用/主窗口/GUI 管理器/输入文件/输出文件与全部检查标志, 并提供日志输出,
 * 快照保存, 像素统计, ZIP 校验与文件读取等通用辅助能力.
 */
final class GfvSmokeContext {

    /** 应用实例. */
    final GfvApp app;

    /** 主窗口. */
    final GfvFrame frame;

    /** GUI 管理器. */
    final GfvGuiManager gui;

    /** 冒烟输入 .ggb 文件. */
    final File input;

    /** 往返保存输出文件. */
    final File out;

    /** 日志输出回调, 保持由 GfvSmokeRunner 统一写标准输出. */
    private final Consumer<String> logger;

    /** 输入文件是否成功加载. */
    boolean loaded;

    /** 初始语言是否为中文. */
    boolean defaultZh;

    /** 初始构造对象数量. */
    int objectCount;

    /** 2D 视图是否完成首次绘制. */
    boolean painted;

    /** 面板/菜单/工具栏基础布局检查是否通过. */
    boolean panelsOk;

    /** 主菜单数量. */
    int menuCount;

    /** 工具栏模式按钮数量. */
    int toolCount;

    /** 代数区行数. */
    int algebraRows;

    /** 输入栏命令创建对象检查是否通过. */
    boolean commandOk;

    /** 撤销命令检查是否通过. */
    boolean undoOk;

    /** 重做命令检查是否通过. */
    boolean redoOk;

    /** 工具栏模式切换检查是否通过. */
    boolean modeOk;

    /** 右键菜单构建与关闭检查是否通过. */
    boolean popupOk;

    /** 对象属性对话框检查是否通过. */
    boolean propsOk;

    /** 应用设置对话框检查是否通过. */
    boolean settingsOk;

    /** 高级设置对话框检查是否通过. */
    boolean advancedOk;

    /** 布局设置面板检查是否通过. */
    boolean layoutOk;

    /** 预设设置面板检查是否通过. */
    boolean defaultsOk;

    /** 代数区设置面板检查是否通过. */
    boolean algebraSettingsOk;

    /** 数字输入对话框检查是否通过. */
    boolean inputDialogOk;

    /** 往返文件保存是否成功. */
    boolean saved;

    /** 滑块/数值对象输入检查是否通过. */
    boolean sliderOk;

    /** 输入帮助面板检查是否通过. */
    boolean helpOk;

    /** 公式编辑器 MathField 检查是否通过. */
    boolean mathFieldOk;

    /** Tools 菜单对话框检查是否通过. */
    boolean toolsOk;

    /** 2D 样式栏点捕捉检查是否通过. */
    boolean stylebarOk;

    /** 多语言切换检查是否通过. */
    boolean languageOk;

    /** 偏好设置保存/加载往返检查是否通过. */
    boolean prefsOk;

    /** 表格扩展视图检查是否通过. */
    boolean sheetOk;

    /** 构图协议扩展视图与断点检查是否通过. */
    boolean consprotOk;

    /** CAS 扩展视图检查是否通过. */
    boolean casOk;

    /** 概率计算器检查是否通过. */
    boolean probOk;

    /** 数据分析检查是否通过. */
    boolean statsOk;

    /** 虚拟键盘检查是否通过. */
    boolean keyboardOk;

    /** 脚本与 GgbAPI 检查是否通过. */
    boolean scriptOk;

    /** PNG/SVG/PDF 导出检查是否通过. */
    boolean exportOk;

    /** 鼠标绘制事件回归检查是否通过. */
    boolean drawOk;

    /** 扩展视图打开时切换语言检查是否通过. */
    boolean viewLangOk;

    /** 3D 渲染检查是否通过. */
    boolean view3dOk;

    /** 3D GPU 拾取检查是否通过. */
    boolean pick3dOk;

    /** 3D 保存检查是否通过. */
    boolean save3dOk;

    /** 3D 重载检查是否通过. */
    boolean reload3dOk;

    /** 兼容 web Classic 3D 导出的 2D 映射检查是否通过. */
    boolean export2dCompatOk;

    /** 兼容 web Classic 3D 导出的 3D 渲染检查是否通过. */
    boolean export3dCompatOk;

    /** 兼容 web Classic 3D 导出的文本渲染检查是否通过. */
    boolean exportTextOk;

    /** 关于对话框检查是否通过. */
    boolean aboutOk;

    /** 打印预览对话框检查是否通过. */
    boolean printDialogOk;

    /** 3D 设置页签与属性应用检查是否通过. */
    boolean settings3dOk;

    /** 3D STL 导出检查是否通过. */
    boolean stlOk;

    /** PSTricks/PGF 导出与对话框检查是否通过. */
    boolean texOk;

    /** 帮助菜单仅保留关于检查是否通过. */
    boolean helpMenuOk;

    /** 图片插入与保存往返检查是否通过. */
    boolean imageOk;

    /** 缩略图内嵌检查是否通过. */
    boolean thumbnailOk;

    /** 新窗口创建与关闭检查是否通过. */
    boolean newWindowOk;

    /** 概率计算器 XML 写出检查是否通过. */
    boolean probXmlOk;

    /** COLLADA 导出检查是否通过. */
    boolean colladaOk;

    /**
     * 构造冒烟测试上下文.
     *
     * @param app 应用
     * @param frame 主窗口
     * @param input 冒烟输入 .ggb 文件
     * @param logger 日志输出回调
     */
    GfvSmokeContext(GfvApp app, GfvFrame frame, File input, Consumer<String> logger) {
        this.app = app;
        this.frame = frame;
        this.gui = app.getGfvGuiManager();
        this.input = input;
        this.out = new File(input.getAbsolutePath() + ".roundtrip.ggb");
        this.logger = logger;
    }

    /**
     * 加载输入文件并记录初始语言与对象数量.
     */
    void loadInput() {
        loaded = app.loadFile(input);
        gui.updateGUIafterLoadFile(loaded, false);
        defaultZh = "文件".equals(app.getLocalization().getMenu("File"))
                && "就绪".equals(I18nUtil.getString("status.ready"));
        objectCount = app.getKernel().getConstruction().getGeoSetLabelOrder() == null
                ? 0
                : app.getKernel().getConstruction().getGeoSetLabelOrder().size();
    }

    /**
     * 输出一行冒烟测试日志.
     *
     * @param message 日志内容
     */
    void log(String message) {
        logger.accept(message);
    }

    /**
     * 汇总全部检查标志, 生成最终成功条件.
     *
     * @return 全部服务检查通过时返回 true
     */
    boolean isOk() {
        return loaded && painted && saved && panelsOk && commandOk && undoOk && redoOk
                && modeOk && popupOk && propsOk && settingsOk && advancedOk && layoutOk
                && defaultsOk && algebraSettingsOk && inputDialogOk
                && languageOk && prefsOk && sheetOk && consprotOk && casOk && probOk
                && statsOk && scriptOk && keyboardOk && exportOk && drawOk && viewLangOk
                && sliderOk && helpOk && view3dOk && pick3dOk && save3dOk && reload3dOk
                && export2dCompatOk && export3dCompatOk && exportTextOk
                && aboutOk && printDialogOk && helpMenuOk && imageOk && thumbnailOk
                && newWindowOk && settings3dOk && stlOk && texOk && probXmlOk
                && mathFieldOk && toolsOk && stylebarOk && colladaOk;
    }

    /**
     * 保存节点快照为 PNG 文件.
     *
     * @param node 目标节点
     * @param file 输出文件
     * @throws Exception 快照或写出失败
     */
    void saveNodeSnapshot(Node node, File file) throws Exception {
        if (node == null || node.getBoundsInLocal().getWidth() <= 0
                || node.getBoundsInLocal().getHeight() <= 0) {
            return;
        }
        WritableImage image = node.snapshot(null, null);
        writePng(image, file);
    }

    /**
     * 保存 Canvas 快照为 PNG 文件.
     *
     * @param canvas 目标画布
     * @param file 输出文件
     * @throws Exception 快照或写出失败
     */
    void saveSnapshot(Canvas canvas, File file) throws Exception {
        int w = (int) Math.round(canvas.getWidth());
        int h = (int) Math.round(canvas.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = new WritableImage(w, h);
        canvas.snapshot(null, fxImage);
        writePng(fxImage, file);
    }

    /**
     * 保存场景快照为 PNG 文件.
     *
     * @param scene 目标场景
     * @param file 输出文件
     * @throws Exception 快照或写出失败
     */
    void saveSceneSnapshot(Scene scene, File file) throws Exception {
        int w = (int) Math.round(scene.getWidth());
        int h = (int) Math.round(scene.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = scene.snapshot(null);
        writePng(fxImage, file);
    }

    /**
     * 统计 PNG 中非背景像素数量, 用于验证实际绘制内容.
     *
     * @param png PNG 文件
     * @return 非背景像素数量, 文件无效时返回 0
     */
    int countNonBackgroundPixels(File png) {
        if (png == null || !png.exists()) {
            return 0;
        }
        try {
            Image img = new Image(png.toURI().toString());
            if (img.isError() || img.getWidth() <= 2 || img.getHeight() <= 2) {
                return 0;
            }
            PixelReader reader = img.getPixelReader();
            int width = (int) img.getWidth();
            int height = (int) img.getHeight();
            int bg = reader.getArgb(2, 2) & 0xFFFFFF;
            int br = (bg >> 16) & 0xFF;
            int bgc = (bg >> 8) & 0xFF;
            int bb = bg & 0xFF;
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int c = reader.getArgb(x, y);
                    int dr = Math.abs(((c >> 16) & 0xFF) - br);
                    int dg = Math.abs(((c >> 8) & 0xFF) - bgc);
                    int db = Math.abs((c & 0xFF) - bb);
                    if (dr + dg + db > 30) {
                        count++;
                    }
                }
            }
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 判断 ZIP 是否包含指定条目.
     *
     * @param zipFile ZIP 文件
     * @param entryName 条目名称
     * @return 包含时返回 true
     */
    boolean zipFileHasEntry(File zipFile, String entryName) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (ZipFile zf = new ZipFile(zipFile)) {
            return zf.getEntry(entryName) != null;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断 ZIP 是否包含以指定后缀结尾的条目.
     *
     * @param zipFile ZIP 文件
     * @param suffix 条目后缀
     * @return 包含时返回 true
     */
    boolean zipFileHasEntryEndingWith(File zipFile, String suffix) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (ZipFile zf = new ZipFile(zipFile)) {
            return zf.stream().anyMatch(entry -> entry.getName().endsWith(suffix));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断 ZIP 指定文本条目是否包含目标字符串.
     *
     * @param zipFile ZIP 文件
     * @param entryName 条目名称
     * @param needle 目标字符串
     * @return 包含时返回 true
     */
    boolean zipFileContains(File zipFile, String entryName, String needle) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (ZipFile zf = new ZipFile(zipFile)) {
            ZipEntry entry = zf.getEntry(entryName);
            if (entry == null) {
                return false;
            }
            try (InputStream is = zf.getInputStream(entry)) {
                String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                return content.contains(needle);
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 按 UTF-8 读取文本文件.
     *
     * @param file 文本文件
     * @return 文件内容
     * @throws IOException 读取失败
     */
    String readText(File file) throws IOException {
        return Files.readString(file.toPath(), StandardCharsets.UTF_8);
    }

    /**
     * 按 UTF-8 读取文本文件, 文件不存在时返回空字符串.
     *
     * @param file 文本文件
     * @return 文件内容或空字符串
     * @throws IOException 读取失败
     */
    String readTextIfExists(File file) throws IOException {
        return Files.exists(file.toPath()) ? readText(file) : "";
    }

    /**
     * 读取文件全部字节.
     *
     * @param file 目标文件
     * @return 字节内容
     * @throws IOException 读取失败
     */
    byte[] readBytes(File file) throws IOException {
        return Files.readAllBytes(file.toPath());
    }

    /**
     * 使用纯 Java PNG 编码器写出图像.
     *
     * @param fxImage JavaFX 图像
     * @param file 输出文件
     * @throws IOException 写出失败
     */
    private static void writePng(WritableImage fxImage, File file) throws IOException {
        Files.write(file.toPath(), FxPngEncoder.encode(fxImage));
    }
}
