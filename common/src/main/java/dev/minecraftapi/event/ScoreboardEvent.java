package dev.minecraftapi.event;

import java.time.Instant;

/**
 * 比分板事件 — 由 Mixin 注入 ClientPlayNetworkHandler.onScoreboardPlayerUpdate 触发。
 */
public record ScoreboardEvent(
    Instant timestamp,
    String playerName,
    String objectiveName,
    int previousValue,
    int newValue
) {}
