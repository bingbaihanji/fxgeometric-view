# geo-sunsen-javafx

sunsen 插件框架与 GeoFunVis（GFV）JavaFX 界面的整合模块。

## 宿主能力

- `GfvPluginRuntime`：基于 sunsen `DefaultPluginManager` 加载 `plugins/` 目录 JAR，启动/停止插件并管理视图缓存。
- `GfvPlugins`：GFV 应用启动、退出与新窗口绑定的静态入口。
- `GfvPluginHost.api()`：插件访问宿主能力的静态入口，返回 `GfvHostApi`（绘图 API、视图开关、所属窗口）。
- `GfvDrawingHost`：把插件调用同步调度到 JavaFX 线程，执行 GeoGebra 命令、查询构造、删除/清空对象、设置视图与导出 PNG。

## 扩展点

| 扩展点 | 用途 |
|---|---|
| `GfvMenuExtension` | 在 `extendMenus(GfvMenuBarAccessor)` 中向 `GfvMenuIds` 标准菜单添加菜单项，或用 `getOrCreateMenu` 创建顶层菜单 |
| `GfvViewExtension` | 声明唯一视图 ID、标题与呈现方式（右侧扩展页签 `EXTRA_TAB` 或独立窗口 `WINDOW`），按需创建 JavaFX 节点 |

扩展实现使用 sunsen `@Extension` 标注；插件入口使用 `@Plugin` 并由 `sunsen-api` 注解处理器生成 `META-INF/plugin.json`。插件工程将 `sunsen-api`、`geo-sunsen-javafx` 及 JavaFX 依赖设为 `provided`，由宿主提供运行时类。

## 示例

参考 `geo-plugins` 工程中的 `geo-ai-mcp` 插件：通过 `GfvMenuExtension` 在 Tools 菜单添加“MCP 管理”，通过 `GfvViewExtension` 以独立窗口弹出管理面板。
