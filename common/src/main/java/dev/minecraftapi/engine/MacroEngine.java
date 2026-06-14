package dev.minecraftapi.engine;

import dev.minecraftapi.engine.expression.ExpressionParser;
import dev.minecraftapi.engine.expression.ParsedCondition;
import dev.minecraftapi.error.ErrorBuffer;
import dev.minecraftapi.event.ChatEvent;
import dev.minecraftapi.event.PlayerInfoSnapshot;
import dev.minecraftapi.event.ScoreboardEvent;
import dev.minecraftapi.macro.Macro;
import dev.minecraftapi.macro.MacroLoader;
import dev.minecraftapi.macro.MacroRegistry;
import dev.minecraftapi.output.OutputManager;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 宏引擎 — 核心调度器。
 *
 * <p>监听游戏事件 → 匹配宏 → 评估触发条件 → 执行行动。
 */
public final class MacroEngine {

    private final ExpressionParser parser = new ExpressionParser();
    private final ConditionEvaluator evaluator = new ConditionEvaluator();
    private final TemplateEngine templateEngine = new TemplateEngine();
    private final OutputManager outputManager = new OutputManager();
    private final ErrorBuffer errorBuffer = new ErrorBuffer(1000);

    private final MacroRegistry registry = new MacroRegistry();
    private MacroLoader loader;

    // 玩家轮询：记录每个宏上次轮询时间
    private final Map<String, Long> lastPollTimes = new ConcurrentHashMap<>();
    // 预解析的条件缓存（macroId → condition list）
    private final Map<String, List<ParsedCondition>> conditionCache = new ConcurrentHashMap<>();

    private static final MacroEngine INSTANCE = new MacroEngine();

    public static MacroEngine getInstance() {
        return INSTANCE;
    }

    private MacroEngine() {}

    // ==================== 初始化 ====================

    public void initialize(Path macrosDir) {
        loader = new MacroLoader(macrosDir, changedFile -> {
            System.out.println("[MinecraftAPI] File changed: " + changedFile);
            reloadAll();
        });
        reloadAll();
        loader.startWatching();
    }

    public void reloadAll() {
        List<Macro> loaded = loader.loadAll();
        registry.replaceAll(loaded);
        rebuildCache();
        System.out.println("[MinecraftAPI] Loaded " + registry.size() + " macros");
    }

    private void rebuildCache() {
        conditionCache.clear();
        for (Macro m : registry.enabled()) {
            List<ParsedCondition> parsed = new ArrayList<>();
            for (String expr : m.triggers().conditions()) {
                try {
                    parsed.add(parser.parse(expr));
                } catch (Exception e) {
                    errorBuffer.add(m.id(), "Parse error: " + e.getMessage());
                }
            }
            conditionCache.put(m.id(), parsed);
        }
    }

    // ==================== 事件接口（由 Fabric 模块调用） ====================

    public void onChat(ChatEvent event) {
        for (Macro m : registry.enabled()) {
            if (m.triggers() == null) continue;
            List<ParsedCondition> conditions = conditionCache.get(m.id());
            if (conditions == null || conditions.isEmpty()) continue;
            if (evaluateConditions(m, conditions, event)) {
                executeActions(m, event, "chat");
            }
        }
    }

    public void onScoreboard(ScoreboardEvent event) {
        for (Macro m : registry.enabled()) {
            if (m.triggers() == null) continue;
            List<ParsedCondition> conditions = conditionCache.get(m.id());
            if (conditions == null || conditions.isEmpty()) continue;
            if (evaluateConditions(m, conditions, event)) {
                executeActions(m, event, "scoreboard");
            }
        }
    }

    /** 玩家轮询 tick — 由 Fabric ClientTickEvents 驱动 */
    public void playerPollTick(PlayerInfoSnapshot snapshot) {
        long now = System.currentTimeMillis();
        for (Macro m : registry.enabled()) {
            if (m.pollIntervalMs() <= 0) continue;
            if (m.triggers() == null) continue;

            long last = lastPollTimes.getOrDefault(m.id(), 0L);
            if (now - last < m.pollIntervalMs()) continue;
            lastPollTimes.put(m.id(), now);

            List<ParsedCondition> conditions = conditionCache.get(m.id());
            if (conditions == null || conditions.isEmpty()) continue;

            // 只检查含 player 条件的宏
            boolean hasPlayerCond = conditions.stream()
                .anyMatch(c -> c instanceof ParsedCondition.PlayerCompare
                              || c instanceof ParsedCondition.PlayerContains);
            if (!hasPlayerCond) continue;

            if (evaluateConditions(m, conditions, snapshot)) {
                executeActions(m, snapshot, "playerinfo");
            }
        }
    }

