# GFV M2 经典面板实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 补齐 GeoGebra Classic 桌面版的核心界面面板：完整菜单栏、图标工具栏、代数区、输入栏（含命令补全/历史/帮助）、样式栏、右键菜单、撤销重做与全局快捷键，全部使用 JavaFX 实现并复用 GeoGebra 公共模型。

**Architecture:**
- `GfvGuiManager extends GuiManager` 作为 GUI 中心，持有 `GfvLayout`（BorderPane 布局）、`GfvMenuBar`、`GfvToolbar`、`GfvAlgebraView`、`GfvAlgebraInput`、`GfvEuclidianStyleBar`、`GfvDialogManager`、`GfvCopyPaste`、`GfvKeyDispatcher`。
- 代数区数据层复用 `AlgebraViewUIAdapter` + `AlgebraViewItems`（common 中面向多端 UI 的新抽象），JavaFX 视图负责分组、LaTeX 渲染、行内编辑、选择同步、上下文菜单。
- LaTeX 渲染复用 retex（经 `DrawEquationFx`/AWT 离屏缓冲生成 JavaFX 图像并缓存，沿用 FB-01）。
- 命令补全/帮助复用 `Localization` 命令字典与 `InputBarHelpPanel` 公共模型。
- 右键菜单复用 `ContextMenuGeoElement` 公共动作方法与 `ContextMenuFactory` 代数区菜单项。
- 公式编辑器（MathField）暂用 JavaFX `TextField` 纯文本，登记 FB-08。

**Tech Stack:** Java 17、JavaFX 17.0.6、Maven、JUnit 5。

**参考：** `docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`、`docs/gfv/swing-a2d-fallback.md`、GeoGebra 源 `source/desktop/desktop`、`source/shared/common`。

---

## Task 1: GUI 管理中心、布局与菜单/工具栏

**Files:**
- Create: `gfv-desktop/src/main/java/com/bingbaihanji/gfv/gui/GfvGuiManager.java`
- Create: `.../gui/GfvLayout.java`
- Create: `.../gui/GfvMenuBar.java`
- Create: `.../gui/GfvToolbar.java`
- Create: `.../gui/GfvIcon.java`
- Modify: `GfvApp.java`（`initGuiManager`、`getGuiManager`、`getAlgebraView` 等钩子）
- Modify: `GfvFrame.java`（布局交由 `GfvGuiManager`，窗口标题/关闭确认）

要点：
- `GfvGuiManager`：实现 `getToolbarDefinition/setToolBarDefinition` 与 `updateCheckBoxesForShowConstructionProtocolNavigation/newConstructionProtocolNavigation`；覆写 `initialize`、`getLayout/setLayout`、`hasAlgebraView`、`hasAlgebraViewShowing`、`attachAlgebraView/detachAlgebraView`、`showView/setShowView`、`setToolbarMode`、`updateToolbar`、`updateMenubar/updateMenubarSelection`、`updateActions`、`startEditing`、`openMenuInAVFor`、`setFocusedPanel`、`showPopupMenu/showPopupChooseGeo/showDrawingPadPopup`、`getAlgebraInput/updateAlgebraInput/clearInputbar/setInputText/replaceInputSelection`、`getInputHelpPanel`、`noMenusOpen`、`save/saveAs/saveCurrentFile`、`updateGUIafterLoadFile`、`getActiveEuclidianView`。
- `GfvLayout extends Layout`：`BorderPane`：顶部菜单栏+工具栏（可隐藏），中间 `SplitPane`（左侧代数区+帮助栏、右侧绘图区+样式栏），底部输入栏；支持 `showView/setShowView`（代数区）、输入栏显示、样式栏显示、axes/grid 设置；`Perspective` 基础字段读取；`getDockManager()` 返回 null（M3 完整冻结布局/多视图时替换）。
- `GfvMenuBar`：文件（新建/打开/最近/保存/另存为/导出占位/打印预览占位/退出）、编辑（撤销/重做/剪切/复制/粘贴/插入图片占位/属性…占位/全选/当前层/祖先/后代/反选/显示隐藏/显示隐藏标签/删除）、视图（代数区/绘图区/输入栏/样式栏/刷新视图/重新计算全部对象/布局…占位）、选项（小数位数、标签、字号、代数描述、语言占位、高级设置占位、保存/恢复默认设置占位）、工具（自定义工具栏/新建工具/管理工具占位禁用）、窗口、帮助（帮助、关于）；使用 `Localization.getMenu` 本地化文案；未实现的功能置灰并标注（M3/M4）。
- `GfvToolbar`：解析 `ToolBar.parseToolbarString`，按组生成图标按钮；图标来自 `geo-common` 资源 `icons_toolbar/p32/mode_<modeText>.png`（缺失用 p64/占位），弹窗列出组内工具（图标+本地化名称），支持 `setMode(int)` 同步选中；提示文案取 `app.getToolTooltipHTML(mode)`（去 HTML）。

## Task 2: 代数区

**Files:**
- Create: `.../gui/algebra/GfvAlgebraView.java`
- Create: `.../gui/algebra/GfvAlgebraHelperBar.java`
- Create: `.../gui/algebra/LatexNode.java`

