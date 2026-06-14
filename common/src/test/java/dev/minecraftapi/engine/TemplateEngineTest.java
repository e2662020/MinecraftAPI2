package dev.minecraftapi.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TemplateEngine — 花括号变量替换")
class TemplateEngineTest {

    private final TemplateEngine engine = new TemplateEngine();

    @Test
    @DisplayName("简单变量替换")
    void simpleReplacement() {
        String result = engine.render("Hello {name}!", Map.of("name", "World"));
        assertEquals("Hello World!", result);
    }

    @Test
    @DisplayName("多个变量替换")
    void multipleVariables() {
        String result = engine.render(
            "{player.name} 血量: {player.health}/{player.maxHealth}",
            Map.of("player.name", "Steve", "player.health", 15.5, "player.maxHealth", 20.0)
        );
        assertEquals("Steve 血量: 15.5/20.0", result);
    }

    @Test
    @DisplayName("不存在变量保持原样")
    void missingVariableKept() {
        String result = engine.render("Hello {name}!", Map.of());
        assertEquals("Hello {name}!", result);
    }

    @Test
    @DisplayName("空模板返回空字符串")
    void emptyTemplate() {
        assertEquals("", engine.render("", Map.of("x", "y")));
    }

    @Test
    @DisplayName("null 模板返回空")
    void nullTemplate() {
        assertEquals("", engine.render(null, Map.of()));
    }

    @Test
    @DisplayName("无变量模板原样返回")
    void noVariables() {
        String result = engine.render("plain text", Map.of("x", "y"));
        assertEquals("plain text", result);
    }
}
