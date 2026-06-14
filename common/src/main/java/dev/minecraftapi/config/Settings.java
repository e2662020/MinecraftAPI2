package dev.minecraftapi.config;

/**
 * 设置 — 对应 config/minecraftapi/settings.json。
 */
public final class Settings {

    private String macroDir = "config/minecraftapi/macros";
    private int defaultPollIntervalMs = 5000;
    private int errorLogMaxEntries = 1000;
    private String locale = "zh_cn";

    public String macroDir() { return macroDir; }
    public void setMacroDir(String macroDir) { this.macroDir = macroDir; }

    public int defaultPollIntervalMs() { return defaultPollIntervalMs; }
    public void setDefaultPollIntervalMs(int ms) { this.defaultPollIntervalMs = ms; }

    public int errorLogMaxEntries() { return errorLogMaxEntries; }
    public void setErrorLogMaxEntries(int n) { this.errorLogMaxEntries = n; }

    public String locale() { return locale; }
    public void setLocale(String locale) { this.locale = locale; }
}
