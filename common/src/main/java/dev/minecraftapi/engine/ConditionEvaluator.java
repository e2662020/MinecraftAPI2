package dev.minecraftapi.engine;

import dev.minecraftapi.engine.expression.ParsedCondition;
import dev.minecraftapi.engine.expression.ParsedCondition.*;
import dev.minecraftapi.event.ChatEvent;
import dev.minecraftapi.event.PlayerInfoSnapshot;
import dev.minecraftapi.event.ScoreboardEvent;

import java.util.regex.Pattern;

/**
 * 条件评估器 — 评估解析后的条件表达式是否匹配给定的事件。
 */
public final class ConditionEvaluator {

    /**
     * 评估单个条件是否匹配事件。
     *
     * @param condition 解析后的条件
     * @param event     事件对象（ChatEvent / PlayerInfoSnapshot / ScoreboardEvent）
     * @return 条件是否满足
     */
    public boolean evaluate(ParsedCondition condition, Object event) {
        if (event instanceof ChatEvent ce)         return evaluateChat(condition, ce);
        if (event instanceof PlayerInfoSnapshot pi) return evaluatePlayer(condition, pi);
        if (event instanceof ScoreboardEvent se)    return evaluateScoreboard(condition, se);
        return false;
    }

    // ==================== 聊天 ====================

    private boolean evaluateChat(ParsedCondition c, ChatEvent e) {
        if (!(c instanceof Chat chat)) return false;
        String text = e.plainMessage();
        return switch (chat.op()) {
            case "matches"  -> Pattern.compile(chat.value()).matcher(text).find();
            case "contains" -> text.contains(chat.value());
            case "equals"   -> text.equals(chat.value());
            default         -> false;
        };
    }

    // ==================== 玩家 ====================

    private boolean evaluatePlayer(ParsedCondition c, PlayerInfoSnapshot p) {
        return switch (c) {
            case PlayerCompare pc  -> evaluatePlayerCompare(pc, p);
            case PlayerContains pc -> evaluatePlayerContains(pc, p);
            default                -> false;
        };
    }

    private boolean evaluatePlayerCompare(PlayerCompare c, PlayerInfoSnapshot p) {
        double actual = switch (c.field()) {
            case "health"        -> p.health();
            case "maxHealth"     -> p.maxHealth();
            case "armor"         -> p.armor();
            case "armorToughness"-> p.armorToughness();
            case "food"          -> p.foodLevel();
            case "saturation"    -> p.saturation();
            case "xp"            -> p.xpProgress();
            case "level"         -> p.xpLevel();
            case "x"             -> p.x();
            case "y"             -> p.y();
            case "z"             -> p.z();
            default -> throw new IllegalArgumentException("Unknown player field: " + c.field());
        };
        return c.op().evaluate(actual, c.value());
    }

    private boolean evaluatePlayerContains(PlayerContains c, PlayerInfoSnapshot p) {
        if (c.field().equals("effects")) {
            return p.hasEffect(c.substring());
        }
        return false;
    }

    // ==================== 比分板 ====================

    private boolean evaluateScoreboard(ParsedCondition c, ScoreboardEvent e) {
        return switch (c) {
            case ScoreboardChanged sc -> sc.objective().equals(e.objectiveName());
            case ScoreboardCompare sc -> sc.objective().equals(e.objectiveName())
                                         && sc.op().evaluate(e.newValue(), sc.value());
            default                   -> false;
        };
    }
}
