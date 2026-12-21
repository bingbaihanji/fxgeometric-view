# GeoFunVis（GFV）需求规格与架构设计

- 日期：2026-12-21
- 状态：已确认（用户确认修改项：包名 `org.geogebra.*` → `com.bingbaihanji.geo.*`；每个模块 `pom.xml` 必须包含 `<description>`）
- 仓库：`E:\bingbaihanji\FXGeometricView`（原地改造为 Maven 多模块）
- 功能母本：GeoGebra desktop 5.4.940.0（`D:\javaProject\github\ggb\geogebra\source`，仅 desktop，不含 web）

## 1. 背景与目标

FXGeometricView 是一个 JavaFX 几何/函数绘图应用，现有几何模型、控制器、序列化（`.fxgeo` 自定义二进制）均为自研实现，功能和后续扩展性受限。

GFV（GeoFunVis，几何函数可视化）以 **FXGeometricView 为工程父本**、以 **GeoGebra 桌面版为功能母本**，目标是把 GeoGebra Classic 5 桌面版完整复刻到 JavaFX 平台：

- 数学内核、代数系统、命令系统、`.ggb` 文件格式直接复用 GeoGebra 源码；
- 界面、绘图、交互、主题风格与 GeoGebra 桌面版保持一致；
- 序列化完全使用 GeoGebra 体系，删除 FXGeometricView 自有序列化；
- 仅面向桌面端，不考虑 web（GWT）/Android/iOS。

## 2. 范围

### 2.1 功能范围（对齐 GeoGebra Classic 5 桌面版）

| 领域 | 内容 |
|---|---|
| 主窗口 | 菜单栏（文件/编辑/视图/选项/工具/窗口/帮助）、工具栏、多文档窗口、视角/布局（DockPanel/Layout） |
| 2D 绘图区 | 坐标系、网格、坐标轴、缩放/平移、选择/拖拽、吸附、交点/路径约束、右键菜单、样式栏 |
| 代数区 | 对象树/列表、显示隐藏、行内编辑、分类排序、过滤、代数输入 |
| 输入栏 | GeoGebra 命令行解析（全部命令）、自动补全、历史、帮助、错误提示 |
| 几何/函数对象 | GeoGebra 全量 GeoElement 与算法（点、线、圆锥曲线、多边形、函数、曲线、角、文本、图片、滑块、按钮、复选框、输入框、表格、音频/视频等） |
| 属性与设置 | 属性对话框（样式/颜色/代数/文本/脚本/位置/动态颜色等）、Options 各项设置、工具输入对话框、偏好设置持久化 |
| 文件 | `.ggb` 打开/保存/另存为/新建/最近文件、`.ggt` 宏、拖放、剪贴板、缩略图、偏好设置 XML |
| 本地化 | 沿用 GeoGebra 全部语言包（含 zh_CN/zh_TW/en/ja 等）与动态切换 |
| 编辑 | 撤销/重做、复制/粘贴、删除、重命名、快捷键 |
| 其它 2D 视图 | 表格 Spreadsheet、构图协议 Construction Protocol、概率计算器、数据分析、CAS（Giac）、虚拟键盘 |
| 脚本/导出 | GeoGebraScript、JavaScript（Rhino）、GgbAPI；图片/SVG/PDF 等导出 |
| 3D 视图 | 3D 绘图区、3D 对象与工具（后续阶段，渲染后端接入 ZONEM） |
| 主题风格 | 默认亮色主题与 GeoGebra desktop（FlatLightLaf）保持一致 |

### 2.2 非目标

- Web/GWT 版本、Android/iOS 版本；
- 不重写 GeoGebra 的数学内核、命令语法、XML 格式；
- 第三方包 `com.himamis.retex.*`、`edu.uci.ics.jung.*`、`com.github.quickhull3d.*`、`javagiac.*` 不改名。

## 3. 约束与原则

