# MinecraftAPI 设计计划

> 最后更新: 2026-06-14
> 状态: ✅ 全部完成 — `:common:test` + `:v1_21_4:build` BUILD SUCCESSFUL — 18 classes in jar (94KB)

## 一、项目定位

| 决策             | 结论                                                              |
| --------------- | --------------------------------------------------------------- |
| 平台             | **Fabric 客户端模组**（仅客户端，不考虑服务端）                         |
| Minecraft 版本   | **1.20+ 全版本覆盖**（1.20 / 1.20.4 / 1.20.5 / 1.20.6 / 1.21 / 1.21.4） |
| 语言             | Java 21                                                          |
| 多版本策略       | **多模块 Gradle**（common + 每版本一个子模块，各版本独立 Mixin）         |

### 1.1 模块结构

```
MinecraftAPI2/
├── common/                    ← 核心逻辑（版本无关）
│   └── src/main/java/.../minecraftapi/
│       ├── engine/            ← MacroEngine, ConditionEvaluator, 模板引擎
│       ├── event/             ← ChatEvent, ScoreboardEvent, PlayerInfoSnapshot
│       ├── output/            ← WebSocket, API, File, Table 输出
│       ├── macro/             ← MacroLoader, MacroRegistry
│       ├── config/            ← 配置文件读写（WatchService 热加载）
│       └── bridge/            ← 版本桥接接口（由各版本子模块实现）
├── ui/                        ← UI 框架（BBS MOD 风格，版本无关）
│   └── src/main/java/.../minecraftapi/ui/
│       ├── framework/         ← UIScreen, UIBaseMenu, UIElement, Batcher2D
│       ├── elements/          ← UIButton, UILabel, UIPanel, UIScrollView, UIToggle
│       ├── screens/           ← MacroEditMenu, SettingsMenu, UIJsonEditor
│       └── notifications/     ← UINotifications
├── v1_20_4/                   ← 1.20 – 1.20.4（ChatHud 旧路径）
├── v1_20_5/                   ← 1.20.5 – 1.20.6（组件系统大改）
├── v1_21/                     ← 1.21 – 1.21.3
└── v1_21_4/                   ← 1.21.4+
```

## 二、宏（Macro）数据模型

### 2.1 总体结构

一个宏 = 触发条件 + 行动列表。只有两大类元素，触发后按顺序执行行动。

```json
{
  "id": "low-health-alert",
  "name": "低血量警报",
  "enabled": true,
  "pollIntervalMs": 5000,
  "triggers": {
    "logic": "any",              // "all" = 全满足触发, "any" = 任一满足触发
    "conditions": [
      "chat matches '\\[战斗\\].*'",
      "player.health < 10",
      "scoreboard['deaths'] changed",
      "chat contains '/tp'",
      "player.effects contains 'POISON'"
    ]
  },
  "actions": [
    { "type": "format", "template": "{player.name} 血量: {player.health}" },
    { "type": "output.file", "path": "logs/alert.txt", "mode": "append" },
    { "type": "output.websocket", "url": "ws://localhost:8080/alerts" },
    { "type": "output.table", "path": "data/deaths.csv", "columns": ["player", "deaths"], "operation": "upsert" },
    { "type": "output.api", "url": "http://localhost:3000/api/alert", "method": "POST" }
  ]
}
```

### 2.2 触发条件（Triggers）

* **logic**: `"all"`（全部满足）/ `"any"`（满足其一）

* **conditions**: 统一表达式字符串数组

* 表达式格式: `<数据源> <操作符> <值>`

| 数据源          | 支持的操作符                                       | 示例                             |
| ------------ | -------------------------------------------- | ------------------------------ |
| `chat`       | `matches`, `contains`, `equals`              | `chat matches '\\[BOSS\\].*'`  |
| `player`     | `<`, `>`, `<=`, `>=`, `==`, `!=`, `contains` | `player.health < 10`           |
| `scoreboard` | `changed`, `<`, `>`, `<=`, `>=`, `==`, `!=`  | `scoreboard['deaths'] changed` |

### 2.3 行动（Actions）

| 行动类型               | 用途             | 关键字段                                                               |
| ------------------ | -------------- | ------------------------------------------------------------------ |
| `format`           | 模板转换数据（可选，可多次） | `template` (花括号变量)                                                 |
| `output.file`      | 本地文本文件         | `path`, `mode` (append/overwrite)                                  |
| `output.table`     | 结构化表格（CSV）     | `path`, `columns`, `operation` (insert/upsert), `key` (upsert 匹配列) |
| `output.websocket` | 实时推送           | `url`, `format` (json/text)                                        |
| `output.api`       | HTTP 请求        | `url`, `method`, `headers`                                         |

