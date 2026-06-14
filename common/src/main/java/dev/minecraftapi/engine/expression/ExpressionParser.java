package dev.minecraftapi.engine.expression;

import java.util.ArrayList;
import java.util.List;

/**
 * 宏触发条件表达式解析器。
 *
 * <p>支持的表达式格式：
 * <ul>
 *   <li>{@code chat matches 'regex'} — 聊天匹配正则</li>
 *   <li>{@code chat contains 'text'} — 聊天包含子串</li>
 *   <li>{@code chat equals 'text'} — 聊天精确匹配</li>
 *   <li>{@code player.&lt;field&gt; &lt;op&gt; &lt;value&gt;} — 玩家数值比较</li>
 *   <li>{@code player.&lt;field&gt; contains 'text'} — 玩家字符串包含</li>
 *   <li>{@code scoreboard['name'] changed} — 比分板变动</li>
 *   <li>{@code scoreboard['name'] &lt;op&gt; &lt;value&gt;} — 比分板数值比较</li>
 * </ul>
 */
public final class ExpressionParser {

    /**
     * 解析一条条件表达式。
     *
     * @param expression 原始表达式字符串
     * @return 解析后的条件
     * @throws ExpressionParseException 表达式格式不合法
     */
    public ParsedCondition parse(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new ExpressionParseException("expression is empty");
        }

        List<String> tokens = tokenize(expression.trim());
        if (tokens.isEmpty()) {
            throw new ExpressionParseException("expression is empty");
        }

        String source = tokens.get(0);

        // chat 表达式
        if (source.equals("chat")) {
            return parseChat(tokens);
        }

        // player 表达式
        if (source.startsWith("player.")) {
            return parsePlayer(source, tokens);
        }

        // scoreboard 表达式
        if (source.startsWith("scoreboard[")) {
            return parseScoreboard(source, tokens);
        }

        throw new ExpressionParseException("Unknown data source: " + source);
    }

    // ==================== 分词 ====================

    /**
     * 将表达式字符串分词。
     * <p>规则：
     * <ul>
     *   <li>空格分词</li>
     *   <li>单引号括起的部分作为整体（支持 \\' 转义）</li>
     *   <li>{@code scoreboard['name']} 整体识别为单个 token</li>
     * </ul>
     */
    private List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        int len = input.length();

        while (i < len) {
            char c = input.charAt(i);

            // 跳过空格
            if (c == ' ') { i++; continue; }

            // scoreboard['...'] — 整体作为一个 token
            if (c == 's' && input.startsWith("scoreboard[", i)) {
                int end = input.indexOf("]", i);
                if (end == -1) throw new ExpressionParseException("Unclosed scoreboard bracket");
                tokens.add(input.substring(i, end + 1));
                i = end + 1;
                continue;
            }

            // 单引号字符串
            if (c == '\'') {
                i++; // 跳过起始引号
                StringBuilder sb = new StringBuilder();
                while (i < len) {
                    char ch = input.charAt(i);
                    if (ch == '\\' && i + 1 < len) {
                        sb.append(input.charAt(i + 1));
                        i += 2;
                    } else if (ch == '\'') {
                        i++;
                        break;
                    } else {
                        sb.append(ch);
                        i++;
                    }
                }
                tokens.add(sb.toString());
                continue;
            }

            // 普通 token — 读到下一个空格
            int start = i;
            while (i < len && input.charAt(i) != ' ') i++;
            tokens.add(input.substring(start, i));
        }

        return tokens;
    }

    // ==================== 各类型解析 ====================

    private ParsedCondition parseChat(List<String> tokens) {
        requireTokenCount(tokens, 3, "chat expression");
        String op = tokens.get(1);
        String value = tokens.get(2);

        return switch (op) {
            case "matches"  -> new ParsedCondition.Chat("matches", value);
            case "contains" -> new ParsedCondition.Chat("contains", value);
            case "equals"   -> new ParsedCondition.Chat("equals", value);
            default -> throw new ExpressionParseException("Unknown chat operator: " + op);
        };
    }

    private ParsedCondition parsePlayer(String source, List<String> tokens) {
        String field = source.substring("player.".length());
        if (field.isEmpty()) throw new ExpressionParseException("Player field is empty");

        requireTokenCount(tokens, 3, "player expression");

        String op = tokens.get(1);
        String rawValue = tokens.get(2);

        // 字符串包含操作符
        if (op.equals("contains")) {
            return new ParsedCondition.PlayerContains(field, rawValue);
        }

        // 数值比较操作符
        try {
            ParsedCondition.CompareOp cmp = ParsedCondition.CompareOp.fromSymbol(op);
            double value = Double.parseDouble(rawValue);
            return new ParsedCondition.PlayerCompare(field, cmp, value);
        } catch (IllegalArgumentException e) {
            throw new ExpressionParseException(
                "Unknown operator or invalid value: " + op + " " + rawValue);
        }
    }

    private ParsedCondition parseScoreboard(String source, List<String> tokens) {
        // 提取 scoreboard['name'] 中的 name
        String objective = source.substring("scoreboard[".length(), source.length() - 1);
        if (objective.isEmpty()) throw new ExpressionParseException("Scoreboard objective name is empty");

        // 去除可能残留的引号（两种写法都支持：scoreboard['name'] 和 scoreboard[name]）
        objective = stripQuotes(objective);

        if (tokens.size() < 2) {
            throw new ExpressionParseException("Scoreboard expression requires operator");
        }

        String op = tokens.get(1);

        // changed 操作符（无值）
        if (op.equals("changed")) {
            return new ParsedCondition.ScoreboardChanged(objective);
        }

        // 数值比较操作符（带值）
        if (tokens.size() < 3) {
            throw new ExpressionParseException("Scoreboard compare requires a value");
        }
        try {
            ParsedCondition.CompareOp cmp = ParsedCondition.CompareOp.fromSymbol(op);
            int value = Integer.parseInt(tokens.get(2));
            return new ParsedCondition.ScoreboardCompare(objective, cmp, value);
        } catch (IllegalArgumentException e) {
            throw new ExpressionParseException(
                "Unknown scoreboard operator or invalid value: " + op + " " + tokens.get(2));
        }
    }

    // ==================== 工具方法 ====================

    private void requireTokenCount(List<String> tokens, int min, String context) {
        if (tokens.size() < min) {
            throw new ExpressionParseException(
                context + " needs at least " + min + " tokens, got " + tokens.size());
        }
    }

    private String stripQuotes(String s) {
        if (s.length() >= 2 && s.startsWith("'") && s.endsWith("'")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    // ==================== 异常 ====================

    public static final class ExpressionParseException extends RuntimeException {
        public ExpressionParseException(String message) {
            super("Expression parse error: " + message);
        }
    }
}