1. **复制优先**：GeoGebra 的类与文件先原样复制（目录/包结构保持不变），先编译跑通，再逐项适配 JavaFX；避免重写已有实现。
2. **包名统一迁移**：复制完成后使用 Python 脚本（`scripts/migrate/rename_geogebra_package.py`）统一把 `org.geogebra.*` 改为 `com.bingbaihanji.geo.*`，覆盖：
   - `.java` 中的 `package` / `import` / 全限定名引用；
   - 资源目录 `src/main/resources/org/geogebra/**` → `src/main/resources/com/bingbaihanji/geo/**`；
   - 字符串字面量中的 `org.geogebra`（类名/反射）与 `org/geogebra`（资源路径、图标、cursor）；
   - ResourceBundle 基名（如 `org.geogebra.common.jre.properties.command`）；
   - 生成源码（javacc 生成的 parser 等）一并纳入。
   脚本幂等，可重复执行；执行后校验无 `org.geogebra` 残留（`AGENTS`/注释除外需一并检查）。
3. **Swing/AWT 兜底登记**：JavaFX 无法实现或首期成本过高的组件可暂用 Swing/AWT，但必须登记到 `docs/gfv/swing-a2d-fallback.md`（组件、原因、所在类、退出计划、阶段），不得静默引入。
4. **模块说明**：每个 Maven 模块的 `pom.xml` 必须含 `<description>`，说明模块作用。
5. **JavaFX 优先**：绘图区基于 JavaFX Canvas 实现；接口层继承 GeoGebra 的 `EuclidianView`/`EuclidianController` 抽象。
6. **仅 desktop**：不引入 web/GWT 相关模块（`web/`、`*-web` 目录不复制）。
7. **许可**：GeoGebra 源码按 EUPL 1.2（兼容项目）及非商用条款使用，发布与分发需遵守；FXGeometricView 保持 MIT。文档与源码保留原始版权头。

## 4. 架构设计

### 4.1 Maven 模块清单

父工程 `FXGeometricView`（artifactId：`GeoFunVis`，packaging：`pom`）聚合以下模块：

| 模块目录 | 来源 | 作用（对应 pom `<description>`） |
|---|---|---|
| `geo-canvas-base` | `shared/canvas-base` | GeoGebra 图形绘制抽象层（G* 接口与 AwtFactory），平台无关 |
| `geo-renderer-base` | `shared/renderer-base` | retex LaTeX 公式排版共享层，平台无关 |
| `geo-keyboard-base` | `shared/keyboard-base` | 虚拟键盘/键盘布局共享定义 |
| `geo-editor-base` | `shared/editor-base`（含 generated javacc） | 数学公式编辑器共享内核（MathField、模板、LaTeX 解析） |
| `geo-common` | `shared/common`（含 generated javacc 与 resources） | GeoGebra 平台无关数学内核：代数、几何对象、算法、命令、XML 序列化、抽象 GUI 模型 |
| `geo-common-jre` | `shared/common-jre`（含 398 个语言 properties） | GeoGebra 的 JRE 平台实现：XML IO、本地化、Rhino 脚本、Giac CAS 绑定、无界面 App 基类 |
| `geo-giac-jni` | `shared/giac-jni` | Giac CAS 的 JNI 绑定 |
| `geo-canvas-desktop` | `desktop/canvas-desktop` | 过渡期 AWT 版 G*/AwtFactory 实现（`renderer-desktop` 与无界面测试依赖；登记兜底） |
| `geo-renderer-desktop` | `desktop/renderer-desktop`（含字体资源） | 过渡期 AWT 离屏 LaTeX 渲染实现（登记兜底，后续替换为 JavaFX 实现） |
| `geo-canvas-javafx` | 新建 | 基于 JavaFX Canvas 的 `com.bingbaihanji.geo.common.awt`（G*）与 `AwtFactory` 实现 |
| `gfv-desktop` | 新建（移植 `desktop/desktop`） | GFV 桌面版 JavaFX 应用壳：AppFx、主窗口、2D 绘图区、代数区、输入栏、工具栏、菜单、对话框、布局、启动入口 |
| `fxgeometric-legacy` | 现有 `src/`（迁入） | 旧 FXGeometricView 代码的过渡模块（已删除自有序列化），功能被新壳逐项替代后删除 |