### 2.4 模板变量

| 触发源        | 可用变量                                                                                                                                                                                                                                                       |
| ---------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| chat       | `{timestamp}`, `{player.name}`, `{player.uuid}`, `{message.raw}`, `{message.plain}`                                                                                                                                                                        |
| scoreboard | `{timestamp}`, `{player.name}`, `{scoreboard.objective}`, `{scoreboard.value}`, `{scoreboard.previousValue}`                                                                                                                                               |
| playerinfo | `{timestamp}`, `{player.name}`, `{player.health}`, `{player.maxHealth}`, `{player.armor}`, `{player.armorToughness}`, `{player.food}`, `{player.xp}`, `{player.level}`, `{player.effects}`, `{player.x}`, `{player.y}`, `{player.z}`, `{player.dimension}` |

### 2.5 轮询间隔

* 玩家信息类触发条件需要轮询，由各宏独立的 `pollIntervalMs` 控制

* 聊天和比分板由 Mixin 事件驱动，不需要轮询

* 轮询实现：**Fabric API `ClientTickEvents.START_CLIENT_TICK`**
  * 每 tick 检查 `System.currentTimeMillis() - lastPoll > intervalMs`
  * 只在有宏启用 polling 时才注册监听器，零额外开销
  * 主线程执行，无竞态安全问题

## 三、存储与热加载

| 决策        | 结论                                  |
| --------- | ----------------------------------- |
| 存储位置      | `config/minecraftapi/macros/*.json` |
| 启用/禁用状态   | 存在宏文件中（`"enabled": true/false`）     |
| 热加载       | Java `WatchService` 监听目录，文件变更自动重载   |
| 一键全启用/全禁用 | 运行时覆盖，不写回文件（除非用户主动保存）               |

## 四、表达式引擎

* **方案**: 手写简单解析器（<sub>200-300 行）

* **理由**: 零依赖，语法可控，报错友好

## 五、UI 框架

### 5.1 整体架构

```
UIScreen (Minecraft Screen 桥梁)
  └─ UIBaseMenu (菜单容器)
       ├─ main (UIElement 树)    — 主内容层
       ├─ overlay (UIElement 树)  — 浮层（通知、右键菜单）
       └─ UIContext               — 单帧渲染/输入上下文
            ├─ Batcher2D          — 2D 绘制工具（box/frame/scissor/text）
            ├─ Area viewport      — 视口剪裁
            ├─ mouseX/Y/button    — 鼠标状态
            └─ keyCode/scanCode   — 键盘状态
```

**核心理念**: Screen 只做 Minecraft 事件桥接，真正的 UI 逻辑在 UIBaseMenu 中，所有元素构成一棵 UIElement 树。

### 5.2 文件结构

```
ui/
├── framework/          ← BBS MOD 架构核心（9 个类）
│   ├── Area.java             位置尺寸纯数据结构
│   ├── Batcher2D.java        2D 绘制工具集
│   ├── Colors.java           语义化分层颜色体系
│   ├── EventPropagation.java 事件传播策略枚举
│   ├── IUIElement.java       UI 元素接口
│   ├── UIBaseMenu.java       菜单容器（main + overlay 双层）
│   ├── UIContext.java        单帧渲染/输入上下文
│   ├── UIElement.java        元素基类（树结构 + 事件分发 + 渲染）
│   ├── UIRenderingContext.java  Batcher2D 包装
│   └── UIScreen.java         Minecraft Screen 桥梁
├── elements/           ← 通用 UI 组件（6 个类）
│   ├── UIButton.java
│   ├── UIContextMenu.java
│   ├── UILabel.java
│   ├── UIPanel.java
│   ├── UIScrollView.java    （带 scissor 裁剪 + 滚动条）
│   └── UIToggle.java
├── screens/            ← 业务界面（6 个类）
│   ├── MacroEditMenu.java       宏编辑器主界面
│   ├── SettingsMenu.java        设置面板（自绘输入框，不依赖 TextFieldWidget）
│   ├── UIJsonEditor.java        JSON 语法高亮编辑器
│   ├── UIMacroListSidebar.java  宏列表侧栏
│   ├── UIStepEditor.java        图形化步骤编辑器
│   └── UITabBar.java            Tab 切换栏
├── notifications/      ← 通知系统
│   └── UINotifications.java    右上角弹出式通知队列
└── utils/
    └── I18nHelper.java          轻量化 i18n
```

### 5.3 UIElement 树与事件传播

**树结构**: 每个 UIElement 有 `parent` 和 `children`。渲染和事件沿树向下分发。

