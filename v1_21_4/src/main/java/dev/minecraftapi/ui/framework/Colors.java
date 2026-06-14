package dev.minecraftapi.ui.framework;

/** BBS 风格语义化分层色 — 所有颜色均为 ARGB int */
public final class Colors {
    private Colors() {}

    // 表面色
    public static final int CHROME       = 0xFF_111316;
    public static final int BASE         = 0xFF_171a1f;
    public static final int RAISED       = 0xFF_1d2127;
    public static final int DEEP         = 0xFF_0f1217;
    public static final int EDITOR_BG    = 0xFF_0a0c10;
    public static final int DIVIDER      = 0xFF_30353d;

    // 文本色
    public static final int TEXT_PRIMARY   = 0xFF_F0F0F0;
    public static final int TEXT_SECONDARY = 0xFF_9099a4;
    public static final int TEXT_MUTED     = 0xFF_606870;

    // 功能色
    public static final int ACCENT      = 0xFF_0DBF76;
    public static final int DANGER      = 0xFF_E06C75;
    public static final int SUCCESS     = 0xFF_98C379;

    // 叠加色
    public static final int OVERLAY_50  = 0x80_000000;
    public static final int HOVER       = 0x30_FFFFFF;
}