模块依赖方向（严格单向）：

```
fxgeometric-legacy （过渡，仅依赖自身；io 已删除）
gfv-desktop → geo-canvas-javafx + geo-common-jre + geo-common + geo-common-jre → geo-giac-jni
geo-common-jre → geo-common
geo-common → geo-editor-base + geo-renderer-base + geo-canvas-base + geo-keyboard-base
geo-editor-base → geo-renderer-base
geo-renderer-base → geo-canvas-base
geo-renderer-desktop → geo-renderer-base + geo-canvas-desktop
geo-canvas-desktop → geo-canvas-base
```

### 4.2 第三方依赖（本地仓库已有，Maven 离线可用）

- `org.apache:math-cross-platform:3.6.3`（提供 `org.apache.commons.math3.*`）
- `org.mozilla:rhino`（脚本引擎；本地有 1.7.13/1.8.1，若上游 1.9.2 不可得则回退本地可用版本）
- `fr.ujf-grenoble:javagiac`（CAS；本地 70501，构建时按可用版本对齐）
- `org.jspecify:jspecify:1.0.1`
- `com.google.j2objc:j2objc-annotations`
- `com.github.spotbugs:spotbugs-annotations`
- `org.openjfx:javafx-controls/javafx-swing/javafx-graphics:17.0.6`

### 4.3 平台抽象适配矩阵（desktop Swing → JavaFX）

| GeoGebra 抽象/接口 | desktop 实现 | GFV 实现 |
|---|---|---|
| `AwtFactory`（`XxxFactory` 原型） | `AwtFactoryD` | `AwtFactoryFx`（`geo-canvas-javafx`） |
| `GGraphics2D` | `GGraphics2DD`（包装 `java.awt.Graphics2D`） | `GGraphics2DFx`（包装 JavaFX `GraphicsContext`，支持变换/裁剪/描边/填充/渐变/图片/文字） |
| `GGeneralPath`/`GShape`/`GAffineTransform`/`GBasicStroke`/`GColor`/`GGradientPaint`/`GAlphaComposite` 等 | `canvas-desktop` 包装 AWT | `canvas-javafx` 包装 JavaFX 对应类型 |
| `GBufferedImage`/`MyImage` | `GBufferedImageD`/`MyImageD` | JavaFX `WritableImage`/`PixelWriter` 实现 |
| `GFont`/`GFontRenderContext`/`GTextLayout` | `GFontD`/`GTextLayoutD`（AWT Font/TextLayout） | 首期：`GTextLayoutFx`（JavaFX Text + FontMetrics 兜底 AWT）；后续替换度量实现，登记兜底 |
| retex 图形工厂 | `renderer-desktop`（`GraphicsFactoryDesktop`） | 首期：AWT 离屏 `BufferedImage` 渲染 → JavaFX Image（兜底）；后续 `renderer-javafx` 原生实现 |
| `MathField` 编辑器 | `editor-desktop`（`MathFieldD`，JLabel/Swing Timer） | `editor-javafx`（`MathFieldFx`，JavaFX Canvas/Node），首期可用离屏图片渲染过渡 |
| `MyXMLio` | `MyXMLioD`（extends `MyXMLioJre`） | `GfvXmlio`（`com.bingbaihanji.geo.common.jre.io.MyXMLioJre` 子类，负责 `.ggb` ZIP 读写、图片/缩略图） |
| `Localization` | `LocalizationD` | `LocalizationFx`（沿用 `properties` 包） |
| `Factory`/`FormatFactory`/`UtilFactory`/`CASFactory`/`LaTeXFactory` | `FactoryD` 等 | `FactoryFx` 等 |
| `ScriptManager`/`GgbAPI` | `ScriptManagerD`/`GgbAPIJre` | `ScriptManagerFx`/`GgbAPI`（Rhino，无 UI 依赖） |
| `App` | `AppD` | `GfvApp`（extends `App`） |
| `GuiManager` | `GuiManagerD` | `GuiManagerFx` |
| `DialogManager` | `DialogManagerD` | `DialogManagerFx` |
| `EuclidianView` / `EuclidianController`（common 抽象） | `EuclidianViewD`/`EuclidianControllerD` | `EuclidianViewFx`（托管 JavaFX Canvas）/`EuclidianControllerFx` |
| 主窗口 | `GeoGebraFrame`（JFrame） | `GfvFrame`（JavaFX Stage/Scene/布局） |

