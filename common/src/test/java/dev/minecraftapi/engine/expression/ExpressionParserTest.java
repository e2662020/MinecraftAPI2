package dev.minecraftapi.engine.expression;

import dev.minecraftapi.engine.expression.ParsedCondition.*;
import dev.minecraftapi.engine.expression.ExpressionParser.ExpressionParseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ExpressionParser — 表达式解析")
class ExpressionParserTest {

    private final ExpressionParser parser = new ExpressionParser();

    @Nested
    @DisplayName("chat 表达式")
    class Chat {

        @Test
        @DisplayName("chat matches 正则")
        void matches() {
            var c = (ParsedCondition.Chat) parser.parse("chat matches '\\\\[BOSS\\\\].*'");
            assertEquals("matches", c.op());
            assertEquals("\\[BOSS\\].*", c.value());
        }

        @Test
        @DisplayName("chat contains")
        void contains() {
            var c = (ParsedCondition.Chat) parser.parse("chat contains '/tp'");
            assertEquals("contains", c.op());
            assertEquals("/tp", c.value());
        }

        @Test
        @DisplayName("chat equals 精确匹配")
        void equals_() {
            var c = (ParsedCondition.Chat) parser.parse("chat equals 'hello'");
            assertEquals("equals", c.op());
            assertEquals("hello", c.value());
        }

        @Test
        @DisplayName("未知操作符抛异常")
        void unknownOp() {
            assertThrows(ExpressionParseException.class, () -> parser.parse("chat startswith 'x'"));
        }
    }

    @Nested
    @DisplayName("player 表达式")
    class Player {

        @Test
        @DisplayName("数值比较")
        void compare() {
            var c = (PlayerCompare) parser.parse("player.health < 10");
            assertEquals("health", c.field());
            assertEquals(CompareOp.LT, c.op());
            assertEquals(10.0, c.value(), 0.001);
        }

        @Test
        @DisplayName("浮点比较")
        void floatCompare() {
            var c = (PlayerCompare) parser.parse("player.food >= 18.5");
            assertEquals("food", c.field());
            assertEquals(CompareOp.GTE, c.op());
            assertEquals(18.5, c.value(), 0.001);
        }

        @Test
        @DisplayName("effects contains")
        void effectsContains() {
            var c = (PlayerContains) parser.parse("player.effects contains 'POISON'");
            assertEquals("effects", c.field());
            assertEquals("POISON", c.substring());
        }
    }

    @Nested
    @DisplayName("scoreboard 表达式")
    class Scoreboard {

        @Test
        @DisplayName("changed")
        void changed() {
            var c = (ScoreboardChanged) parser.parse("scoreboard['deaths'] changed");
            assertEquals("deaths", c.objective());
        }

        @Test
        @DisplayName("数值比较")
        void compare() {
            var c = (ScoreboardCompare) parser.parse("scoreboard['kills'] >= 10");
            assertEquals("kills", c.objective());
            assertEquals(CompareOp.GTE, c.op());
            assertEquals(10, c.value());
        }
    }

    @Test
    @DisplayName("空表达式抛异常")
    void empty() {
        assertThrows(ExpressionParseException.class, () -> parser.parse(""));
    }

    @Test
    @DisplayName("未知数据源抛异常")
    void unknownSource() {
        assertThrows(ExpressionParseException.class, () -> parser.parse("unknown.field > 1"));
    }
}