要点：
- 内部使用 `AlgebraViewUIAdapter`（`setDelegates(this,this)`、`setVisible`）；实现 `AlgebraView`、`AlgebraViewUIDelegate`、`AlgebraViewItems.Listener` 接口。
- 行渲染：大理石显隐按钮（颜色取 `HeaderState`，点击 `items.marblePressed`）、LaTeX 输入/输出行（`LatexNode` 通过 retex 离屏渲染并缓存，失败降级纯文本）、滑块行（`Slider` + 播放按钮 → `sliderValueChanged`/`playButtonPressed`）、输出格式切换按钮（`outputFormatToggleButtonPressed`）。
- 分组显示：按 `AlgebraSettings.getTreeMode()`（DEPENDENCY/TYPE/LAYER/ORDER）分组生成标题行；辅助对象切换、代数描述样式切换时刷新；对 common `AlgebraViewUIAdapter` 增加小方法 `reload()` 以重新同步全部对象。
- 选择同步：监听 `SelectionManager.addListener` 与视图行点击 `items.select(item)`；Ctrl/Shift 多选；双击行内编辑（TextField，提交 `AlgebraProcessor.changeGeoElement`）；Esc 取消。
- 右键菜单：`ContextMenuFactory.makeAlgebraContextMenu` + `AlgebraContextMenuActionHandler`（实现其 `Delegate`，属性对话框暂提示 M3）。
- 辅助栏：辅助对象开关、排序方式菜单、代数描述菜单（复用 `AlgebraStyle.getAvailableValues`）。

## Task 3: 输入栏与输入帮助

**Files:**
- Create: `.../gui/inputbar/GfvAlgebraInput.java`
- Create: `.../gui/inputbar/GfvInputField.java`
- Create: `.../gui/inputbar/GfvInputHelpPanel.java`

要点：
- 输入栏：标签+文本框+帮助切换按钮（错误时提示）；Enter 走 `kernel.getInputPreviewHelper()` + `AlgebraProcessor.processAlgebraCommandNoExceptionHandling`（移植 `InputBarCallback` 逻辑）；错误显示红色边框/提示并在历史记录保留。
- `GfvInputField`：命令补全（命令字典+数学函数，前缀匹配，PopupControl 列表，Up/Down 选择，Enter/Tab 接受，Esc 关闭）；输入历史（Up/Down）；文本变化触发预览（`InputPreviewHelper.updatePreviewFromInputBar`）。
- `GfvInputHelpPanel`：基于 `InputBarHelpPanel` 公共模型构建分类命令列表，双击/回车插入 `Cmd[]` 到输入栏；错误命令定位。

## Task 4: 样式栏、右键菜单、复制粘贴与对话框占位

**Files:**
- Create: `.../gui/stylebar/GfvEuclidianStyleBar.java`
- Create: `.../gui/contextmenu/GfvContextMenuGeoElement.java`
- Create: `.../gui/contextmenu/GfvContextMenuGraphicsWindow.java`
- Create: `.../util/GfvCopyPaste.java`（移植 desktop `CopyPasteD`，剪贴板使用 JavaFX `Clipboard`/内部 XML）
- Create: `.../gui/dialog/GfvDialogManager.java`（继承 `DialogManagerNoGui`，重命名/重定义/属性占位用 JavaFX 对话框）

要点：
- 样式栏：按钮区（显示/隐藏对象、显示/隐藏标签、固定、颜色、线型/线宽、点样式/大小、标签样式、文字粗斜体/字号、删除大小、坐标轴、网格、标准视图、点捕捉）；目标对象来自 `EuclidianStyleBarSelection`；动作调用 `EuclidianStyleBarStatic` 对应方法；无选中/不同模式时显示默认样式或视图按钮。
- 右键菜单：`GfvContextMenuGeoElement` 扩展 `ContextMenuGeoElement`，菜单项覆盖坐标形式、直线方程、圆锥方程、显示/隐藏、标签、追踪、动画、辅助对象、固定、钉住、重命名、编辑、删除、属性（占位）；`GfvContextMenuGraphicsWindow` 提供坐标轴/网格/标准视图/缩放等；`showPopupChooseGeo` 选择重叠对象。
- 工具栏与右键菜单在 `EuclidianViewFx` 的 Canvas 坐标转换为屏幕坐标弹出 JavaFX `ContextMenu`。

## Task 5: 快捷键、撤销重做与冒烟验证

**Files:**
- Create: `.../main/GfvKeyDispatcher.java`（继承 `GlobalKeyDispatcher`）
- Modify: `GeoFunVisApplication.java`（冒烟测试扩展：菜单/工具栏/代数区/输入命令/撤销重做校验及整窗截图）
- Update: `docs/gfv/swing-a2d-fallback.md`（FB-08 公式编辑器）、架构设计文档阶段状态

要点：
- `GfvKeyDispatcher`：在 Scene 上过滤 `KEY_PRESSED`/`KEY_TYPED`：文本输入控件不拦截；翻译 JavaFX KeyCode→`KeyCodes`，调用 `handleGeneralKeys`/`handleSelectedGeosKeys`；实现 `handleEnter`（聚焦输入栏）、`handleCtrlShiftN`、`createNewWindow`（占位）、`showPrintPreview`（占位）、`copyDefinitionsToInputBarAsList`、`openToolHelp`。
- 菜单与快捷键驱动 `GuiManager.undo/redo`（已由公共类实现），`updateActions` 刷新启用状态。
- 冒烟测试：加载 `.ggb` 后断言菜单 7 个、工具栏按钮数>0、代数区行数>0；经输入栏接口执行一条命令（如 `C=(2,3)`）并撤销/重做校验对象数；截取整窗 PNG。

## 验收

- `mvn -o clean test` 全部通过。
- `mvn -o -pl gfv-desktop javafx:run -Djavafx.args="--smokeTest=<circles.ggb>"` 输出 `GFV_SMOKE_OK`，整窗截图包含菜单/工具栏/代数区/绘图区/输入栏/样式栏。
- 人工启动可：点击工具栏切换工具、绘图区右键菜单、代数区显示/隐藏/选择/编辑、输入栏输入命令并补全、撤销重做、View/Options 菜单切换。
