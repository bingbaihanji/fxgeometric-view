# GeoFunVis（GFV）项目架构说明

> GeoFunVis 是基于 JavaFX 的 GeoGebra 桌面版复刻：工程父本为 FXGeometricView，功能母本为 GeoGebra desktop。  
> 作者：bingbaihanji · 邮箱：bingbaihanji@gmail.com

## 1. 总体思路

- **内核与界面分离**：数学内核、命令系统、代数/几何对象、XML 序列化直接复用 GeoGebra `shared/common`（改包名为 `com.bingbaihanji.geo.common.*`），界面与平台绘制集中在 `gfv-desktop` 与 `geo-canvas-javafx`。
- **JavaFX 优先**：主窗口、菜单、工具栏、代数区、绘图区、扩展视图、对话框均为 JavaFX 原生控件；M8 后生产模块已无 Swing/AWT/ImageIO 依赖（LaTeX 经 `geo-renderer-javafx`、几何运算经 `geo-ggbjdk` 纯 Java 实现），暂缓项与历史兜底记录见 `swing-a2d-fallback.md`。
- **3D 渲染后端**：3D 绘图区通过 ZONEM（Kotlin + JavaFX `GLCanvas` + LWJGL OpenGL 3.3 Core）渲染，GFV 侧负责场景快照与覆盖层。
- **序列化标准**：`.ggb`/`.ggt` 读写完全使用 GeoGebra XML/ZIP 格式，GFV 保存的文件可由 GeoGebra 打开，GeoGebra 文件也可由 GFV 打开还原。

## 2. 模块分层

| 模块 | 职责 |
|---|---|
| `geo-common` | 平台无关数学内核：代数/几何对象、算法、命令、XML 模型、属性视图模型、抽象 `GuiManager`/`App` |
| `geo-common-jre` | JRE 平台实现：本地化语言包、无界面 `AppCommon`、GgbAPI、CAS/脚本绑定、`MyXMLioJre` |
| `geo-canvas-base` | GeoGebra `G*` 绘图抽象接口与 `AwtFactory` 契约 |
| `geo-canvas-javafx` | JavaFX Canvas 绘制实现：`GGraphics2DFx`、`GTextLayoutFx`（JavaFX 文本度量）、`FxPngEncoder`/`FxJpegEncoder`（纯 Java PNG/JPEG 编码） |
| `geo-ggbjdk` | 纯 Java 几何运算模块（移植 GeoGebra ggbjdk）：`AffineTransform`/`Area`/`GeneralPath`/`BasicStroke` 等及无头 `GgbjdkAwtFactory` |
| `geo-renderer-base` | retex 公式排版共享层 |
| `geo-renderer-javafx` | retex JavaFX 渲染实现：`FactoryProviderJavaFx`、`GraphicsFactoryJavaFx`、`Graphics2DInterfaceFx`、`FontFactoryJavaFx` 与内置 TTF 字体资源 |
| `geo-editor-base` | 公式编辑器共享内核（MathField 控制器/语法/模板） |
| `geo-keyboard-base` | 虚拟键盘布局定义 |
| `geo-giac-jni` | Giac CAS JNI 绑定与原生库 |
| `gfv-desktop` | GeoFunVis JavaFX 桌面应用壳：主窗口、菜单/工具栏、代数区、输入栏、扩展视图、3D 视图、对话框、脚本与导出 |
| `geo-plugin/geo-sunsen` | sunsen 通用插件框架：插件隔离类加载、扩展点扫描、事件总线与生命周期管理（兼容 Java 17） |
| `geo-plugin/geo-sunsen-javafx` | sunsen 与 GFV JavaFX 整合：菜单/视图扩展点、`GfvPluginRuntime` 与插件宿主 API |

依赖方向：`gfv-desktop` → `geo-common`/`geo-common-jre` → `geo-canvas-*`/`geo-renderer-*`/`geo-ggbjdk`/`geo-editor-base`/`geo-keyboard-base`；`gfv-desktop` 同时依赖 `geo-sunsen-javafx` 接入插件宿主；平台无关内核不反向依赖 JavaFX UI。原 `fxgeometric-legacy` 过渡模块已在 M10 退役删除。

## 3. 运行数据流

