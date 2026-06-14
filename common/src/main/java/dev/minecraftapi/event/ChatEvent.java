package dev.minecraftapi.event;

import java.time.Instant;

/**
 * 聊天事件 — 由 Mixin 注入 ChatHud.addMessage 触发。
 */
public record ChatEvent(
    Instant timestamp,
    String playerName,
    String playerUuid,
    String rawMessage,
    String plainMessage
) {
    /** 当发送者为系统/控制台时使用 */
    public static final String SYSTEM_PLAYER = "<system>";

    public boolean isSystemMessage() {
        return SYSTEM_PLAYER.equals(playerName);
    }
}