**事件分发规则**:

1. 子节点优先（反向遍历 children 保证 Z 序正确，上层先处理）
2. 子节点返回 `null` → 事件继续传播
3. 子节点返回自身 → 已处理，停止传播
4. `EventPropagation` 枚举控制冒泡：

   * `PASS` — 允许冒泡

   * `BLOCK` — 始终阻止

   * `BLOCK_INSIDE` — 仅在鼠标在区域内阻止

**渲染流程**:

```
UIScreen.render() → 填暗色背景
  → main.render(ctx)    // 遍历 UIElement 树
    → child.render(ctx) // 深度优先
  → overlay.render(ctx) // 浮层在最上层
    → UINotifications.render()
```

### 5.4 UI 触发方式

* 默认快捷键: **F7** 打开宏编辑器，**F8** 打开设置面板（可在按键设置中修改）

* 聊天指令: `/macro edit`, `/macro settings`, `/macro reload`, `/macro toggle-all`, `/macro toggle <id>`

* Mod Menu 集成: `ModMenuIntegration implements ModMenuApi`

**F7/F8 按键修复**:
关键 bug：`wasPressed()` 会消费按键事件。必须先检查 `canOpenScreen`（当前是否允许打开），再调用 `wasPressed()`。使用 `while` 循环（BBS MOD 模式）防止一帧内多次按键丢失。

```java
// ✅ 正确顺序
boolean canOpenScreen = client.currentScreen == null ||
    client.currentScreen instanceof TitleScreen;
if (canOpenScreen) {
    while (keyMacroEditor.wasPressed()) openMacroEditor(client);
    while (keySettings.wasPressed()) openSettings(client);
}
```

### 5.5 宏编辑器界面

```
┌─ Header (Chrome) ───────────────────────────┐
│  [宏名称]                        [保存][关闭]│
├──────┬───────────────────────────────────────┤
│宏列表│ [文本编辑] [图形编辑]                │
│      ├───────────────────────────────────────┤
│ ● moc│                                       │
│ ● moc│         JSON 编辑器 / 图形编辑器       │
│ ● moc│                                       │
│      │                                       │
└──────┴───────────────────────────────────────┘
```

### 5.6 主题色体系

采用 **BBS 风格语义化分层表面色**（`ui/framework/Colors.java`）：

| 语义层              | HEX       | 用途          |
| ---------------- | --------- | ----------- |
| `CHROME`         | `#111316` | 最上层：标题栏、工具栏 |
| `BASE`           | `#171a1f` | 主背景         |
| `RAISED`         | `#1d2127` | 面板/卡片       |
| `DEEP`           | `#0f1217` | 凹陷：输入框背景    |
| `EDITOR_BG`      | `#0a0c10` | 编辑器区域       |
| `DIVIDER`        | `#30353d` | 分割线         |
| `ACCENT`         | `#0DBF76` | 强调色/主绿      |
| `TEXT_PRIMARY`   | `#F0F0F0` | 主文本         |
| `TEXT_SECONDARY` | `#9099a4` | 次要文本        |
| `TEXT_MUTED`     | `#606870` | 禁用/弱化文本     |
| `DANGER`         | `#E06C75` | 错误          |
| `SUCCESS`        | `#98C379` | 成功          |

**绘制工具** (`Batcher2D`):

* `box(x1, y1, x2, y2, color)` — 实心矩形

* `frame(...)` — 仅边框

* `hLine / vLine` — 横/竖线

* `centeredText(text, area, color)` — 居中文字

* `scissor / unscissor` — 视口剪裁

### 5.7 设置面板

```
┌─ 居中面板 (RAISED) ────────────────────────┐
│  MinecraftAPI 设置                           │
│  ═══════════════ (绿色强调线)               │
│  宏目录路径   [                        ]     │
│  轮询间隔(ms) [                        ]     │
│  输出格式     [                        ]     │
│  ─────────────────────────────────            │
│               [重置] [返回] [保存]            │
└──────────────────────────────────────────────┘
```

* 使用自绘 `UIInputField`（内嵌类），不依赖 Minecraft `TextFieldWidget`

* 输入框支持焦点切换、光标定位、Backspace/Delete/方向键

* 保存/重置后通过 `UINotifications` 弹出右上角通知

设置存储位置：`config/minecraftapi/settings.json`

## 六、架构

### 6.1 版本桥接

每个版本子模块只包含 Mixin + 监听器注册，common 模块通过接口消费事件数据：