```text
JavaFX 事件（GfvKeyDispatcher / EuclidianControllerFx / 3D 视口）
        ↓
GfvApp / GfvGuiManager / GfvDialogManager
        ↓
Kernel / Construction / Algo*（GeoGebra 数学内核）
        ↓ 观察者通知（View / SettingListener / SelectionManager）
┌──────────────────────────────────────────────────────────┐
│ 2D 绘图区  EuclidianViewFx → GGraphics2DFx（JavaFX Canvas） │
│ 3D 绘图区  GfvEuclidian3DView → Gfv3DSceneBuilder 快照      │
│            → Gfv3DViewport（ZONEM OpenGL 渲染 + 标签覆盖层） │
│ 代数区     AlgebraViewUIAdapter → GfvAlgebraView（JavaFX） │
│ 扩展视图   表格/CAS/构图协议/概率/数据分析（右侧 TabPane）  │
│ 持久化     GfvXmlio → MyXMLioJre（.ggb / .ggt / 缩略图/图片）│
└──────────────────────────────────────────────────────────┘
LaTeX 公式：retex（geo-renderer-javafx）JavaFX Canvas 渲染 → WritableImage（LatexRenderer 缓存）
```

## 4. 设计模式与职责划分

- **适配器**：`FxAwtFactory`/`GGraphics2DFx` 把 GeoGebra 平台抽象 `G*` 映射到 JavaFX `GraphicsContext`；`GfvApp`/`GfvGuiManager`/`GfvDialogManager` 实现公共 `App`/`GuiManager`/`DialogManager` 钩子。
- **观察者**：内核 `View`、设置 `SettingListener`、`SelectionManager` 监听器驱动代数区、2D/3D 绘图区刷新（3D 侧以 `AtomicBoolean` 合并多次通知）。
- **构建器 + 快照**：`Gfv3DSceneBuilder` 在 FX 线程把构造打包为不可变 `Gfv3DSceneSnapshot`，GL 线程只负责上传网格与渲染，避免跨线程访问内核对象。
- **工厂/命令分发**：`GfvCASFactory`、`GfvApp3DCompanion`、`CommandDispatcher3DJre` 提供平台与 3D 命令实现。
- **壳层/管理器**：`GfvFrame`（窗口生命周期与图标）、`GfvLayout`（面板可见性与分割）、`GfvGuiManager`（动作/文件流程/视图管理）、`GfvSmokeRunner`（无人工干预回归入口）。
- **插件宿主**：`GfvPlugins`（应用启动/退出与新窗口绑定）→ `GfvPluginRuntime`（sunsen 插件加载、菜单与视图扩展点调度）→ `GfvPluginHostBridge`/`GfvDrawingHost`（窗口、视图承载与绘图 API）；插件目录为 fat JAR 同目录 `plugins/`，可由 `-Dgfv.plugins.dir` 覆盖。
- **兜底登记**：所有 Swing/AWT 过渡实现集中登记在 `swing-a2d-fallback.md`，便于后续逐项迁移或验收。

## 5. 性能与资源要点

- **纯 Java PNG 编码**：`FxPngEncoder` 直接读取 JavaFX 像素写 PNG（`Deflater` + `CRC32`），导出、3D 截图、缩略图与 `.ggb` 内嵌图片不再经过 `BufferedImage` 拷贝与 ImageIO。
- **缓存有界**：`LatexRenderer` 使用 512 项 LRU 缓存；`GfvIcon` 使用 `ConcurrentHashMap` 缓存图标并预编译提示清洗正则；3D 覆盖层按字体特征缓存 JavaFX `Font`。
- **合帧与按需重建**：2D 重绘以 `Platform.runLater` 合并；3D 场景更新按需重建快照并延迟上传；布局仅在节点列表变化时替换。
- **3D 渲染**：复用 ZONEM `GLCanvas`/`OpenGlRenderer` 与 LWJGL，按尺寸变化重绑 FBO 规避后处理尺寸帧丢帧缺陷。

## 6. 测试与构建

```bash
# 全量单元测试（离线）
mvn -o clean test

# 安装本地模块后运行冒烟（--smokeTest 触发 GfvSmokeRunner）
# 冒烟输入样例已随仓库提交：gfv-desktop/src/test/resources/smoke/circles.ggb。
# javafx:run 默认以 gfv-desktop 模块目录为工作目录，--smokeTest 需传绝对路径；
# 请将 <REPO> 替换为本机仓库根目录的绝对路径（Windows 示例：C:/path/to/FXGeometricView）。
mvn -o clean install -DskipTests
mvn -o -pl gfv-desktop javafx:run \
  -Djavafx.args="--smokeTest=<REPO>/gfv-desktop/src/test/resources/smoke/circles.ggb"

# 打包可执行 fat JAR（maven-shade-plugin，输出 bin/GeoFunVis-1.0-SNAPSHOT.jar，入口 GfvLauncher）
# 在仓库根目录运行，相对路径即可；也可同样替换为绝对路径
mvn -o -DskipTests package
java -jar bin/GeoFunVis-1.0-SNAPSHOT.jar \
  --smokeTest=gfv-desktop/src/test/resources/smoke/circles.ggb
```