### 4.4 序列化方案

- 文件格式：`.ggb` = ZIP 包，内含 `geogebra.xml`、`geogebra_thumbnail.png`、图片资源（`geogebra_defaults2d.xml`/`geogebra_defaults3d.xml`、`geogebra_macro.xml`、`geogebra_javascript.js` 等按 GeoGebra 约定）。
- 读写核心：`MyXMLio` / `MyXMLioJre` / `QDParser` / `MyXMLHandler` / `XMLStringBuilder`（原样复制，改包名）。
- GFV 实现 `GfvXmlio extends MyXMLioJre`：
  - `readZip` / `readZipFromInputStream`：打开 `.ggb`；
  - `writeZip` / `getXML`：保存 `.ggb`；
  - `loadSVG` / `loadBitmap` / `getExportImage`：图片与缩略图（JavaFX/AWT 图片互转）。
- 偏好设置：`GeoGebraPreferencesXML`（common-jre/main），替换 FXGeometricView `ConfigManager` 的持久化职责。
- **删除**：`fxgeometric-legacy` 中 `com.bingbaihanji.io` 包（`ObjectData`、`ProjectData`、`ProjectFileManager`，`.fxgeo` 二进制格式）及 `InitView` 对它的保存/打开调用；旧应用的保存/打开入口改为占位或引导至新 GFV 壳（M1 起由 `GfvFrame` 提供完整 `.ggb` 读写）。

### 4.5 Swing → JavaFX UI 组件映射

| desktop (Swing/AWT) | GFV (JavaFX) |
|---|---|
| `JFrame` | `Stage` + `Scene` |
| `JMenuBar`/`JMenu`/`JMenuItem`/`JCheckBoxMenuItem`/`JRadioButtonMenuItem` | `MenuBar`/`Menu`/`MenuItem`/`CheckMenuItem`/`RadioMenuItem` |
| `JToolBar`/`JToggleButton` | `ToolBar`/`ToggleButton`/`ToggleGroup` |
| `JTree`/`DefaultTreeModel` | `TreeView`/`TreeItem` |
| `JTable` | `TableView` |
| `JSplitPane`/`JTabbedPane` | `SplitPane`/`TabPane` |
| `JPanel` + `Graphics2D`（EuclidianViewD） | `Canvas`（JavaFX `GraphicsContext`）+ `GGraphics2DFx` |
| `JTextArea`/`JTextPane`/`JEditorPane` | `TextArea`/`TextFlow`/`WebView`（脚本编辑器等） |
| `JTextField`/`JComboBox` | `TextField`/`ComboBox` |
| `JDialog`/`JOptionPane` | `Stage`（`Modality`）/ 自建对话框 |
| `JFileChooser` | `FileChooser` |
| `JColorChooser` | `ColorPicker` + 自定义调色板（对齐 GeoGebraColorChooser） |
| `JPopupMenu` | `ContextMenu` |
| `Swing Timer` | `javafx.animation.Timeline`/`PauseTransition` |
| `SwingUtilities.invokeLater` | `Platform.runLater` |

### 4.6 主题与样式

- 默认主题对齐 GeoGebra desktop 的 FlatLightLaf 亮色风格；
- 颜色常量沿用 `GeoGebraColorConstants`、`GeoColor`；对象默认样式沿用 `ConstructionDefaults`；
- 图标资源直接复用（`common/src/main/resources/.../icons*`、`desktop/.../gui/images`，改包名脚本同步迁移路径）；
- JavaFX CSS（`gfv-desktop/src/main/resources/.../gfv.css`）复刻菜单/工具栏/按钮/树/输入框/对话框的配色、字体、间距与边框；
- 字体沿用 GeoGebra 字体设置（`FontSettings`）与 `FontManager` 逻辑。

