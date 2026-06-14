package dev.minecraftapi.macro;

import java.util.List;

/**
 * 宏 — 一个完整的触发条件 + 行动列表定义。
 *
 * <p>反序列化自 {@code config/minecraftapi/macros/*.json}。
 */
public final class Macro {

    private String id;
    private String name;
    private boolean enabled;
    private int pollIntervalMs;
    private TriggerBlock triggers;
    private List<ActionItem> actions;

    // ==================== getter/setter ====================

    public String id() { return id; }
    public void setId(String id) { this.id = id; }

    public String name() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean enabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int pollIntervalMs() { return pollIntervalMs; }
    public void setPollIntervalMs(int pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }

    public TriggerBlock triggers() { return triggers; }
    public void setTriggers(TriggerBlock triggers) { this.triggers = triggers; }

    public List<ActionItem> actions() { return actions; }
    public void setActions(List<ActionItem> actions) { this.actions = actions; }

    // ==================== 嵌套类型 ====================

    /** 触发条件块 */
    public static class TriggerBlock {
        private String logic; // "all" | "any"
        private List<String> conditions;

        public String logic() { return logic; }
        public void setLogic(String logic) { this.logic = logic; }
        public List<String> conditions() { return conditions; }
        public void setConditions(List<String> conditions) { this.conditions = conditions; }

        public boolean isAll() { return "all".equals(logic); }
    }

    /** 单个行动 */
    public static class ActionItem {
        private String type;
        private String template;
        private String path;
        private String mode;
        private List<String> columns;
        private String operation;
        private String key;
        private String url;
        private String method;
        private String format;
        private List<Header> headers;

        public String type() { return type; }
        public void setType(String type) { this.type = type; }
        public String template() { return template; }
        public String path() { return path; }
        public String mode() { return mode; }
        public List<String> columns() { return columns; }
        public String operation() { return operation; }
        public String key() { return key; }
        public String url() { return url; }
        public String method() { return method; }
        public String format() { return format; }
        public List<Header> headers() { return headers; }
        public void setHeaders(List<Header> headers) { this.headers = headers; }

        public static class Header {
            private String name;
            private String value;
            public String name() { return name; }
            public String value() { return value; }
        }
    }
}
