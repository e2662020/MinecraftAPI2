package dev.minecraftapi.event;

import java.time.Instant;
import java.util.List;

/**
 * 玩家信息快照 — 由 ClientTickEvents 定时轮询生成。
 */
public record PlayerInfoSnapshot(
    Instant timestamp,
    String playerName,
    String playerUuid,
    float health,
    float maxHealth,
    int armor,
    float armorToughness,
    int foodLevel,
    float saturation,
    int xpLevel,
    float xpProgress,
    List<String> effects,
    double x,
    double y,
    double z,
    String dimension
) {
    public boolean hasEffect(String effectName) {
        for (String e : effects) {
            if (e.equalsIgnoreCase(effectName)) return true;
        }
        return false;
    }
}