### 4.7 3D 方案（后续阶段）

- 渲染后端接入 `E:\bingbaihanji\zonem`（Kotlin + JavaFX 17 + LWJGL OpenGL 3.3 Core，模块化：`zonem-foundation`/`zonem-api`/`zonem-core`/`zonem-draw-opengl`）；
- 复用其相机/渲染契约/视口输入，增加 GeoGebra 3D 图元（点/线/面/网格/坐标轴/标签/拾取）；
- 移植 `EuclidianView3D` 抽象与 3D 对象/工具/属性/设置。

### 4.8 Swing/AWT 兜底清单（初始条目）

详见 `docs/gfv/swing-a2d-fallback.md`，初始登记：

1. retex LaTeX 离屏渲染（AWT `BufferedImage` → JavaFX Image）；
2. 文字度量与排版（`GTextLayout` 过渡期基于 AWT `FontMetrics`/`TextLayout`）；
3. `javax.imageio` 图片编解码（打开/导出图片时）；
4. 后续导出（PDF/EMF/EPS 等基于 freehep/AWT）与 GIF 编码。

## 5. 功能需求

| 编号 | 需求 | 验收标准 | 阶段 |
|---|---|---|---|
| FR-01 | 主窗口与多文档：菜单栏结构、菜单项、快捷键、语言切换、窗口标题/图标、视角布局 | 菜单项与 GeoGebra 桌面版逐项对应；快捷键一致 | M1-M2 |
| FR-02 | 工具栏与工具集：GeoGebra 全部工具模式（Mode 常量）、图标、提示、分组下拉、工具帮助 | 工具数量/顺序/图标/Mode 行为与 GeoGebra 一致 | M2 |
| FR-03 | 2D 绘图区：网格/坐标轴/刻度/标签、缩放平移、选择拖拽、框选、吸附、路径约束、右键菜单、样式栏 | 可交互完成 GeoGebra 典型构造；渲染基于 JavaFX Canvas | M1-M2 |
| FR-04 | 代数区：对象树、分类、显示/隐藏、行内编辑、右键菜单、辅助对象过滤 | 对象与绘图区双向同步；编辑定义可重定义对象 | M2 |
| FR-05 | 输入栏/命令行：完整命令解析（156 个命令类）、自动补全、历史、帮助、错误提示 | 输入 `Circle(A,B)`、`f(x)=x^2` 等命令行为与 GeoGebra 一致 | M2 |
| FR-06 | 对象与属性对话框：全量 GeoElement 类型、属性页签、默认样式 | 属性修改生效且可持久化到 `.ggb` | M3 |
| FR-07 | 样式栏 | 选中对象时显示样式工具，效果与 GeoGebra 一致 | M2-M3 |
| FR-08 | 撤销/重做 | 撤销栈管理器与菜单/快捷键行为一致 | M2 |
| FR-09 | 文件序列化：`.ggb` 打开/保存/另存为/新建/最近文件、宏、图片与缩略图 | GFV 存盘能被 GeoGebra 打开；GeoGebra 文件能被 GFV 打开并还原 | M0-M1 |
| FR-10 | 多语言：全部 GeoGebra 语言包 | 切换语言后界面/菜单/命令帮助同步刷新 | M1-M3 |
| FR-11 | 设置/选项对话框：绘图区/代数区/表格/布局/对象/高级/默认/语言/字体等 | 设置项与 GeoGebra 对应并可持久化 | M3 |
| FR-12 | 主题风格：亮色主题复刻 | 关键界面截图对照 GeoGebra 无明显差异 | M1-M3 |
| FR-13 | 脚本与事件：GeoGebraScript、JavaScript（Rhino）、GgbAPI | 对象脚本在点击/更新时触发 | M4 |
| FR-14 | 扩展 2D 视图：表格、构图协议、概率计算器、数据分析、CAS、虚拟键盘 | 各视图可用且与内核同步 | M4 |
| FR-15 | 导出：PNG/SVG/PDF 等 | 导出结果与 GeoGebra 一致 | M4 |
| FR-16 | 3D 绘图区：基于 ZONEM 的 3D 渲染、3D 对象/工具/设置 | 3D 构造与交互可用 | M5 |