    // ==================== 条件评估 ====================

    private boolean evaluateConditions(Macro m,
                                        List<ParsedCondition> conditions,
                                        Object event) {
        boolean anyMatch = false;
        boolean allMatch = true;
        boolean isAll = m.triggers().isAll();

        for (ParsedCondition c : conditions) {
            boolean match = evaluator.evaluate(c, event);
            if (!isAll && match) return true;    // any → 一个满足即通过
            if (match) anyMatch = true;
            else allMatch = false;
        }
        return isAll ? allMatch : anyMatch;
    }

    // ==================== 行动执行 ====================

    private void executeActions(Macro m, Object event, String triggerSource) {
        // 构建模板上下文
        Map<String, Object> ctx = buildContext(event, triggerSource);

        for (Macro.ActionItem action : m.actions()) {
            try {
                // format 步骤 → 生成数据并在后续 output 中使用
                if ("format".equals(action.type())) {
                    String formatted = templateEngine.render(action.template(), ctx);
                    ctx.put("_output", formatted);
                    continue;
                }

                // output 步骤 → 使用最近的 format 结果（或 raw data）
                String data = ctx.containsKey("_output")
                    ? ctx.get("_output").toString()
                    : buildDefaultOutput(ctx);
                outputManager.execute(action, data);

            } catch (Exception e) {
                errorBuffer.add(m.id(), "Action [" + action.type() + "] error: " + e.getMessage());
            }
        }
    }

    private Map<String, Object> buildContext(Object event, String source) {
        Map<String, Object> ctx = new HashMap<>();
        ctx.put("triggerSource", source);

        if (event instanceof ChatEvent ce) {
            ctx.put("timestamp", ce.timestamp().toString());
            ctx.put("player.name", ce.playerName());
            ctx.put("player.uuid", ce.playerUuid());
            ctx.put("message.raw", ce.rawMessage());
            ctx.put("message.plain", ce.plainMessage());
        } else if (event instanceof ScoreboardEvent se) {
            ctx.put("timestamp", se.timestamp().toString());
            ctx.put("player.name", se.playerName());
            ctx.put("scoreboard.objective", se.objectiveName());
            ctx.put("scoreboard.value", se.newValue());
            ctx.put("scoreboard.previousValue", se.previousValue());
        } else if (event instanceof PlayerInfoSnapshot p) {
            ctx.put("timestamp", p.timestamp().toString());
            ctx.put("player.name", p.playerName());
            ctx.put("player.health", p.health());
            ctx.put("player.maxHealth", p.maxHealth());
            ctx.put("player.armor", p.armor());
            ctx.put("player.armorToughness", p.armorToughness());
            ctx.put("player.food", p.foodLevel());
            ctx.put("player.xp", p.xpProgress());
            ctx.put("player.level", p.xpLevel());
            ctx.put("player.effects", p.effects());
            ctx.put("player.x", p.x());
            ctx.put("player.y", p.y());
            ctx.put("player.z", p.z());
            ctx.put("player.dimension", p.dimension());
        }
        return ctx;
    }

    private String buildDefaultOutput(Map<String, Object> ctx) {
        return String.format("[%s] %s: %s",
            ctx.get("triggerSource"),
            ctx.get("player.name"),
            ctx.getOrDefault("message.plain", ctx.getOrDefault("scoreboard.value", "")));
    }

    // ==================== 公开 getter ====================

    public MacroRegistry registry() { return registry; }
    public ErrorBuffer errorBuffer() { return errorBuffer; }
    public MacroLoader loader() { return loader; }

    public void shutdown() {
        if (loader != null) loader.stopWatching();
        outputManager.shutdown();
    }
}
