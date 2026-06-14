package dev.minecraftapi.engine.expression;

/**
 * 已解析的条件表达式。
 * <p>由 ExpressionParser 从宏触发条件表达式字符串解析生成。
 * 支持三种数据源：chat、player、scoreboard。
 */
public sealed interface ParsedCondition {

    // ========== 聊天 ==========

    /** 聊天表达式：chat matches/contains/equals 'pattern' */
    record Chat(String op, String value) implements ParsedCondition {}

    // ========== 玩家 ==========

    /** 玩家数值比较：player.health {@code <} 10 */
    record PlayerCompare(String field, CompareOp op, double value) implements ParsedCondition {}

    /** 玩家字符串包含：player.effects contains 'POISON' */
    record PlayerContains(String field, String substring) implements ParsedCondition {}

    // ========== 比分板 ==========

    /** 比分板变动：scoreboard['deaths'] changed */
    record ScoreboardChanged(String objective) implements ParsedCondition {}

    /** 比分板数值比较：scoreboard['deaths'] {@code >} 5 */
    record ScoreboardCompare(String objective, CompareOp op, int value) implements ParsedCondition {}

    // ========== 操作符 ==========

    enum CompareOp {
        LT("<"), GT(">"), LTE("<="), GTE(">="), EQ("=="), NEQ("!=");

        private final String symbol;
        CompareOp(String s) { symbol = s; }

        public static CompareOp fromSymbol(String s) {
            for (var op : values()) if (op.symbol.equals(s)) return op;
            throw new IllegalArgumentException("Unknown compare operator: " + s);
        }

        public boolean evaluate(double a, double b) {
            return switch (this) {
                case LT  -> a <  b;
                case GT  -> a >  b;
                case LTE -> a <= b;
                case GTE -> a >= b;
                case EQ  -> a == b;
                case NEQ -> a != b;
            };
        }
    }
}