## 6. 非功能需求

- **性能**：常规构造（< 500 对象）平移/缩放流畅；打开 `.ggb` 与启动时间与 GeoGebra 同量级。
- **兼容性**：`.ggb` 双向兼容；命令行语法、错误信息一致；`XML` 结构保持 GeoGebra 标准。
- **可维护性**：模块边界单向；GeoGebra 原文件改动最小化，适配集中在 `geo-canvas-javafx`、`gfv-desktop`；兜底项有登记。
- **可构建性**：`mvn test` 通过；Maven 构建可离线运行（依赖均在本地仓库或标准中央仓库坐标）。
- **平台**：Windows/macOS/Linux，JDK 17+，JavaFX 17.0.6。
- **测试**：每个里程碑补齐核心回归测试（JUnit 5）；`.ggb` 往返、命令解析、渲染快照。

## 7. 阶段计划与验收

| 阶段 | 内容 | 验收 |
|---|---|---|
| M0 基础迁移 | 多模块化；复制纯 Java 模块；Python 改包名；Maven 编译；删除旧 io；`.ggb` 往返冒烟测试 | `mvn test` 通过；无 `.fxgeo` 残留；源码无 `org.geogebra` 残留 |
| M1 主壳 + 2D 绘图区 | `canvas-javafx`、`cover-gfv` 启动壳、`GfvFrame`、`EuclidianViewFx`/控制器、基本交互、`.ggb` 打开保存、亮色主题 | 打开 GeoGebra 生成的 `.ggb` 并交互绘图；GFV 保存文件 GeoGebra 可打开 |
| M2 经典面板 | 工具栏、菜单、快捷键、代数区、输入栏、样式栏、右键菜单、撤销重做 | 交互与命令行为一致 |
| M3 对话框与设置 | 属性对话框、Options、工具输入对话框、偏好设置、多语言 | 样式/默认值与 GeoGebra 一致 |
| M4 扩展视图/能力 | 表格、构图协议、概率、数据分析、CAS、脚本、虚拟键盘、导出 | 逐项对照通过 |
| M5 3D 视图 | ZONEM 后端 + 3D 视图移植 | 3D 构造与交互可用 |
| M6 收尾 | 兼容性/性能验收、打包、文档 | 完整 parity 清单通过 |

## 8. 风险与应对

| 风险 | 应对 |
|---|---|
| JavaFX 文字度量与 AWT 存在差异，影响标签/公式排版 | 先 AWT 兜底并登记；补充排版对比测试，后续替换为 JavaFX 度量 |
| retex LaTeX 依赖 AWT | 首期离屏渲染兜底；后续按 `renderer-base` 契约实现 JavaFX 工厂 |
| GeoGebra 源码体量大（common 约 82 万行），改包名易漏 | Python 脚本统一处理 + 全仓 grep 校验 + 编译校验 |
| 第三方依赖版本（rhino / javagiac / spotbugs-annotations）本地版本与上游不同 | 优先使用本地仓库已有版本，必要时适配 API 差异 |
| 事件/交互细节差异（滚轮、右键、焦点、快捷键分发） | 逐项移植 `EuclidianControllerD`/`GlobalKeyDispatcherD` 行为并补回归用例 |
| CAS 原生库跨平台 | 复制 giac-jni，CAS 阶段单独验证各平台 natives |
| 3D 视口与 JavaFX 渲染线程协作 | 复用 ZONEM 既有线程模型与契约（`zonem-api`） |
| 许可合规 | 保留版权头，发布遵循 EUPL 1.2 与非商用条款 |

## 9. 决策记录

