# GFV M3 对话框与设置实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 补齐 GeoGebra Classic 桌面版的对象属性对话框、应用设置（Options）对话框、工具输入/创建对话框、偏好设置持久化与多语言/字号切换，全部使用 JavaFX 实现并复用 `geo-common` 的属性模型与对话框模型。

**Architecture:**
- 复用 `geo-common` 的 UI 无关属性树：`PropertyViewFactory.propertyViewOfObjectSettings` / `propertyViewOfAppSettings` 生成 `PropertyView.TabbedPageSelector`，JavaFX 侧实现递归渲染器 `GfvPropertyPanel`，把 `Checkbox/Dropdown/ComboBox/TextField/TextArea/SingleSelectionIconRow/ColorSelectorRow/Slider/ExpandableList/RelatedPropertyViewCollection/ButtonWithIcon/...` 渲染为原生 JavaFX 控件并双向绑定。
- `GfvPropertiesDialog` 以独立非模态 Stage 承载属性树，按 `OptionType` 定位初始页签；关闭时 `detach()` 并刷新 GUI。`GfvDialogManager.showPropertiesDialog` 与右键菜单/编辑菜单/Ctrl+E/代数区设置入口统一走该对话框。
- 在 `GfvApp` 构造时注册 `SuiteScope`（`GlobalScope.registerNewSuiteScope()` + `registerApp(this)`），使属性工厂与语言属性可用；`getPlatform()` 返回桌面平台。
- 多语言：`GfvApp.setLanguage(String)` 解析语言标签并调用 `setLocale`、刷新构造/命令字典/菜单/工具栏/代数区/输入栏/帮助/样式栏，再重绘视图；Options > Language 子菜单列出所有受支持语言。
- 偏好设置：`GfvPreferences` 将 `app.getPreferencesXML()` 写入用户目录（`gfv.prefs.dir` 系统属性可覆盖），并保存语言、最近文件与窗口尺寸；启动时在窗口显示前加载。Options 菜单的保存/恢复默认设置调用 `app.saveSettings()` / `app.restoreSettings()`。
- 工具输入对话框复用公共模型/处理器：`NumberInputHandler`、`NumberChangeSignInputHandler`、`SegmentHandler`、`SliderInputDialogModel`、`ButtonDialogModel`、`TextBuilder`、`RedefineInputHandler`、`DialogManager` 静态创建辅助方法；对话框均为 JavaFX 非模态工具窗，非法输入在对话框内提示并保持打开。
- 文本工具对话框沿用简化编辑器（JavaFX TextArea + LaTeX 复选框 + retex 预览），表单编辑器仍登记 FB-08。

**Tech Stack:** Java 17、JavaFX 17.0.6、Maven、JUnit 5。

**参考：** `docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`、`docs/gfv/swing-a2d-fallback.md`、GeoGebra 源 `source/desktop/desktop`、`source/shared/common`。

---

## Task 1: 属性树 JavaFX 渲染器与属性/设置对话框

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/property/GfvPropertyIcons.java`
- Create: `.../gui/property/GfvPropertyPanel.java`
- Create: `.../gui/property/GfvPropertiesDialog.java`
- Modify: `.../gui/GfvGuiManager.java`（打开属性/设置对话框、关闭全部对话框、属性占位替换）
- Modify: `.../gui/dialog/GfvDialogManager.java`（`showPropertiesDialog` 接入）
- Modify: `.../gui/contextmenu/GfvContextMenuGraphicsWindow.java`、`.../gui/algebra/GfvAlgebraView.java`、`.../main/GfvKeyDispatcher.java`（属性入口）

要点：
- `GfvPropertyPanel.render(PropertyView view)`：递归生成 JavaFX Node，配置/可见性委托用于刷新控件与显隐，所有写回使用 guarding 标志避免回调递归。
- 覆盖类型：Checkbox、Dropdown、ComboBox、TextField、TextArea、SingleSelectionIconRow、ColorSelectorRow、Slider、ExpandableList、RelatedPropertyViewCollection、HorizontalSplitView、ButtonWithIcon、ActionableButtonRow、ConnectedButtonGroup、GroupedIconButtonRow、MultiSelectionIconRow、TabList、DimensionRatioEditor、IconButtonRow、ImagePicker、ProbabilityResultRow、TabbedPageSelector。
- `GfvPropertyIcons`：`PropertyResource` → 小图标节点（复用已有 PNG 或自绘线型/点型/对齐等图形，找不到时回退简短文字）。
- `GfvPropertiesDialog`：支持对象属性（`PropertyViewFactory.propertyViewOfObjectSettings(app, geos, new ObjectSettingsSession.Context())`）与应用设置（`propertyViewOfAppSettings`）；按 `OptionType` 选初始页签；底部“关闭”按钮；跟踪对话框 Stage 并在 `closeAll` 关闭；关闭后 `detach()`、刷新菜单/样式栏/代数区。
- `GfvPropertiesDialog.openSettingsForOptionType(...)` 也供 Options > Advanced（GLOBAL）与绘图区右键使用。

## Task 2: 多语言、字号联动与偏好设置持久化

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/GfvPreferences.java`
- Modify: `.../GfvApp.java`（SuiteScope、`getPlatform`、`setLanguage`、`saveSettings`、`restoreSettings`、`updateUI`、窗口尺寸钩子）
- Modify: `.../gui/GfvMenuBar.java`（Language 子菜单、Advanced、Save/Reset Settings、Layout 对话框）
- Modify: `.../gui/GfvGuiManager.java`（`updateFonts` 应用字号、`onLanguageChanged`、最近文件持久化、设置保存/恢复、布局对话框）
- Modify: `.../ui/...`（`GfvAlgebraView`/`GfvToolbar`/`GfvInputHelpPanel`/`GfvAlgebraInput`/`GfvEuclidianStyleBar` 刷新钩子）
- Modify: `.../GeoFunVisApplication.java`（启动加载偏好设置）