> 冒烟产物（`.roundtrip.ggb`、截图与导出文件）以输入文件路径为前缀写在同一目录；直接以仓库内样例运行时请留意清理，或先把样例复制到临时目录再把临时副本路径传给 `--smokeTest`。

冒烟覆盖：2D 绘制/命令/撤销重做、统一属性停靠（对象属性/应用设置/独立 Advanced 设置页）、面板/菜单/对话框、扩展视图（表格/CAS 单元格依赖与 twin geo/构图协议断点与导航/概率计算器表格、统计检验与 XML 保留/数据分析/虚拟键盘）、Tools 对话框与工具栏定义模型、样式栏（点捕捉模式）、脚本、导出（PNG/SVG/PDF 含矢量路径校验，PSTricks/PGF，STL/COLLADA）、3D 渲染/拾取/往返/设置（含设置页签与投影/颜色/裁剪盒/视角角度切换）、关于/打印预览、图片插入与 `.ggb` 图片/缩略图往返、多窗口。

> 说明：构图协议 HTML 导出/复制对话框与动态练习网页导出（`DynamicWorksheetAsWebpage`、`GfvWorksheetExporter`/`GfvWorksheetExportDialog`）已在后续优化中有意移除，相关类、菜单入口、测试与冒烟输出标志（`GFV_SMOKE_CONSPROT_HTML`/`GFV_SMOKE_WORKSHEET`）均已删除，当前不再提供 HTML/网页导出；公共 `ConstructionProtocolView.getHTML` 的底层单元测试仍保留。

## 7. 已知简化项

属性/设置停靠已按 GeoGebra `PropertiesView` 语义统一为 `GfvPropertiesView`: 无选中时显示应用设置页签, 选中对象时自动切换为对象属性页签, 清空选区恢复上次设置页; 支持在停靠面板与独立浮动窗口之间切换, Options > Advanced 打开独立高级设置页 (角度单位/坐标样式/连续性/路径与区域参数/直角样式/本地化数字与点名称/界面字号). File 菜单按 GeoGebra 补齐 Close / Close All 与窗口关闭快捷键.

后续功能收口已完成:
- 第二 2D 视图 (`VIEW_EUCLIDIAN2`): 独立视图/画布/样式栏, View > DrawingPad2 与 Ctrl+Shift+2, 设置页 DrawingPad2, 视角与设置持久化, 活动视图切换.
- 3D 平面视图 (`EuclidianViewForPlane`): 对平面/多边形/圆锥等 ViewCreator 创建独立平面 2D 视图并作为可关闭扩展页签显示, 支持缩放/拖拽/点约束与删除清理; 当前采用平面局部正交坐标回退, 朝向暂不跟随 3D 相机旋转, 平面视图的 XML 读取自动恢复尚未接通.
- 完整 Layout 对话框: 面板可见性(含绘图区2), 输入栏显示/上下位置/输入帮助按钮, 工具栏显示/四方向位置/工具栏帮助, 恢复默认.
- LaTeX 公式矢量轮廓导出: SVG/PDF 中内置字体公式通过 TrueType 字形轮廓输出为矢量路径, 不支持的字形安全回退 PNG 图像.
- 窗口默认尺寸 1260x920, 启动时按屏幕可用工作区收缩, 读取旧偏好尺寸时不超过默认上限.

仍未收口项: 语言分组菜单按需求暂不实现; Options > Advanced 未包含桌面专属的虚拟键盘尺寸/透明度和 Tooltip 语言/超时; 3D 高级对象与线宽线型、少量样式栏高级菜单继续暂缓; 极端情况下 EV1 隐藏且仅 EV2 可见的历史视角文件会按 web Classic 3D 兼容规则回退 EV1, 详见 `swing-a2d-fallback.md`.

M8 后 LaTeX 渲染（`geo-renderer-javafx`）、纯 Java 几何（`geo-ggbjdk`）、MathField（`GfvMathField`）与纯 Java PNG/JPEG 编码均已完成，`geo-canvas-desktop`/`geo-renderer-desktop` 已退役；M9 已补齐 Tools 对话框、3D 风格栏与裁剪盒/视角预设/旋转动画设置、COLLADA 导出与样式栏点捕捉/文本/表格格式选项；M10 已拆分 `GfvGuiManager`（文件流程/视图协调/导出/对话框/图片/界面刷新协作类）、按领域拆分 `GfvSmokeRunner`（`GfvSmokeContext` + UI/视图/导出/3D/国际化检查类）、退役 `fxgeometric-legacy`、清理 TODO/空 catch 并补充性能回归测试.