```
common/bridge/
├── ChatListener.java          ← 接口: onChatMessage(ChatEvent)
├── ScoreboardListener.java    ← 接口: onScoreboardUpdate(ScoreboardEvent)
└── PlayerPollListener.java    ← 接口: onPlayerTick(PlayerInfoSnapshot)

v1_20_4/v1_20_5/v1_21/v1_21_4/
└── mixin/
    ├── ChatHudMixin.java          ← @Inject target="addMessage" → 实现 ChatListener
    └── ScoreboardMixin.java       ← @Inject target="onScoreboardPlayerUpdate" → 实现 ScoreboardListener
```

- 各版本子模块仅包含 Mixin + 对应的 fabric.mod.json
- common 引入 Fabric API，通过 `ClientTickEvents` 做玩家轮询
- 所有事件数据类（ChatEvent, ScoreboardEvent, PlayerInfoSnapshot）放在 common，全版本共享

### 6.2 宏引擎

```
MacroEngine (单例)
  ├─ MacroLoader         — 加载/热重载 JSON 文件
  ├─ MacroRegistry        — 内存中的宏注册表
  ├─ TriggerDispatcher    — 接收 Mixin 事件，匹配触发条件
  ├─ ConditionEvaluator   — 评估表达式
  ├─ StepExecutor         — 按序执行行动
  └─ OutputManager        — 管理输出连接
```

数据流:

```
Mixin 事件 → TriggerDispatcher → 匹配宏 → ConditionEvaluator → 通过？
  → StepExecutor → FormatAction → OutputFileAction → OutputWSAction → OutputAPIAction
```

### 6.2 事件模型

```java
record ChatEvent(Instant timestamp, String playerName, String playerUuid,
    String rawMessage, String plainMessage, MessageType type) {}

record ScoreboardEvent(Instant timestamp, String playerName,
    String objectiveName, int previousValue, int newValue) {}

record PlayerInfoSnapshot(Instant timestamp, String playerName, String playerUuid,
    float health, float maxHealth, int armor, float armorToughness,
    int foodLevel, float saturation, int xpLevel, float xpProgress,
    List<String> effects, double x, double y, double z, String dimension) {}
```

### 6.3 UI 架构