要点：
- `GfvApp` 构造时注册 SuiteScope；`setLanguage(String)`：`Locale.forLanguageTag` → `setLocale(locale)` → `getKernel().updateConstructionLanguage()`、`resetCommandDict()`、`updateCommandDictionary()`、`guiManager.onLanguageChanged()`、`updateMenubar()`、`updateToolbar()`、`updateFonts()`、`updateStyleBar()`、重绘视图。
- Options > Language：`loc.getSupportedLanguages(false)` 全部语言（RadioMenuItem，当前语言选中）；Options > Advanced 打开设置对话框 GLOBAL 页签；Save Settings / Reset Default Settings（带确认）调用 `app.saveSettings()/restoreSettings()`。
- `GfvPreferences`：保存 `prefs.xml`（`getPreferencesXML()`）、`prefs.properties`（language、recent.N、window.width/height）；加载时 `setXML(xml, false)` 并应用语言、最近文件；保存失败不崩溃。
- 字号：`updateFonts()` 将根节点字号设置为 `app.getGUIFontSize()`（通过 CSS 变量/内联样式），代数区 LaTeX 字号随 `getFontSize()` 变化（清理缓存或按字号重渲染）。
- Layout 菜单项实现简单“布局”对话框：代数区/绘图区/输入栏/样式栏/工具栏开关 + 恢复默认 + 确定。

## Task 3: 工具输入/创建对话框与文本编辑对话框

**Files:**
- Modify: `.../gui/dialog/GfvDialogManager.java`（全面替换占位）
- Create: `.../gui/dialog/GfvInputDialogs.java`（通用数字/文本输入工具窗构建）
- Create: `.../gui/dialog/GfvSliderDialog.java`
- Create: `.../gui/dialog/GfvCheckboxCreationDialog.java`
- Create: `.../gui/dialog/GfvButtonDialog.java`
- Create: `.../gui/dialog/GfvTextInputDialog.java`
- Create: `.../gui/dialog/GfvLayoutDialog.java`

要点：
- 通用数字输入：标题、消息、初始值、可选“改变符号”复选框、错误提示行、确定/取消；确定 → `NumberInputHandler`/`NumberChangeSignInputHandler.processInput`，错误写入对话框，成功关闭。
- 几何创建流程：`showNumberInputDialogSegmentFixed`（`SegmentHandler.doSegmentFixedAsync`）、`showNumberInputDialogCirclePointRadius`（成功后 `AlgoDispatcher.circle`）、`showNumberInputDialogAngleFixed`（`DialogManager.createAngleFixed`）、`showNumberInputDialogRegularPolygon`（`makeRegularPolygon`）、`showNumberInputDialogRotate`（`rotateObject`）、`showNumberInputDialogDilate`（`NumberInputHandler` + `doDilate`）、`showNumberInputDialog` 两重载、`showAngleInputDialog`。
- 滑块创建：`SliderInputDialogModel` + 数字/角度切换、名称/最小值/最大值/步长字段、字段校验与错误提示、确定调用 `submit`。
- 复选框创建：标题输入 + 选中对象列表 + 添加可显示对象下拉；确定创建/更新 `GeoBoolean`、设置显示条件与标题、存储撤销。
- 按钮/输入框创建：`ButtonDialogModel` 标题、标题文字、点击脚本；输入框模式额外关联对象下拉。
- 重定义：覆写 `createRedefineDialog`，使用 `RedefineInputHandler`，错误留在对话框内。
- 文本编辑：实现 `TextInputDialog` 接口的 `GfvTextInputDialog`（TextArea + LaTeX 复选框 + retex 预览）；按 desktop `TextInputDialogD` 的输入包装与 `TextBuilder`/`changeGeoElement` 流程创建或修改文本；错误在对话框提示。
- 所有对话框 Stage 纳入 `openDialogs` 列表，`closeAll()` 统一关闭；`GfvGuiManager.closePopups` 仅关闭菜单弹窗。

## Task 4: 冒烟验证、文档与提交

**Files:**
- Modify: `.../GeoFunVisApplication.java`（冒烟断言：属性对话框打开/页签数、设置对话框、语言切换、偏好往返、数字输入对话框打开/关闭、整窗及属性对话框截图）
- Update: `docs/gfv/swing-a2d-fallback.md`（M3 状态与简化项）
- Update: `docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`（决策记录/阶段状态）

验收：
- `mvn -o clean test` 全部通过。
- `mvn -o -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=<circles.ggb>"` 输出含 `props=... settings=... language=... prefs=... inputDialog=...` 并输出 `GFV_SMOKE_OK`。
- 人工启动可：对象右键/编辑菜单/Ctrl+E 打开属性对话框修改样式、Options 切换语言/保存恢复设置、Options > Advanced 设置、工具创建滑块/复选框/文本/按钮、输入提示与错误处理正常。
