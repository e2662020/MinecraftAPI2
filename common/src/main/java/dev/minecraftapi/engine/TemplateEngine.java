package dev.minecraftapi.engine;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 模板引擎 — 花括号变量替换。
 *
 * <p>将 {@code {player.name}}、{@code {player.health}} 等占位符替换为上下文中的实际值。
 */
public final class TemplateEngine {

    private static final Pattern VAR_PATTERN = Pattern.compile("\\{([a-zA-Z_.]+)\\}");

    /**
     * 渲染模板。
     *
     * @param template 含花括号变量的模板字符串
     * @param context  变量名 → 值映射（值可为任意类型，自动调用 toString()）
     * @return 替换后的字符串
     */
    public String render(String template, Map<String, Object> context) {
        if (template == null || template.isEmpty()) return "";
        if (context == null || context.isEmpty()) return template;

        StringBuilder sb = new StringBuilder(template);
        Matcher m = VAR_PATTERN.matcher(sb);
        // 从尾向前替换，避免索引偏移
        while (m.find()) {
            String varName = m.group(1);
            Object value = context.get(varName);
            if (value != null) {
                sb.replace(m.start(), m.end(), value.toString());
                m.reset(sb); // 重置位置，继续匹配
            }
        }
        return sb.toString();
    }
}