- 2026-12-21：3D 采用 ZONEM 框架作为渲染后端（后续阶段）。
- 2026-12-21：2D 渲染采用原生 JavaFX Canvas 实现 `G*`，文字/LaTeX 首期 AWT 兜底并登记。
- 2026-12-21：仓库原地多模块化，GeoGebra 源码原样复制后统一改包名。
- 2026-12-21：首期范围为「经典 5 核心 2D 完整版」。
- 2026-12-21：包名由 `org.geogebra.*` 改为 `com.bingbaihanji.geo.*`；每个模块 `pom.xml` 增加 `<description>`。
- 2026-12-21：模块目录与坐标由 `geogebra-*` 重命名为 `geo-*`。
- 2026-12-21：M2 经典面板落地：JavaFX 实现菜单栏/工具栏/代数区/输入栏/样式栏/右键菜单/撤销重做/全局快捷键；代数区基于 `AlgebraViewUIAdapter`；公式编辑器暂用纯文本 `TextField`（FB-08），属性/高级设置对话框占位待 M3。
- 2026-12-21：M3 对话框与设置落地：JavaFX 渲染 geo-common `PropertyView` 属性树实现对象属性/应用设置对话框，补齐工具输入/创建/文本对话框、`GfvPreferences` 偏好持久化（prefs.xml + 属性文件）、Options 多语言切换/字号联动/保存与恢复默认设置；文本工具编辑器仍为简化版（FB-08）。
- 2026-12-21：M4 扩展视图与能力落地：新增表格、构图协议、Giac CAS、概率计算器、数据分析、虚拟键盘、Rhino 脚本/GgbAPI 与 PNG/SVG/PDF 导出；扩展视图通过右侧 TabPane 按需显示，SVG/PDF 首期为位图快照包装并登记简化，数据分析/概率计算器/表格等按简化版实现。
- 2026-12-21：M5 3D 视图落地：`GfvApp` 启用 `Kernel3D` 与 `CommandDispatcher3DJre`（`GfvApp3DCompanion`），GFV 3D 视图以公共 `View` 注册 `Kernel` 并由 ZONEM `GLCanvas`+`OpenGlRenderer`+`ArcballCamera` 渲染（`Gfv3DViewport`/`Gfv3DSceneBuilder`/`GfvEuclidian3DView`）；GPU 拾取复用 ZONEM `GpuPicker`，标签用 JavaFX 覆盖层；3D 视图设置通过 `<euclidianView3D>` 持久化；未继承公共 `EuclidianView3D` 的 JOGL 管线，简化项登记于 `docs/gfv/swing-a2d-fallback.md` M5 状态。
- 2026-12-21：兼容 web Classic 3D 导出 `.ggb`：EV2 映射到 GFV 的 EV1 2D 视图；3D 视图支持参数曲面/3D 曲线/绝对定位 LaTeX 文本、按文件 3D 设置恢复旋转角/比例/正交投影与轴刻度；视角自动打开 3D 视图并调整 2D/3D 布局。
- 2026-12-21：M6 收尾落地：新增 `GfvInfo`/`GfvAboutDialog` 与 FXGeometricView 图标复用，移除帮助手册菜单；启用打印预览（`javafx.print.PrinterJob`）、绘图区复制到剪贴板、图片插入（文件/剪贴板）与 `.ggb` 缩略图、多窗口；修复 2D 外部图片适配；文本度量迁移到 JavaFX（FB-02），PNG 编码迁移到纯 Java `FxPngEncoder`（FB-03 仅 JPEG 写出保留 ImageIO），导出服务去除 AWT；3D 视口增加右键菜单；编辑快捷键在文本输入控件内不再被菜单 Accelerator 抢占；拆分 `GfvSmokeRunner`，增加缓存与性能优化；新增 `GfvLauncher` 与 maven-shade-plugin 打包 fat JAR 到 `bin/GeoFunVis-1.0-SNAPSHOT.jar`；新增 `docs/gfv/architecture.md` 并更新兜底清单与 README。

- 2026-12-21：M7 第一批落地：扩展 3D 设置页签（网格/坐标轴颜色与彩色开关、背景色、裁剪盒、正交/透视投影），新增 3D 工具条选择/点/线段/直线/平面/球与 `Gfv3DToolController`，补全 3D 双曲线/抛物线绘制、ASCII STL 导出，启用 `Window -> NewWindow` 并补充单元测试与冒烟回归。