**设计参考**: [BBS MOD](https://github.com/Wemppy4/bbs-mod) (mchorse/bbs-mod)，Fabric 客户端模组 UI 框架。

**BBS MOD 核心概念**:

| 概念        | BBS 类                                    | 本项目的实现                               |
| --------- | ---------------------------------------- | ------------------------------------ |
| Screen 桥梁 | `UIScreen extends Screen`                | `ui/framework/UIScreen.java`         |
| 菜单容器      | `UIBaseMenu` (main + overlay)            | `ui/framework/UIBaseMenu.java`       |
| 元素基类      | `UIElement` (Area + children + 事件)       | `ui/framework/UIElement.java`        |
| 全局上下文     | `UIContext` (mouse/key/tooltip)          | `ui/framework/UIContext.java`        |
| 位置尺寸      | `Area` (x, y, w, h)                      | `ui/framework/Area.java`             |
| 绘制工具      | `Batcher2D` (box/text/clip)              | `ui/framework/Batcher2D.java`        |
| 颜色体系      | `Colors` + `BBSSettings.getThemeColor()` | `ui/framework/Colors.java`           |
| 事件传播      | `EventPropagation` (PASS/BLOCK)          | `ui/framework/EventPropagation.java` |
| 元素接口      | `IUIElement` (render/mouse/key)          | `ui/framework/IUIElement.java`       |

**架构对比（旧 vs 新）**:

| 方面        | 旧架构（已废弃）                     | 新架构（BBS MOD 风格）                       |
| --------- | ---------------------------- | ------------------------------------- |
| Screen 基类 | `UICustomScreen` 管理 widget 树 | `UIScreen` 只做事件桥接                     |
| 内容容器      | Screen 即容器                   | `UIBaseMenu` 三层结构                     |
| 事件处理      | `boolean` 返回值                | `IUIElement` 返回值 + `EventPropagation` |
| 绘制        | 直接 `ctx.fill/drawText`       | `Batcher2D` 封装                        |
| 颜色        | `ThemeColors` 常量             | `Colors` 语义化分层                        |
| 上下文       | 参数传递 `(ctx, mouseX, mouseY)` | `UIContext` 统一管理                      |
| 滚动        | 无剪裁                          | `UIScrollView` + scissor              |
| 输入框       | 依赖 `TextFieldWidget`         | 自绘 `UIInputField`                     |
| 通知        | `UIErrorNotification`        | `UINotifications` 全局通知队列              |
| 布局        | 手动计算 `SIDEBAR_W + 10`        | `Area` 定位                             |

**设计决策**: 裁剪 BBS MOD 框架至项目所需最小子集（24 个类），去掉 Flex/Resizer 弹性布局、L10n 国际化系统、KeybindManager 等复杂功能，保留核心的 UIElement 树结构和事件传播机制。

## 七、Mixin 注入目标

| 数据源  | 目标类                                         | 注入方法                            |
| ---- | ------------------------------------------- | ------------------------------- |
| 聊天消息 | `ChatHud`                                   | `addMessage`                    |
| 比分板  | `ClientPlayNetworkHandler`                  | `onScoreboardPlayerUpdate`      |
| 玩家信息 | 定时轮询 `MinecraftClient.getInstance().player` | 非 Mixin，由宏的 `pollIntervalMs` 控制 |

## 八、输出实现

| 输出类型      | 实现方式                                                    |
| --------- | ------------------------------------------------------- |
| file      | `Files.writeString()` 即开即关                              |
| table     | CSV 文件（先不做 SQLite）                                      |
| websocket | `java.net.http.WebSocket`，连接池 + 自动重连（指数退避 1s→2s→4s→30s） |
| api       | `java.net.http.HttpClient` 异步请求，支持可选重试次数                |

## 九、错误处理

* 运行时错误 → 内存错误缓冲区 + 写入 `error.log`

* 打开宏编辑器时 → 检查错误缓冲区 → 弹出深色通知框（宏名 + 错误信息）

* 修复后 → 清除对应宏错误标记

## 十、i18n 本地化

* 所有 UI 文字通过 Minecraft 语言文件引用（`assets/minecraftapi/lang/zh_cn.json`）

* 先做中文，架构预留多语言

## 十一、测试策略

* 纯逻辑部分（表达式引擎、模板引擎、宏加载器、CSV 操作）→ JUnit 5 单元测试

* Mixin 注入 + UI 渲染 → 实机验证

* 核心逻辑目标覆盖率 80%+

## 十二、实现阶段

### Phase 1: 核心引擎（无 UI）✅

* 目录结构搭建

* 事件模型（`ChatEvent`, `ScoreboardEvent`, `PlayerInfoSnapshot`）

* 表达式解析器 + `ConditionEvaluator`

* 模板引擎（花括号变量替换）

* 宏加载器（JSON 解析 + `WatchService` 热加载）

* `MacroEngine`（注册表 + 调度器）

* Mixin 注入（`ChatHud.addMessage`, `onScoreboardPlayerUpdate`, 玩家轮询）

* 输出实现（file, table/CSV, websocket, api）

* 错误处理（缓冲区 + `error.log`）

### Phase 2: UI 框架 ✅

* </sub><sub>`UICustomScreen` + `UIBaseMenu`</sub><sub> → **BBS MOD 风格** **`UIScreen`** **+** **`UIBaseMenu`**

* 基础组件（`UIPanel`, `UIButton`, `UIToggle`, `UILabel`, `UIScrollView`）

* 右键菜单（`UIContextMenu`）

* 宏列表侧栏（`UIMacroListSidebar`）

* Tab 切换（`UITabBar`）

* 绘制工具 `Batcher2D`（box / frame / scissor / text）

* 语义化颜色体系 `Colors`（CHROME / BASE / RAISED / DEEP / EDITOR\_BG）

* 全局通知系统 `UINotifications`

* 事件传播策略 `EventPropagation`

### Phase 3: 编辑器 ✅

* `UIJsonEditor`（行号 + JSON 语法高亮 + Ctrl+S + 错误提示）

* `UIStepEditor`（图形化触发条件编辑 + 行动列表编辑）

* `MacroEditMenu`（侧栏 + Tab + 编辑器完整界面）

* `SettingsMenu`（自绘输入框，不依赖 TextFieldWidget）

* 快捷键 F7/F8 + 指令 `/macro ...`

* **F7/F8 按键 bug 修复**：`wasPressed()` 消费顺序修正

### Phase 4: 完善 ✅

* 通知系统（UINotifications）✅
* 错误日志（error.log）✅
* 快捷键 F7/F8（KeyBinding）✅
* 聊天指令 /macro ✅
* 一键全启用/全禁用 ✅
* 宏编辑器新建/删除 ✅
* I18n（zh_cn.json + en_us.json）✅
* ModMenu 集成 ✅

* 错误日志查看按钮（待添加到 SettingsMenu）

* i18n 语言切换（`I18nHelper` 已预留架构，待语言文件完整加载）

* 一键全启用/全禁用（引擎已实现，UI 待添加按钮）

* 宏编辑器中新建/删除宏按钮

* 实机测试 + 打磨
